package com.baidaidai.rootless_store.application.assistant

import com.baidaidai.rootless_store.data.assistant.repository.AssistantProvidersRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProviderConfig
import javax.inject.Inject

class SyncAssistantProviderConfigUseCase @Inject constructor(
    private val assistantProvidersRepositoryImpl: AssistantProvidersRepositoryImpl
) {

    suspend operator fun invoke(
        assistantProvider: AssistantProvider,
        apiKey: String,
        endpoint: String? = null,
        modelName: String? = null
    ) {

        val assistantProviderConfig = AssistantProviderConfig(
            assistantProvider = assistantProvider,
            apiKey = apiKey,
            endpoint = endpoint,
            modelName = modelName
        )
        assistantProvidersRepositoryImpl.syncAssistantProviderConfig(
            assistantProviderConfig = assistantProviderConfig
        )

    }
}
