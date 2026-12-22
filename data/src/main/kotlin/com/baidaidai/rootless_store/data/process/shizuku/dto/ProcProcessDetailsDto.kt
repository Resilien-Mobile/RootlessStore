package com.baidaidai.rootless_store.data.process.shizuku.dto

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Shizuku 进程扫描服务按 PID 返回的当前进程详情，父进程仅提供 PPID。
 *
 * @property cmdLine 当前进程命令行，参数间的空字符已转换为空格。
 * @property userName 当前进程所属用户名；无法查询时为 null。
 * @property userId 当前进程所属用户的 UID；无法读取时为 null。
 * @property runningTimeMillis 查询时的进程运行时长，单位为毫秒。
 * @property startTimeMillis 当前进程启动时间戳，单位为毫秒。
 * @property parentPid 从 /proc 读取的父进程 PID；无法读取时为 null，不附带父进程详情。
 * @since 2026-12-06
 * @lastModified 2026-12-22
 */
@Parcelize
data class ProcProcessDetailsDto(
    val cmdLine: String?,
    val userName: String?,
    val userId: Int?,
    val runningTimeMillis: Long?,
    val startTimeMillis: Long?,
    val parentPid: Int? = null
) : Parcelable
