package com.baidaidai.rootless_store.data.assistant.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class AssistantProviderEntity(
    @PrimaryKey
    val assistantProvider: String,
    val apiKey: String?,
    val modelName: String,
    val endpoint: String? = null
)
