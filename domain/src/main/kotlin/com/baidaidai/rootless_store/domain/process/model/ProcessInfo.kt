package com.baidaidai.rootless_store.domain.process.model

import kotlinx.serialization.Serializable

@Serializable
data class ProcessInfo(
    val pid: Int,
    val processName: String?,
    val packageName: String?,
    val processType: ProcessType,
    val processIdentity: String? = null // 原始 cmdline
)

@Serializable
enum class ProcessType {

    LinuxProcess,
    AndroidPackage,
    Unknown

}
