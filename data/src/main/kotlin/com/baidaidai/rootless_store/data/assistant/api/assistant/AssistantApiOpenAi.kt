package com.baidaidai.rootless_store.data.assistant.api.assistant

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

/** OpenAI 远端推理适配器，负责配置读取、请求协调和结果转换。 */
@Singleton
class AssistantApiOpenAi @Inject constructor(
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
                errorMessage = "OpenAI returned an invalid command",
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
                assistantProvider = AssistantProvider.OPEN_AI
            )
            val apiKey = assistantProviderEntity?.apiKey?.trim().orEmpty()
            val model = assistantProviderEntity?.modelName?.trim().orEmpty()

            if (apiKey.isEmpty() || model.isBlank()) {
                return@runSuspendCatching Err(
                    error = AssistantError(
                        errorMessage = "OpenAI configuration missing",
                        errorCause = "",
                        errorCompanion = "Provide an API key and model before requesting inference."
                    )
                )
            }

            val response = withTimeoutOrNull(
                timeMillis = 60_000L
            ) {
                openAiResponsesApi.fetchResponse(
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
                    errorMessage = "OpenAI inference timed out",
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
                    errorMessage = "OpenAI inference failed",
                    errorCause = throwable.stackTrace.formatAsMultilineString(),
                    errorCompanion = when (throwable) {
                        is ResponseException -> "OpenAI returned HTTP ${throwable.response.status.value}. Check the configuration or try again."
                        else -> "The inference service could not complete the request."
                    }
                )
            )

        }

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
                    errorMessage = "OpenAI inference incomplete",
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
                    errorMessage = "OpenAI inference refused",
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
                    errorMessage = "OpenAI inference incomplete",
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
