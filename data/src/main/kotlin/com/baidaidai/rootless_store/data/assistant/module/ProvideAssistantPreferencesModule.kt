package com.baidaidai.rootless_store.data.assistant.module

import com.baidaidai.rootless_store.data.assistant.repository.AssistantPreferencesRepositoryImpl
import com.baidaidai.rootless_store.domain.assistant.repository.AssistantPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ProvideAssistantPreferencesModule {

    @Binds
    abstract fun ProvideAssistantPreferencesRepository(
        assistantPreferencesRepositoryImpl: AssistantPreferencesRepositoryImpl
    ): AssistantPreferencesRepository

}
