package com.baidaidai.rootless_store.domain.process.model

/**
 * 单次扫描获得的进程详情，包含整理后的展示名称和用户信息。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-12
 */
sealed interface ProcessDetails {

    val pid: Int
    val processCmdLine: String?
    val displayNameValue: String
    val userDisplayValue: String
    val userName: String?
    val userId: Int?
    val runningTimeMillis: Long?
    val startTimeMillis: Long?

}

/**
 * Android 应用进程的详情，包含应用包名。
 *
 * @since 2026-12-12
 * @lastModified 2026-12-12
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
    override val startTimeMillis: Long?
) : ProcessDetails

/**
 * 非 Android 应用进程的详情，包含运行命令；未知进程也使用此模型展示。
 *
 * @since 2026-12-12
 * @lastModified 2026-12-12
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
    override val startTimeMillis: Long?
) : ProcessDetails
