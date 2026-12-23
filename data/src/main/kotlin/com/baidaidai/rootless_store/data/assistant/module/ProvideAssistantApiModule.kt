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

/**
 * 提供统一的 AssistantApi 路由和本地引擎管理器。
 *
 * @lastModified 2026-12-23
 */
@Module
@InstallIn(SingletonComponent::class)
object ProvideAssistantApiModule {

    /**
     * 提供随配置切换的推理入口；每次请求按需取得当前提供商的实现。
     *
     * @return 本地与远端共用的推理接口。
     * @lastModified 2026-12-23
     */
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

            // 操作 1：按当前配置选择实现，并通过统一接口生成文本答复。
            return getAssistantApi().resolveUnmaskedResponse(
                prompt = prompt
            )

        }

        override suspend fun resolveMaskedResponse(
            prompt: String
        ): Result<AssistantDto, AssistantError> {

            // 操作 1：按当前配置选择实现，并通过统一接口生成结构化命令。
            return getAssistantApi().resolveMaskedResponse(
                prompt = prompt
            )

        }

        /**
         * 按本次请求开始时的配置取得推理实现，本地和远端均返回同一个接口类型。
         *
         * @return 当前选择的提供商实现。
         * @lastModified 2026-12-23
         */
        private fun getAssistantApi(): AssistantApi {

            // 操作 1：每次请求重新读取配置，仅实例化当前选择的提供商。
            return when (settings.getAssistantProvider()) {
                AssistantProvider.LOCALLY -> locally.get()
                AssistantProvider.OPEN_AI -> openAi.get()
                AssistantProvider.DEEP_SEEK -> deepSeek.get()
                AssistantProvider.CUSTOM -> customOpenAi.get()
            }

        }
    }

    /**
     * 复用本地推理的单例管理引擎，使初始化和释放操作作用于同一个本地实现。
     *
     * @lastModified 2026-12-23
     */
    @Provides
    @Singleton
    fun provideEngineManager(
        locallyLiteRTApi: LocallyLiteRTApi
    ): EngineManager = locallyLiteRTApi

}
