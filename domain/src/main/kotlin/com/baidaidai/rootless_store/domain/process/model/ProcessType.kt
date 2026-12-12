package com.baidaidai.rootless_store.domain.process.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProcessType {

    LinuxProcess,
    AndroidPackage,
    Unknown

}
