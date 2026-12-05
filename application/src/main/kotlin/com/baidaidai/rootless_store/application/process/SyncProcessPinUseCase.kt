package com.baidaidai.rootless_store.application.process

import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.repository.ProcessPinRepository
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import javax.inject.Inject

/**
 * 根据目标状态同步进程的置顶记录。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
class SyncProcessPinUseCase @Inject constructor(
    private val processPinRepository: ProcessPinRepository
) {

    suspend operator fun invoke(
        processIdentity: String,
        isPinned: Boolean
    ): Result<Unit, ProcessError> {

        runCatching {

            if (isPinned) {

                processPinRepository.addPinnedProcess(
                    processIdentity = processIdentity
                )

            } else {

                processPinRepository.deletePinnedProcess(
                    processIdentity = processIdentity
                )

            }

        }.getOrElse { throwable ->

            return Err(
                ProcessError(
                    errorMessage = "Cannot update pinned process",
                    errorCause = throwable.stackTraceToString(),
                    errorCompanion = "The process pin state could not be saved."
                )
            )

        }

        return Ok(Unit)

    }

}
