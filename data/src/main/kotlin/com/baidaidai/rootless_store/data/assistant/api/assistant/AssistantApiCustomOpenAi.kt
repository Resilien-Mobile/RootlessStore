package com.baidaidai.rootless_store.data.assistant.api.assistant

import android.net.Uri
import com.baidaidai.rootless_store.core.util.formatAsMultilineString
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.OpenAiResponsesApi
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto.OpenAiResponseDto
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto.OpenAiResponseRequestDto
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto.OpenAiTextConfigDto
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto.OpenAiTextFormatDto
import com.baidaidai.rootless_store.data.assistant.api.assistant.dto.ShellCommandResponseDto
import com.baidaidai.rootless_store.data.assistant.api.dto.AssistantDto
import com.baidaidai.rootless_store.data.assistant.model.AssistantPrompts
import com.baidaidai.rootless_store.data.assistant.model.assistant.AssistantApi
import com.baidaidai.rootless_store.data.assistant.repository.AssistantProvidersRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.domain.assistant.model.AssistantJudgeStatus
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.coroutines.runSuspendCatching
import com.github.michaelbull.result.getOrElse
import io.ktor.client.plugins.ResponseException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

/** 自定义 OpenAI Responses 兼容服务的推理适配器。 */
@Singleton
class AssistantApiCustomOpenAi @Inject constructor(
    private val openAiResponsesApi: OpenAiResponsesApi,
    private val assistantProvidersRepositoryImpl: AssistantProvidersRepositoryImpl
) : AssistantApi {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    // 没必要流式推理，因为处理结果过于简单
    override suspend fun resolveMaskedResponse(
        prompt: String
    ): Result<AssistantDto, AssistantError> {

        val responseText = resolveResponseText(
            prompt = prompt,
            useResponseFormat = true
        ).getOrElse { assistantError ->
            return Err(error = assistantError)
        }

        val shellCommandResponse = kotlin.runCatching {
            json.decodeFromString<ShellCommandResponseDto>(
                string = responseText
            )
        }.getOrNull()

        val responseStatus = shellCommandResponse?.status?.trim()?.lowercase()
        val assistantJudgeStatus = AssistantJudgeStatus.entries.firstOrNull { judgeStatus ->
            judgeStatus.name == responseStatus
        } ?: return Err(
            error = AssistantError(
                errorMessage = "Custom provider returned an invalid command",
                errorCause = "",
                errorCompanion = "The inference service did not return a valid command status."
            )
        )

        // 与本地模型保持一致，拒绝时丢弃命令，空白命令交由 Shell 页面提示。
        val shellCode = if (assistantJudgeStatus == AssistantJudgeStatus.illegal) {
            null
        } else {
            shellCommandResponse?.shellCode?.trim()?.takeIf { command ->
                command.isNotEmpty()
            }
        }

        return Ok(
            value = AssistantDto(
                assistantJudgeStatus = assistantJudgeStatus,
                shellCode = shellCode
            )
        )

    }

    override suspend fun resolveUnmaskedResponse(
        prompt: String
    ): Result<String, AssistantError> {

        return resolveResponseText(
            prompt = prompt,
            useResponseFormat = false
        )

    }

    private suspend fun resolveResponseText(
        prompt: String,
        useResponseFormat: Boolean
    ): Result<String, AssistantError> {

        if (prompt.isBlank()) {
            return Err(
                error = AssistantError(
                    errorMessage = "Prompt required",
                    errorCause = "",
                    errorCompanion = "Enter a description before requesting a Shell command."
                )
            )
        }

        return runSuspendCatching {

            val assistantProviderEntity = assistantProvidersRepositoryImpl.getAssistantProviderEntity(
                assistantProvider = AssistantProvider.CUSTOM
            )
            val apiKey = assistantProviderEntity?.apiKey?.trim().orEmpty()
            val model = assistantProviderEntity?.modelName?.trim().orEmpty()
            val configuredEndpoint = assistantProviderEntity?.endpoint?.trim().orEmpty()

            if (apiKey.isEmpty() || model.isBlank() || configuredEndpoint.isBlank()) {
                return@runSuspendCatching Err(
                    error = AssistantError(
                        errorMessage = "Custom provider configuration missing",
                        errorCause = "",
                        errorCompanion = "Provide an endpoint, API key and model before requesting inference."
                    )
                )
            }

            val endpoint = resolveOpenAiResponsesEndpoint(
                endpoint = configuredEndpoint
            )
            val response = withTimeoutOrNull(
                timeMillis = 60_000L
            ) {
                openAiResponsesApi.fetchResponse(
                    endpoint = endpoint,
                    apiKey = apiKey,
                    request = if (useResponseFormat) {
                        buildRequest(
                            prompt = prompt,
                            model = model
                        )
                    } else {
                        buildUnmaskedRequest(
                            prompt = prompt,
                            model = model
                        )
                    }
                )
            } ?: return@runSuspendCatching Err(
                error = AssistantError(
                    errorMessage = "Custom provider inference timed out",
                    errorCause = "",
                    errorCompanion = "The inference service did not respond in time."
                )
            )

            parseResponse(
                response = response
            )

        }.getOrElse { throwable ->

            Err(
                error = AssistantError(
                    errorMessage = "Custom provider inference failed",
                    errorCause = throwable.stackTrace.formatAsMultilineString(),
                    errorCompanion = when (throwable) {
                        is ResponseException -> "The custom provider returned HTTP ${throwable.response.status.value}. Check the configuration or try again."
                        is IllegalArgumentException -> throwable.message ?: "Check the custom provider endpoint."
                        else -> "The inference service could not complete the request."
                    }
                )
            )

        }

    }

    /**
     * 将用户填写的地址补全为 OpenAI Responses 端点。
     *
     * 未指定协议时使用 HTTPS；仅有域名或普通路径时追加 `/v1/responses`，
     * 路径以 `vN` 结尾时追加 `/responses`。
     * 已以 `/responses` 结尾的路径保持不变，查询参数和片段也会保留。
     *
     * @param endpoint 用户填写的地址，必须包含域名。
     * @return 补全后的 HTTP 或 HTTPS 端点。
     * @throws IllegalArgumentException 协议不是 HTTP/HTTPS、缺少域名或将版本号当作域名时。
     */
    private fun resolveOpenAiResponsesEndpoint(
        endpoint: String
    ): String {

        // 清理输入；没有协议时默认使用 HTTPS。
        val trimmedEndpoint = endpoint.trim()
        val endpointWithScheme = if (trimmedEndpoint.contains("://")) {
            trimmedEndpoint
        } else {
            "https://$trimmedEndpoint"
        }

        // 解析地址，并验证协议和域名。
        val endpointUri = Uri.parse(endpointWithScheme)
        val endpointHost = endpointUri.host.orEmpty()
        val apiVersionPattern = Regex(
            pattern = "v[0-9]+",
            option = RegexOption.IGNORE_CASE
        )
        require(
            value = endpointUri.scheme in listOf("http", "https") &&
                endpointHost.isNotBlank() && !apiVersionPattern.matches(input = endpointHost)
        ) {
            "Enter an HTTP or HTTPS endpoint that includes a domain."
        }

        // 根据现有路径补全版本号和 Responses 后缀。
        val endpointPath = endpointUri.encodedPath.orEmpty().trimEnd('/')
        val lastPathSegment = endpointPath.substringAfterLast('/')
        val responsePath = when {
            lastPathSegment == "responses" -> endpointPath
            apiVersionPattern.matches(input = lastPathSegment) -> "$endpointPath/responses"
            else -> "$endpointPath/v1/responses"
        }

        // 替换路径，保留原地址的其他部分。
        return endpointUri.buildUpon()
            .encodedPath(responsePath)
            .build()
            .toString()

    }

    private fun buildRequest(
        prompt: String,
        model: String
    ): OpenAiResponseRequestDto {

        val schema = createShellCommandResponseSchema()

        return OpenAiResponseRequestDto(
            model = model,
            instructions = AssistantPrompts.SYSTEM_INSTRUCTION,
            input = prompt,
            store = false,
            text = OpenAiTextConfigDto(
                format = OpenAiTextFormatDto(
                    type = "json_schema",
                    name = "shell_command",
                    strict = true,
                    schema = schema
                )
            )
        )

    }

    private fun buildUnmaskedRequest(
        prompt: String,
        model: String
    ): OpenAiResponseRequestDto {

        return OpenAiResponseRequestDto(
            model = model,
            instructions = AssistantPrompts.UNMASKED_DEBUG_INSTRUCTION,
            input = prompt,
            store = false
        )

    }

    private fun parseResponse(
        response: OpenAiResponseDto
    ): Result<String, AssistantError> {

        if (response.status != "completed") {
            return Err(
                error = AssistantError(
                    errorMessage = "Custom provider inference incomplete",
                    errorCause = "",
                    errorCompanion = "The inference service did not complete the response."
                )
            )
        }

        val responseContent = response.output.orEmpty().flatMap { outputItem ->
            outputItem.content.orEmpty()
        }
        val isRefusal = responseContent.any { contentItem ->
            contentItem.type == "refusal"
        }
        if (isRefusal) {
            return Err(
                error = AssistantError(
                    errorMessage = "Custom provider inference refused",
                    errorCause = "",
                    errorCompanion = "The inference service declined the request."
                )
            )
        }

        val responseText = responseContent.firstOrNull { contentItem ->
            contentItem.type == "output_text"
        }?.text
        if (responseText.isNullOrBlank()) {
            return Err(
                error = AssistantError(
                    errorMessage = "Custom provider inference incomplete",
                    errorCause = "",
                    errorCompanion = "The inference service did not return any text."
                )
            )
        }

        return Ok(
            value = responseText
        )

    }

}
