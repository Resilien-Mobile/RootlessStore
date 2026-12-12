package com.baidaidai.rootless_store.data.process.shizuku.dto

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Shizuku 进程扫描服务返回的详情快照。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-06
 */
@Parcelize
data class ProcProcessDetailsDto(
    val command: String?,
    val userName: String?,
    val userId: Int?,
    val runningTimeMillis: Long?,
    val startTimeMillis: Long?
) : Parcelable
