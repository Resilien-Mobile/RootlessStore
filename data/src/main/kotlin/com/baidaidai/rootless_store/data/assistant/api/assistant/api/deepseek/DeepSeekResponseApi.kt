package com.baidaidai.rootless_store.data.assistant.api.assistant.api.deepseek

import com.baidaidai.rootless_store.data.assistant.api.assistant.api.deepseek.dto.DeepSeekResponseDto
import com.baidaidai.rootless_store.data.assistant.api.assistant.api.deepseek.dto.DeepSeekResponseRequestDto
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

/** DeepSeek Responses 端口，负责请求和响应 DTO 的传输。 */
@Singleton
class DeepSeekResponseApi @Inject constructor(
    private val httpClient: HttpClient
) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    suspend fun fetchResponse(
        apiKey: String,
        request: DeepSeekResponseRequestDto
    ): DeepSeekResponseDto {

        val response = httpClient.post(
            urlString = "https://api.deepseek.com/responses"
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

        val responseDto = json.decodeFromString<DeepSeekResponseDto>(
            string = response.bodyAsText()
        )
        return responseDto

    }

}
