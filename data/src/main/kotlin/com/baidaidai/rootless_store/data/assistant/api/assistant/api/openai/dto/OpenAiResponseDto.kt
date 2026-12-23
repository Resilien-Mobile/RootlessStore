package com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto

import kotlinx.serialization.Serializable

@Serializable
data class OpenAiResponseDto(
    val status: String? = null,
    val output: List<OpenAiOutputDto>? = null
)

@Serializable
data class OpenAiOutputDto(
    val content: List<OpenAiOutputContentDto>? = null
)

@Serializable
data class OpenAiOutputContentDto(
    val type: String? = null,
    val text: String? = null
)
