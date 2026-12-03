package com.baidaidai.rootless_store.domain.assistant.repository

import kotlinx.coroutines.flow.Flow

interface AssistantPreferencesRepository {

    fun observeAssistantSetupCompleted(): Flow<Boolean>

    suspend fun setAssistantSetupCompleted(
        completed: Boolean
    )

}
