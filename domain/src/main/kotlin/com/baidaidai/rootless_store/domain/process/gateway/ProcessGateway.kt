package com.baidaidai.rootless_store.domain.process.gateway

import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.github.michaelbull.result.Result
import kotlinx.coroutines.flow.Flow

interface ProcessGateway {

    fun observeProcessesInfoList(): Flow<Result<List<ProcessInfo>, ProcessError>>

    /**
     * 按需读取所选进程的详情，失败时返回进程错误。
     *
     * @since 2026-12-06
     * @lastModified 2026-12-06
     */
    suspend fun findProcessDetails(
        processInfo: ProcessInfo
    ): Result<ProcessDetails, ProcessError>

    suspend fun killProcessByShizuku(
        progressPid: Int
    ): Result<Boolean, ProcessError>

}
