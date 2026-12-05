package com.baidaidai.rootless_store.domain.process.model

data class ProcessInfo(
    val pid: Int,
    val processName: String?,
    val packageName: String?,
    val processType: ProcessType,
    val processIdentity: String? = null
)

enum class ProcessType {

    LinuxProcess,
    AndroidPackage,
    Unknown

}
