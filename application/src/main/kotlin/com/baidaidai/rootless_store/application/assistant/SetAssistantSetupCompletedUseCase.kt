package com.baidaidai.rootless_store.application.assistant

import com.baidaidai.rootless_store.domain.assistant.repository.AssistantPreferencesRepository
import javax.inject.Inject

/**
 * 保存 Assistant 首次引导已完成的偏好状态。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
class SetAssistantSetupCompletedUseCase @Inject constructor(
    private val assistantPreferencesRepository: AssistantPreferencesRepository
) {

    /**
     * 将 Assistant 引导完成状态设置为已完成。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    suspend operator fun invoke(): Unit {

        assistantPreferencesRepository.setAssistantSetupCompleted(completed = true)

    }

}
