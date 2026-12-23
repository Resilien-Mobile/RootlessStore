package com.baidaidai.rootless_store.data.assistant.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AssistantProviderDao {

    @Query("SELECT * FROM AssistantProviderEntity")
    fun observeAssistantProviderEntity(): Flow<List<AssistantProviderEntity>>

    @Query("SELECT * FROM AssistantProviderEntity WHERE assistantProvider = :assistantProvider")
    fun observeAssistantProviderEntity(assistantProvider: String): Flow<AssistantProviderEntity?>

    @Query("SELECT * FROM AssistantProviderEntity WHERE assistantProvider = :assistantProvider")
    suspend fun getAssistantProviderEntity(assistantProvider: String): AssistantProviderEntity?

    @Upsert
    suspend fun syncAssistantProviderEntity(assistantProviderEntity: AssistantProviderEntity)
}
