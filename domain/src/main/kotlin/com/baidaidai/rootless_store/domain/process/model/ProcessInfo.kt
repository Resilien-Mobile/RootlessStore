package com.baidaidai.rootless_store.domain.process.model

import kotlinx.serialization.Serializable

@Serializable
data class ProcessInfo(
    val pid: Int,
    val packageName: String?,
    val processType: ProcessType,
    val processCmdLine: String? = null // 原始 cmdline
)
