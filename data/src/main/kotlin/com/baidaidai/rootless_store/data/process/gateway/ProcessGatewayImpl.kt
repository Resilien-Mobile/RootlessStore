package com.baidaidai.rootless_store.data.process.gateway

import IProcProcessScannerCallback
import IProcProcessScanner
import com.baidaidai.rootless_store.data.process.mapper.ProcessMapper.toProcessInfo
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcCmdlineDto
import com.baidaidai.rootless_store.data.shizuku.gateway.ShizukuPermissionGatewayImpl
import com.baidaidai.rootless_store.data.shizuku.gateway.ShizukuUserServiceGatewayImpl
import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.gateway.ProcessGateway
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.shizuku.api.ShizukuApi
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class ProcessGatewayImpl @Inject constructor(
    private val shizukuPermissionGatewayImpl: ShizukuPermissionGatewayImpl,
    private val shizukuUserServiceGatewayImpl: ShizukuUserServiceGatewayImpl,
    private val procProcessScannerUserServiceGatewayImpl: ProcProcessScannerUserServiceGatewayImpl,
    private val shizukuApi: ShizukuApi
) : ProcessGateway {

    private var procProcessScanner: IProcProcessScanner? = null
    private var isProcProcessScannerBindingRequested = false

    /**
     * 持续观察 Shizuku 进程扫描服务返回的进程快照。
     *
     * 收集时先初始化并等待扫描服务，再循环扫描并发出进程列表；每次成功发出后延迟一秒。
     * 准备或扫描返回错误时发出进程错误并结束本次收集。
     *
     * @return 包含进程列表或进程错误的 Flow。
     * @since 2026-12-02
     * @lastModified 2026-12-02
     */
    override fun observeProcessesInfoList(

    ): Flow<Result<List<ProcessInfo>, ProcessError>> =
        flow {

            // 准备进程扫描服务
            prepareProcProcessScanner()
                .getOrElse { processError ->
                    emit(
                        value = Err(processError)
                    )
                    return@flow
                }

            // 持续读取进程快照
            while (
                currentCoroutineContext().isActive
            ) {

                val processInfoList = getProcessInfoList()
                    .getOrElse { processError ->
                        emit(
                            value = Err(processError)
                        )
                        return@flow
                    }

                emit(
                    value = Ok(processInfoList)
                )
                delay(1_000L)

            }

        }

    override suspend fun killProcessByShizuku(
        progressPid: Int
    ): Result<Boolean, ProcessError> =
        withContext(Dispatchers.IO) {

            runCatching {

                if (!shizukuPermissionGatewayImpl.canUseShizuku()) {
                    return@runCatching Err(
                        ProcessError(
                            errorMessage = "Shizuku Error",
                            errorCause = "The Shizuku is unavailable.",
                            errorCompanion = "Start Shizuku before terminating a process."
                        )
                    )
                }

                if (!shizukuApi.hasShizukuPermission()) {
                    return@runCatching Ok(false)
                }

                val shizukuUserService = shizukuUserServiceGatewayImpl
                    .findShizukuUserService()
                    ?: return@runCatching Err(
                        ProcessError(
                            errorMessage = "Shizuku Error",
                            errorCause = "The Shizuku User Service is not connected.",
                            errorCompanion = "Rootless Store could not reach the Shizuku shell service."
                        )
                    )

                Ok(shizukuUserService.kill(progressPid))

            }.getOrElse { throwable ->

                Err(
                    ProcessError(
                        errorMessage = "Shizuku Error",
                        errorCause = throwable.stackTraceToString(),
                        errorCompanion = "Shizuku failed while terminating this process."
                    )
                )

            }

        }

    /**
     * 等待 Shizuku 进程扫描服务连接。
     *
     * 尝试初始化 scanner；尚在等待连接时每 100 毫秒重试一次。
     * Shizuku 不可用或初始化失败时返回错误。
     *
     * @return scanner 已连接时返回 Unit，准备失败时返回进程错误。
     * @since 2026-12-02
     * @lastModified 2026-12-02
     */
    private suspend fun prepareProcProcessScanner(

    ): Result<Unit, ProcessError> =
        runCatching {

            var isConnected = false

            while (!isConnected) {

                isConnected = initializeProcProcessScanner()
                    .getOrElse { processError ->
                        return Err(
                            error = processError
                        )
                    }

                if (!isConnected) {
                    delay(
                        timeMillis = 100L
                    )
                }

            }

            Ok(
                value = Unit
            )

        }.getOrElse { error ->

            Err(
                error = ProcessError(
                    errorMessage = "Shizuku Error",
                    errorCause = error.stackTraceToString(),
                    errorCompanion = "Shizuku failed while preparing the process scanner."
                )
            )

        }

    /**
     * 调用 getProcCmdlineDtoList ，并将 Shizuku 返回的 DTO 转换为进程信息。
     *
     * 等待扫描回调后转换整份列表；此方法不负责循环、延迟或重新连接。
     *
     * @return 扫描成功时返回进程列表，发生异常时返回进程错误。
     * @since 2026-12-02
     * @lastModified 2026-12-02
     */
    private suspend fun getProcessInfoList(

    ): Result<List<ProcessInfo>, ProcessError> {

        return runCatching {

            val processInfoList = getProcCmdlineDtoList()
                .map { procCmdlineDto ->

                    procCmdlineDto.toProcessInfo()

                }

            Ok(processInfoList)

        }.getOrElse { throwable ->

            Err(
                ProcessError(
                    errorMessage = "Shizuku Error",
                    errorCause = throwable.stackTraceToString(),
                    errorCompanion = "Shizuku failed while reading the process list."
                )
            )

        }

    }

    /**
     * 检查 Shizuku 状态，并获取或请求绑定进程扫描服务。
     *
     * 已连接时保存当前 scanner；尚未连接时最多发起一次绑定请求。
     *
     * @return 已连接时返回 true，等待连接时返回 false，不可用或初始化失败时返回进程错误。
     * @since 2026-12-02
     * @lastModified 2026-12-02
     */
    private fun initializeProcProcessScanner(

    ): Result<Boolean, ProcessError> =
        runCatching {

            // 检测 Shizuku 是否在
            // 如果不在，则两个都关掉，并且退出去
            if (!shizukuPermissionGatewayImpl.canUseShizuku()) {
                releaseProcProcessScanner()
                return@runCatching Err(
                    ProcessError(
                        errorMessage = "Shizuku Error",
                        errorCompanion = "Start Shizuku and grant permission before viewing processes."
                    )
                )
            }

            procProcessScanner = procProcessScannerUserServiceGatewayImpl
                .findProcProcessScannerUserService()

            // 说明连上 UserService 了
            // 也退出
            if (procProcessScanner != null) {
                return@runCatching Ok(true)
            }

            // 说明 shizuku 在，并且是第一次连接
            if (!isProcProcessScannerBindingRequested) {
                procProcessScannerUserServiceGatewayImpl.startProcProcessScannerUserService()
                isProcProcessScannerBindingRequested = true
            }

            Ok(false)

        }.getOrElse { throwable ->
            releaseProcProcessScanner()

            Err(
                ProcessError(
                    errorMessage = "Shizuku Error",
                    errorCause = throwable.stackTraceToString(),
                    errorCompanion = "Shizuku failed while preparing the process scanner."
                )
            )
        }

    /**
     * 清除当前 Gateway 中的进程扫描服务引用和绑定请求标记。
     *
     * 此方法只重置本地状态，不解绑或停止 Shizuku User Service。Œ
     *
     * @since 2026-12-02
     * @lastModified 2026-12-02
     */
    private fun releaseProcProcessScanner(

    ){

        procProcessScanner = null
        isProcProcessScannerBindingRequested = false

    }

    private suspend fun getProcCmdlineDtoList(): List<ProcCmdlineDto> {

        val procProcessScanner = requireNotNull(procProcessScanner)

        return suspendCancellableCoroutine { continuation ->

            procProcessScanner.scan(
                object : IProcProcessScannerCallback.Stub() {

                    override fun onResult(
                        processList: MutableList<ProcCmdlineDto>?
                    ) {
                        continuation.resume(
                            value = processList.orEmpty()
                        )
                    }

                }
            )

        }

    }

}
