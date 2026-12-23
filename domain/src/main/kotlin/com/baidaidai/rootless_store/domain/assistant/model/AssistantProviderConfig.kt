package com.baidaidai.rootless_store.domain.assistant.model

data class AssistantProviderConfig(
    val assistantProvider: AssistantProvider,
    val apiKey: String?,
    val endpoint: String? = null,
    val modelName: String? = null
)
