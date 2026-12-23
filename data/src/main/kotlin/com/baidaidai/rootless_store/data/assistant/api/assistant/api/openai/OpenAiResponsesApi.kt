package com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai

import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto.OpenAiResponseDto
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto.OpenAiResponseRequestDto
import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

/** OpenAI Responses 端口，负责请求和响应 DTO 的传输。 */
@Singleton
class OpenAiResponsesApi @Inject constructor(
    private val httpClient: HttpClient
) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    suspend fun fetchResponse(
        endpoint: String = "https://api.openai.com/v1/responses",
        apiKey: String,
        request: OpenAiResponseRequestDto
    ): OpenAiResponseDto {

        val response = httpClient.post(
            urlString = endpoint
        ) {
            expectSuccess = true
            contentType(
                type = ContentType.Application.Json
            )
            bearerAuth(
                token = apiKey
            )
            setBody(
                body = json.encodeToString(value = request)
            )
        }

        val responseDto = json.decodeFromString<OpenAiResponseDto>(
            string = response.bodyAsText()
        )
        return responseDto

    }

}
