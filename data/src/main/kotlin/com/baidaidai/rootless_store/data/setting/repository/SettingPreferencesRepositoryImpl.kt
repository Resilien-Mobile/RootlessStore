package com.baidaidai.rootless_store.data.setting.repository

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.baidaidai.rootless_store.data.datastore.rootlessStorePreferencesDataStore
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.baidaidai.rootless_store.domain.setting.model.SettingScreenPreferences
import com.baidaidai.rootless_store.domain.setting.repository.SettingPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingPreferencesRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SettingPreferencesRepository {

    private val sharedPreferences = context.getSharedPreferences(
        "rootless_store_settings",
        Context.MODE_PRIVATE
    )
    private val assistantProviderKey = "assistant_provider"
    private val assistantProviderFlow = MutableStateFlow(
        sharedPreferences.getString(
            assistantProviderKey,
            AssistantProvider.LOCALLY.name
        ).let { providerName ->
            AssistantProvider
                .entries
                .firstOrNull { provider ->
                    provider.name == providerName
                } ?: AssistantProvider.LOCALLY
        }
    )

    fun observeAssistantProvider(): Flow<AssistantProvider> {

        return assistantProviderFlow.asStateFlow()

    }

    fun getAssistantProvider(): AssistantProvider {

        return assistantProviderFlow.value

    }

    fun syncAssistantProvider(
        provider: AssistantProvider
    ) {

        assistantProviderFlow.value = provider
        sharedPreferences.edit {
            putString(assistantProviderKey, provider.name)
        }

    }

    // Read
    override fun observeSettingScreenPreferences(): Flow<SettingScreenPreferences> =
        context.rootlessStorePreferencesDataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { preferences ->
                SettingScreenPreferences(
                    isAutoUpdateEnabled = preferences[ENABLE_AUTO_UPDATE] ?: false,
                    isPluginStatusNotificationEnabled = preferences[NOTIFY_PLUGIN_STATUS] ?: false,
                    isThirdPartyNotificationPushEnabled = preferences[USE_THIRD_PARTY_NOTIFICATION_PUSH] ?: false,
                    isInsecureConnectionAllowed = preferences[ALLOW_INSECURE_CONNECTION] ?: false,
                    isDotProtectedConnectionEnabled = preferences[USE_DOT_PROTECTED_CONNECTION] ?: false,
                    isDeveloperOptionsEnabled = preferences[ENABLE_DEVELOPER_OPTIONS] ?: false
                )
            }

    override fun observeAutoUpdateEnabledPreference(): Flow<Boolean> =
        context.rootlessStorePreferencesDataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { preferences ->
                preferences[ENABLE_AUTO_UPDATE] ?: false
            }

    override fun observePluginStatusNotificationEnabled(): Flow<Boolean> =
        context.rootlessStorePreferencesDataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { preferences ->
                preferences[NOTIFY_PLUGIN_STATUS] ?: false
            }

    // Update
    override suspend fun setPluginStatusNotificationEnabled(isEnabled: Boolean) {
        context.rootlessStorePreferencesDataStore.edit { preferences ->
            preferences[NOTIFY_PLUGIN_STATUS] = isEnabled
        }
    }

    override suspend fun setThirdPartyNotificationPushEnabled(isEnabled: Boolean) {
        context.rootlessStorePreferencesDataStore.edit { preferences ->
            preferences[USE_THIRD_PARTY_NOTIFICATION_PUSH] = isEnabled
        }
    }

    override suspend fun setInsecureConnectionAllowed(isAllowed: Boolean) {
        context.rootlessStorePreferencesDataStore.edit { preferences ->
            preferences[ALLOW_INSECURE_CONNECTION] = isAllowed
        }
    }

    override suspend fun setDotProtectedConnectionEnabled(isEnabled: Boolean) {
        context.rootlessStorePreferencesDataStore.edit { preferences ->
            preferences[USE_DOT_PROTECTED_CONNECTION] = isEnabled
        }
    }

    override suspend fun setAutoUpdateEnabled(isEnabled: Boolean) {
        context.rootlessStorePreferencesDataStore.edit { preferences ->
            preferences[ENABLE_AUTO_UPDATE] = isEnabled
        }
    }

    override suspend fun enableDeveloperOptions() {
        context.rootlessStorePreferencesDataStore.edit { preferences ->
            preferences[ENABLE_DEVELOPER_OPTIONS] = true
        }
    }

    private companion object {
        val NOTIFY_PLUGIN_STATUS = booleanPreferencesKey("setting_notify_plugin_status")
        val USE_THIRD_PARTY_NOTIFICATION_PUSH = booleanPreferencesKey("setting_use_third_party_notification_push")
        val ALLOW_INSECURE_CONNECTION = booleanPreferencesKey("setting_allow_insecure_connection")
        val USE_DOT_PROTECTED_CONNECTION = booleanPreferencesKey("setting_use_dot_protected_connection")
        val ENABLE_AUTO_UPDATE = booleanPreferencesKey("setting_enable_auto_update")
        val ENABLE_DEVELOPER_OPTIONS = booleanPreferencesKey("setting_enable_developer_options")
    }
}
