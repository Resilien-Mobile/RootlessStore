package com.baidaidai.rootless_store.data.assistant.mapper

import com.baidaidai.rootless_store.data.assistant.database.AssistantProviderEntity
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProviderConfig

object AssistantSettingMapper {

    internal fun AssistantProviderEntity.toAssistantProviderConfig(): AssistantProviderConfig {

        val assistantProvider = enumValueOf<AssistantProvider>(
            name = this.assistantProvider
        )
        val assistantProviderConfig = AssistantProviderConfig(
            assistantProvider = assistantProvider,
            apiKey = apiKey,
            endpoint = endpoint,
            modelName = modelName
        )


        return assistantProviderConfig

    }

    internal fun AssistantProviderConfig.toAssistantProviderEntity(
        modelName: String,
        endpoint: String?
    ): AssistantProviderEntity {

        val assistantProviderEntity = AssistantProviderEntity(
            assistantProvider = assistantProvider.name,
            apiKey = apiKey,
            modelName = modelName,
            endpoint = endpoint
        )

        return assistantProviderEntity

    }

}
