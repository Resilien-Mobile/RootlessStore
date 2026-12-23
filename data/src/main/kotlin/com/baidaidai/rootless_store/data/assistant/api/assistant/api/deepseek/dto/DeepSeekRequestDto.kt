package com.baidaidai.rootless_store.data.assistant.api.assistant.api.deepseek.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class DeepSeekResponseRequestDto(
    val model: String,
    val instructions: String,
    val input: String,
    val text: DeepSeekTextConfigDto? = null,
    val reasoning: DeepSeekReasoningDto,

    @SerialName("max_output_tokens")
    val maxOutputTokens: Int,
    val stream: Boolean
)

@Serializable
data class DeepSeekTextConfigDto(
    val format: DeepSeekTextFormatDto
)

@Serializable
data class DeepSeekTextFormatDto(
    val type: String,
    val name: String,
    val schema: JsonObject
)

@Serializable
data class DeepSeekReasoningDto(
    val effort: String
)
