package com.baidaidai.rootless_store.domain.process.model

/**
 * 单次扫描获得的进程详情，包含整理后的展示名称和用户信息。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-12
 */
data class ProcessDetails(
    val pid: Int,
    val processCmdLine: String?,  // 原始cmd line信息
    val packageName: String?,
    val processType: ProcessType,
    val displayValue: String,  // 能被处理过的，专为display而使用的
    val processDisplayValue: String,  // 若非Android App，则以Linux Process进行展示
    val commandDisplayValue: String?, // 若为Linux Process，则会显示运行的命令
    val userDisplayValue: String, // U0a_1238 (1234)
    val userName: String?, // U0a_1238
    val userId: Int?, // 1234
    val runningTimeMillis: Long?,
    val startTimeMillis: Long?,

    val processIdentity: String?,  // 原始cmdLine信息，
)
