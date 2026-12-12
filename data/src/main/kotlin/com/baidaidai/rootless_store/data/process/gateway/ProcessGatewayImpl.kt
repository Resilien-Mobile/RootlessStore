package com.baidaidai.rootless_store.data.process.gateway

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.baidaidai.rootless_store.data.R

import IProcProcessScannerCallback
import IProcProcessScanner
import com.baidaidai.rootless_store.data.process.mapper.ProcessMapper.toProcessInfo
import com.baidaidai.rootless_store.data.process.mapper.ProcessMapper.toProcessDetails
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcCmdlineDto
import com.baidaidai.rootless_store.data.shizuku.gateway.ShizukuPermissionGatewayImpl
import com.baidaidai.rootless_store.data.shizuku.gateway.ShizukuUserServiceGatewayImpl
import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.gateway.ProcessGateway
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessType
import com.baidaidai.rootless_store.domain.shizuku.api.ShizukuApi
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class ProcessGatewayImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val shizukuPermissionGatewayImpl: ShizukuPermissionGatewayImpl,
    private val shizukuUserServiceGatewayImpl: ShizukuUserServiceGatewayImpl,
    private val procProcessScannerUserServiceGatewayImpl: ProcProcessScannerUserServiceGatewayImpl,
    private val shizukuApi: ShizukuApi
) : ProcessGateway {

    @Volatile
    private var procProcessScanner: IProcProcessScanner? = null
    private val procProcessScannerObserverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var procProcessScannerObserverJob: Job? = null

    /**
     * 持续观察 Shizuku 进程扫描服务返回的进程快照。
     *
     * 收集时先获取已连接的扫描服务，再循环扫描并发出进程列表；每次成功发出后延迟一秒。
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

    /**
     * 读取指定进程的详情，核对 PID 并整理名称及用户展示信息。
     *
     * @since 2026-12-06
     * @lastModified 2026-12-12
     */
    override suspend fun findProcessDetails(
        processInfo: ProcessInfo
    ): Result<ProcessDetails, ProcessError> =
        withContext(Dispatchers.IO) {

            prepareProcProcessScanner()
                .getOrElse { processError ->

                    return@withContext Err(processError)

                }

            runCatching {

                val processScanner = procProcessScanner!!

                val processDetailsDto = processScanner.findProcessDetails(processInfo.pid)
                    ?: return@runCatching Err(
                        error = ProcessError(
                            errorMessage = context.getString(R.string.process_gateway_details_unavailable_title),
                            errorCompanion = context.getString(R.string.process_gateway_details_process_exited)
                        )
                    )

                // 比较列表扫描和详情读取时的命令行，避免 PID 被复用后展示其他进程。
                // 任一命令行不可用时无法比较；命令行相同也不能完全排除 PID 复用。
                if (processInfo.processCmdLine != null && processDetailsDto.cmdLine != null &&
                    processInfo.processCmdLine != processDetailsDto.cmdLine
                ) {
                    return@runCatching Err(
                        error = ProcessError(
                            errorMessage = context.getString(R.string.process_gateway_details_unavailable_title),
                            errorCompanion = context.getString(R.string.process_gateway_details_process_exited)
                        )
                    )
                }

                // 整理进程名称和 App 展示名称。
                val processDisplayName = if (processInfo.processType == ProcessType.AndroidPackage) {

                    processInfo.processCmdLine?.substringBefore(delimiter = ' ')

                } else {

                    processInfo.processCmdLine

                }
                val fallbackDisplayName = processDisplayName
                    ?: processInfo.packageName
                    ?: context.getString(R.string.process_gateway_unknown_name)
                val applicationName = if (processInfo.processType == ProcessType.AndroidPackage) {

                    processInfo.packageName?.let { packageName ->

                        findApplicationDisplayName(packageName = packageName)

                    }

                } else {

                    null

                }
                val displayName = applicationName ?: fallbackDisplayName

                // 整理用户名称和 UID，无法读取时使用本地化占位。
                val userName = processDetailsDto.userName
                val userId = processDetailsDto.userId
                val userDisplayName = when {
                    userName != null && userId != null -> "$userName ($userId)"
                    userName != null -> userName
                    userId != null -> userId.toString()
                    else -> context.getString(R.string.process_gateway_user_unavailable)
                }

                Ok(
                    value = processDetailsDto.toProcessDetails(
                        processInfo = processInfo,
                        displayName = displayName,
                        userDisplayName = userDisplayName
                    )
                )

            }.getOrElse { throwable ->

                Err(
                    error = ProcessError(
                        errorMessage = context.getString(R.string.process_gateway_details_unavailable_title),
                        errorCause = throwable.stackTraceToString(),
                        errorCompanion = context.getString(R.string.process_gateway_details_read_failed)
                    )
                )

            }

        }

    /**
     * 读取 Android 应用的展示名称；应用不可访问时返回 null。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
     */
    private fun findApplicationDisplayName(
        packageName: String
    ): String? {

        return runCatching {

            val packageManager = context.packageManager
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()

        }.getOrNull()

    }

    override suspend fun killProcessByShizuku(
        progressPid: Int
    ): Result<Boolean, ProcessError> =
        withContext(Dispatchers.IO) {

            runCatching {

                if (!shizukuPermissionGatewayImpl.canUseShizuku()) {
                    return@runCatching Err(
                        ProcessError(
                            errorMessage = context.getString(R.string.process_gateway_shizuku_error_title),
                            errorCause = context.getString(R.string.process_gateway_shizuku_unavailable_cause),
                            errorCompanion = context.getString(R.string.process_gateway_start_shizuku_to_terminate)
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
                            errorMessage = context.getString(R.string.process_gateway_shizuku_error_title),
                            errorCause = context.getString(R.string.process_gateway_user_service_disconnected_cause),
                            errorCompanion = context.getString(R.string.process_gateway_shell_service_unreachable)
                        )
                    )

                Ok(shizukuUserService.kill(progressPid))

            }.getOrElse { throwable ->

                Err(
                    ProcessError(
                        errorMessage = context.getString(R.string.process_gateway_shizuku_error_title),
                        errorCause = throwable.stackTraceToString(),
                        errorCompanion = context.getString(R.string.process_gateway_termination_failed)
                    )
                )

            }

        }

    /**
     * 获取用户已激活的 Shizuku 进程扫描服务，并启动连接状态监听。
     *
     * Shizuku 或 scanner 不可用时返回错误，且不主动发起服务绑定。
     *
     * @return scanner 已连接时返回 Unit，准备失败时返回进程错误。
     * @since 2026-12-02
     * @lastModified 2026-12-03
     */
    private suspend fun prepareProcProcessScanner(

    ): Result<Unit, ProcessError> =
        runCatching {

            if (!shizukuPermissionGatewayImpl.canUseShizuku()) {
                releaseProcProcessScanner()
                return Err(
                    error = ProcessError(
                        errorMessage = context.getString(R.string.process_gateway_shizuku_error_title),
                        errorCompanion = context.getString(R.string.process_gateway_permission_required)
                    )
                )
            }

            val scanner = procProcessScannerUserServiceGatewayImpl
                .findProcProcessScannerUserService()
                ?.takeIf { service ->
                    service.asBinder().isBinderAlive
                }
                ?: run {
                    releaseProcProcessScanner()
                    return Err(
                        error = ProcessError(
                            errorMessage = context.getString(R.string.process_gateway_service_unavailable_title),
                            errorCompanion = context.getString(R.string.process_gateway_activate_service)
                        )
                    )
                }

            procProcessScanner = scanner
            dispatchProcProcessScannerAvailabilityObserver()

            Ok(
                value = Unit
            )

        }.getOrElse { error ->

            Err(
                error = ProcessError(
                    errorMessage = context.getString(R.string.process_gateway_shizuku_error_title),
                    errorCause = error.stackTraceToString(),
                    errorCompanion = context.getString(R.string.process_gateway_prepare_failed)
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
                    errorMessage = context.getString(R.string.process_gateway_shizuku_error_title),
                    errorCause = throwable.stackTraceToString(),
                    errorCompanion = context.getString(R.string.process_gateway_read_failed)
                )
            )

        }

    }

    /**
     * 启动进程扫描服务状态监听。
     *
     * 服务状态变为不可用时，清除本类持有的 scanner 并结束监听。
     * 状态检查的间隔由服务 Gateway 提供的 Flow 决定。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    @Synchronized
    private fun dispatchProcProcessScannerAvailabilityObserver() {

        procProcessScannerObserverJob?.cancel()
        procProcessScannerObserverJob = procProcessScannerObserverScope.launch {

            procProcessScannerUserServiceGatewayImpl
                .observeProcProcessScannerUserServiceAvailability()
                .first { isAvailable ->

                    !isAvailable

                }

            releaseProcProcessScanner()

        }

    }

    /**
     * 清除当前 Gateway 中的进程扫描服务引用。
     *
     * 此方法只重置本地状态，不解绑或停止 Shizuku User Service。
     *
     * @since 2026-12-02
     * @lastModified 2026-12-03
     */
    private fun releaseProcProcessScanner(

    ){

        procProcessScanner = null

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
