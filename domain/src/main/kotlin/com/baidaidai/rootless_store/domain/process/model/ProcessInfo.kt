package com.baidaidai.rootless_store.domain.process.model

import kotlinx.serialization.Serializable

/**
 * 进程的基础信息，主要用于展示进程列表；打开详情页时仅传递其中的 PID。
 *
 * @property pid 进程 PID。
 * @property packageName 进程所属 Android 应用的包名；非应用进程或无法识别时为 null。
 * @property processType 进程类型，区分 Android 应用进程、Linux 进程和未知进程。
 * @property processCmdLine 原始进程命令行；无法获取时为 null。
 */
@Serializable
data class ProcessInfo(
    val pid: Int,
    val packageName: String?,
    val processType: ProcessType,
    val processCmdLine: String? = null
)
