package com.baidaidai.rootless_store.application.process

import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.gateway.ProcessGateway
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.github.michaelbull.result.Result
import javax.inject.Inject

/**
 * 按需读取指定进程的详情。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-06
 */
class FindProcessDetailsUseCase @Inject constructor(
    private val processGateway: ProcessGateway
) {

    suspend operator fun invoke(
        processInfo: ProcessInfo
    ): Result<ProcessDetails, ProcessError> {

        return processGateway.findProcessDetails(
            processInfo = processInfo
        )

    }

}
