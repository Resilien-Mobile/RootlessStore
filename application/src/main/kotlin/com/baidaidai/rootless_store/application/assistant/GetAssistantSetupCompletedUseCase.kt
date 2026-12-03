package com.baidaidai.rootless_store.application.assistant

import com.baidaidai.rootless_store.domain.assistant.repository.AssistantPreferencesRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * 单次查询用户是否完成 Assistant 引导。
 *
 * @return 已完成引导时返回 true，否则返回 false。
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
class GetAssistantSetupCompletedUseCase @Inject constructor(
    private val assistantPreferencesRepository: AssistantPreferencesRepository
) {

    suspend operator fun invoke(): Boolean {

        return assistantPreferencesRepository
            .observeAssistantSetupCompleted()
            .first()

    }

}
