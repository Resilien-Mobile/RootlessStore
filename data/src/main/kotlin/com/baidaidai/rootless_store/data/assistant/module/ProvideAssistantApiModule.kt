package com.baidaidai.rootless_store.data.assistant.module

import com.baidaidai.rootless_store.data.assistant.api.LocallyLiteRTApi
import com.baidaidai.rootless_store.data.assistant.api.assistant.AssistantApiCustomOpenAi
import com.baidaidai.rootless_store.data.assistant.api.assistant.AssistantApiDeepSeek
import com.baidaidai.rootless_store.data.assistant.api.assistant.AssistantApiOpenAi
import com.baidaidai.rootless_store.data.assistant.api.dto.AssistantDto
import com.baidaidai.rootless_store.data.assistant.model.EngineManager
import com.baidaidai.rootless_store.data.assistant.model.assistant.AssistantApi
import com.baidaidai.rootless_store.data.setting.repository.SettingPreferencesRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.github.michaelbull.result.Result
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ProvideAssistantApiModule {

    @Provides
    @Singleton
    fun provideAssistantApi(
        settings: SettingPreferencesRepositoryImpl,
        locally: Provider<LocallyLiteRTApi>,
        openAi: Provider<AssistantApiOpenAi>,
        deepSeek: Provider<AssistantApiDeepSeek>,
        customOpenAi: Provider<AssistantApiCustomOpenAi>
    ): AssistantApi = object : AssistantApi {

        override suspend fun resolveUnmaskedResponse(
            prompt: String
        ): Result<String, AssistantError> {

            val remoteAssistantApi = getAssistantApi()
            if (remoteAssistantApi == null) {
                return locally.get().resolveUnmaskedResponse(
                    prompt = prompt
                )
            }

            return remoteAssistantApi.resolveUnmaskedResponse(
                prompt = prompt
            )

        }

        override suspend fun resolveMaskedResponse(
            prompt: String
        ): Result<AssistantDto, AssistantError> {

            val remoteAssistantApi = getAssistantApi()
            if (remoteAssistantApi == null) {
                return locally.get().resolveMaskedResponse(
                    prompt = prompt
                )
            }

            return remoteAssistantApi.resolveMaskedResponse(
                prompt = prompt
            )

        }

        private fun getAssistantApi(): AssistantApi? {

            // 每次识别读取当前配置，使单例注入后仍可切换提供商。
            // 仅选择本地时返回 null，远端请求失败时直接返回错误。
            return when (settings.getAssistantProvider()) {
                AssistantProvider.LOCALLY -> null
                AssistantProvider.OPEN_AI -> openAi.get()
                AssistantProvider.DEEP_SEEK -> deepSeek.get()
                AssistantProvider.CUSTOM -> customOpenAi.get()
            }

        }
    }

    @Provides
    @Singleton
    fun provideEngineManager(
        locallyLiteRTApi: LocallyLiteRTApi
    ): EngineManager = locallyLiteRTApi

}
