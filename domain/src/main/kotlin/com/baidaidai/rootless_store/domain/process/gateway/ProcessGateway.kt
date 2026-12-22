package com.baidaidai.rootless_store.domain.process.gateway

import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.github.michaelbull.result.Result
import kotlinx.coroutines.flow.Flow

interface ProcessGateway {

    fun observeProcessesInfoList(): Flow<Result<List<ProcessInfo>, ProcessError>>

    /**
     * 按 PID 查询当前进程详情，供进入页面后按需加载，不提前查询父进程。
     *
     * @param processPid 详情页要加载的进程 PID。
     * @return 当前进程详情，或服务不可用、进程退出及读取失败对应的错误。
     * @since 2026-12-06
     * @lastModified 2026-12-22
     */
    suspend fun findProcessDetails(
        processPid: Int
    ): Result<ProcessDetails, ProcessError>

    suspend fun killProcessByShizuku(
        progressPid: Int
    ): Result<Boolean, ProcessError>

}
