package com.baidaidai.rootless_store.data.assistant.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.baidaidai.rootless_store.data.datastore.rootlessStorePreferencesDataStore
import com.baidaidai.rootless_store.domain.assistant.repository.AssistantPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AssistantPreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : AssistantPreferencesRepository {

    private val assistantSetupCompletedKey = booleanPreferencesKey("assistant_setup_completed")

    // Read
    /**
     * 观察 Assistant 引导是否已经完成。
     *
     * 尚未保存该偏好时默认为 false；读取失败时继续向上抛出异常。
     *
     * @return 引导完成状态的 Flow。
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    override fun observeAssistantSetupCompleted(): Flow<Boolean> =
        context.rootlessStorePreferencesDataStore.data
            .map { preferences ->

                preferences[assistantSetupCompletedKey] ?: false

            }

    // Update
    /**
     * 保存 Assistant 引导完成状态。
     *
     * @param completed 需要保存的引导完成状态。
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    override suspend fun setAssistantSetupCompleted(
        completed: Boolean
    ): Unit {

        context.rootlessStorePreferencesDataStore.edit { preferences ->

            preferences[assistantSetupCompletedKey] = completed

        }

    }

}
