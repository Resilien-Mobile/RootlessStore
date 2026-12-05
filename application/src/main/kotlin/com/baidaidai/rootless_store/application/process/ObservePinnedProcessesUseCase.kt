package com.baidaidai.rootless_store.application.process

import com.baidaidai.rootless_store.domain.process.repository.ProcessPinRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * 持续观察已置顶的进程标识及其顺序。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
class ObservePinnedProcessesUseCase @Inject constructor(
    private val processPinRepository: ProcessPinRepository
) {

    operator fun invoke(): Flow<List<String>> {

        return processPinRepository.observePinnedProcessIdentities()

    }

}
