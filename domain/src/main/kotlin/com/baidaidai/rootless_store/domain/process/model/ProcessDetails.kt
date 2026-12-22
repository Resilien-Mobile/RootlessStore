package com.baidaidai.rootless_store.domain.process.model

/**
 * 进入详情页后按 PID 加载的进程信息，供页面展示及星标、运行、结束进程等操作使用。
 * 父进程只保留 PID，点击进入对应详情页后再查询其信息。
 *
 * @property pid 当前查询的进程 PID。
 * @property processType 根据当前命令行和应用信息识别的进程类型。
 * @property processCmdLine 当前进程命令行；无法读取时为 null。
 * @property displayNameValue 整理后的进程展示名称。
 * @property userDisplayValue 整理后的用户名和 UID 展示文本。
 * @property userName 进程所属用户名；无法查询时为 null。
 * @property userId 进程所属用户的 UID；无法读取时为 null。
 * @property runningTimeMillis 查询时的运行时长，单位为毫秒。
 * @property startTimeMillis 进程启动时间戳，单位为毫秒。
 * @property parentPid 父进程 PID；无有效父进程或无法读取时为 null。
 * @since 2026-12-06
 * @lastModified 2026-12-22
 */
sealed interface ProcessDetails {

    val pid: Int
    val processType: ProcessType
    val processCmdLine: String?
    val displayNameValue: String
    val userDisplayValue: String
    val userName: String?
    val userId: Int?
    val runningTimeMillis: Long?
    val startTimeMillis: Long?
    val parentPid: Int?

}

/**
 * Android 应用进程的详情，包含应用包名，进程类型固定为 AndroidPackage。
 *
 * @property packageName 查询当前进程时识别到的应用包名。
 * @property processType 由类内部提供的固定 Android 应用进程类型，无需调用方传入。
 * @since 2026-12-12
 * @lastModified 2026-12-22
 */
data class AndroidProcessDetails(
    val packageName: String?,
    override val pid: Int,
    override val processCmdLine: String?,
    override val displayNameValue: String,
    override val userDisplayValue: String,
    override val userName: String?,
    override val userId: Int?,
    override val runningTimeMillis: Long?,
    override val startTimeMillis: Long?,
    override val parentPid: Int? = null
) : ProcessDetails {

    override val processType: ProcessType = ProcessType.AndroidPackage

}

/**
 * 非 Android 应用进程的详情，包含运行命令；未知进程也使用此模型展示。
 * 进程类型通过构造参数区分 LinuxProcess 和 Unknown。
 *
 * @property commandDisplayValue 当前读取到的完整命令行，用于详情页展示。
 * @property processType Linux 进程或未知进程的分类，用于选择页面图标。
 * @since 2026-12-12
 * @lastModified 2026-12-22
 */
data class LinuxProcessDetails(
    override val pid: Int,
    override val processCmdLine: String?,
    override val displayNameValue: String,
    val commandDisplayValue: String?,
    override val userDisplayValue: String,
    override val userName: String?,
    override val userId: Int?,
    override val runningTimeMillis: Long?,
    override val startTimeMillis: Long?,
    override val parentPid: Int? = null,
    override val processType: ProcessType = ProcessType.LinuxProcess
) : ProcessDetails
