package com.baidaidai.rootless_store.data.assistant.database

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider

object AssistantProviderDatabaseCallback : RoomDatabase.Callback() {

    override fun onCreate(
        db: SupportSQLiteDatabase
    ) {

        val assistantProviderEntityList = listOf(
            AssistantProviderEntity(
                assistantProvider = AssistantProvider.LOCALLY.name,
                apiKey = null,
                modelName = "Local"
            ),
            AssistantProviderEntity(
                assistantProvider = AssistantProvider.OPEN_AI.name,
                apiKey = null,
                modelName = "gpt-5.4-mini"
            ),
            AssistantProviderEntity(
                assistantProvider = AssistantProvider.DEEP_SEEK.name,
                apiKey = null,
                modelName = "deepseek-flash"
            ),
            AssistantProviderEntity(
                assistantProvider = AssistantProvider.CUSTOM.name,
                apiKey = null,
                modelName = ""
            )
        )
        assistantProviderEntityList.forEach { assistantProviderEntity ->
            db.execSQL(
                "INSERT INTO AssistantProviderEntity (assistantProvider, apiKey, modelName, endpoint) VALUES (?, ?, ?, ?)",
                arrayOf(
                    assistantProviderEntity.assistantProvider,
                    assistantProviderEntity.apiKey,
                    assistantProviderEntity.modelName,
                    assistantProviderEntity.endpoint
                )
            )
        }

    }
}
