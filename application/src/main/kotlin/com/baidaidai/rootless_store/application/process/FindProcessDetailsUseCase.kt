package com.baidaidai.rootless_store.application.process

import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.gateway.ProcessGateway
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.github.michaelbull.result.Result
import javax.inject.Inject

/**
 * 在进入详情页后按 PID 查询当前进程，父进程信息留到点击进入对应页面时再加载。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-22
 */
class FindProcessDetailsUseCase @Inject constructor(
    private val processGateway: ProcessGateway
) {

    /**
     * 查询当前 PID 对应的进程详情。
     *
     * @param processPid 详情页路由传入的进程 PID。
     * @return 当前进程详情或查询错误。
     */
    suspend operator fun invoke(
        processPid: Int
    ): Result<ProcessDetails, ProcessError> {

        // 操作 1：将路由 PID 交给 Gateway，按需读取当前进程信息。
        return processGateway.findProcessDetails(
            processPid = processPid
        )

    }

}
