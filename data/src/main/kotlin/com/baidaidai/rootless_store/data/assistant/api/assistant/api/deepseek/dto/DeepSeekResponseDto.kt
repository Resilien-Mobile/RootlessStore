package com.baidaidai.rootless_store.data.assistant.api.assistant.api.deepseek.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeepSeekResponseDto(
    val status: String? = null,
    val output: List<DeepSeekOutputDto>? = null,

    @SerialName("incomplete_details")
    val incompleteDetails: DeepSeekIncompleteDetailsDto? = null
)

@Serializable
data class DeepSeekOutputDto(
    val content: List<DeepSeekOutputContentDto>? = null
)

@Serializable
data class DeepSeekOutputContentDto(
    val type: String? = null,
    val text: String? = null
)

@Serializable
data class DeepSeekIncompleteDetailsDto(
    val reason: String? = null
)
