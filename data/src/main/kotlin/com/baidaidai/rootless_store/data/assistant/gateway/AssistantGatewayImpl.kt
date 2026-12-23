package com.baidaidai.rootless_store.data.assistant.gateway

import com.baidaidai.rootless_store.data.assistant.mapper.LlmMapper.toAssistantResponse
import com.baidaidai.rootless_store.data.assistant.model.assistant.AssistantApi
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.domain.assistant.model.AssistantResponse
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AssistantGatewayImpl @Inject constructor(
    private val assistantApi: AssistantApi
) {

    suspend fun resolveUnmaskedResponse(
        prompt: String
    ): Result<String, AssistantError> {

        return assistantApi.resolveUnmaskedResponse(
            prompt = prompt
        )

    }

    suspend fun resolveMaskedResponse(
        prompt: String
    ): Result<AssistantResponse, AssistantError> {

        return assistantApi
            .resolveMaskedResponse(
                prompt = prompt
            )
            .map { assistantDto ->
                assistantDto.toAssistantResponse()
            }

    }

}
