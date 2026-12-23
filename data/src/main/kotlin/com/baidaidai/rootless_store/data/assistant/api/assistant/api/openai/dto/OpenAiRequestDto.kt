package com.baidaidai.rootless_store.data.assistant.api.assistant.api.openai.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class OpenAiResponseRequestDto(
    val model: String,
    val instructions: String,
    val input: String,
    val store: Boolean,
    val text: OpenAiTextConfigDto? = null
)

@Serializable
data class OpenAiTextConfigDto(
    val format: OpenAiTextFormatDto
)

@Serializable
data class OpenAiTextFormatDto(
    val type: String,
    val name: String,
    val strict: Boolean,
    val schema: JsonObject
)
