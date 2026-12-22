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
     * 进入详情页后通过 Shizuku 按 PID 查询当前进程，识别应用信息并整理展示字段。
     * 父进程仅保留查询结果中的 PPID，等点击进入父进程详情页后再加载。
     *
     * @param processPid 详情路由传入的进程 PID，查询时以该 PID 当前对应的进程为准。
     * @return 整理后的进程详情；服务不可用、进程退出或读取失败时返回进程错误。
     * @since 2026-12-06
     * @lastModified 2026-12-22
     */
    override suspend fun findProcessDetails(
        processPid: Int
    ): Result<ProcessDetails, ProcessError> =
        withContext(Dispatchers.IO) {

            // 操作 1：确认进程扫描服务可用，准备失败时直接返回错误。
            prepareProcProcessScanner()
                .getOrElse { processError ->

                    return@withContext Err(processError)

                }

            runCatching {

                // 操作 2：按 PID 查询当前进程详情，进程已退出时返回错误。
                val processScanner = procProcessScanner!!

                val processDetailsDto = processScanner.findProcessDetails(processPid)
                    ?: return@runCatching Err(
                        error = ProcessError(
                            errorMessage = context.getString(R.string.process_gateway_details_unavailable_title),
                            errorCompanion = context.getString(R.string.process_gateway_details_process_exited)
                        )
                    )

                // 操作 3：从本次命令行提取候选包名，按需查询当前进程所属应用。
                val processCommand = processDetailsDto.cmdLine
                val candidatePackageName = processCommand
                    ?.takeUnless { command -> command.startsWith('/') }
                    ?.substringBefore(' ')
                    ?.substringBefore(':')
                    ?.takeIf { packageName -> packageName.isNotBlank() }
                val applicationInfo = candidatePackageName?.let { packageName ->

                    runCatching {
                        context.packageManager.getApplicationInfo(packageName, 0)
                    }.getOrNull()

                }
                val packageName = applicationInfo?.packageName

                // 操作 4：识别当前进程类型，交给详情页选择图标和应用操作入口。
                val processType = when {
                    processCommand?.startsWith('/') == true -> ProcessType.LinuxProcess
                    applicationInfo != null -> ProcessType.AndroidPackage
                    else -> ProcessType.Unknown
                }

                // 操作 5：整理展示名称，Android 应用优先使用应用名称，其余使用命令行。
                val processDisplayName = if (processType == ProcessType.AndroidPackage) {

                    processCommand?.substringBefore(delimiter = ' ')

                } else {

                    processCommand

                }
                val fallbackDisplayName = processDisplayName
                    ?: packageName
                    ?: context.getString(R.string.process_gateway_unknown_name)
                val applicationName = applicationInfo?.let { processApplicationInfo ->

                    runCatching {
                        context.packageManager.getApplicationLabel(processApplicationInfo).toString()
                    }.getOrNull()

                }
                val displayName = applicationName ?: fallbackDisplayName

                // 操作 6：组合用户名和 UID，无法读取时使用本地化占位。
                val userName = processDetailsDto.userName
                val userId = processDetailsDto.userId
                val userDisplayName = when {
                    userName != null && userId != null -> "$userName ($userId)"
                    userName != null -> userName
                    userId != null -> userId.toString()
                    else -> context.getString(R.string.process_gateway_user_unavailable)
                }

                // 操作 7：组装当前进程详情；Mapper 只保留有效 PPID，不查询父进程。
                Ok(
                    value = processDetailsDto.toProcessDetails(
                        processPid = processPid,
                        processType = processType,
                        packageName = packageName,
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
