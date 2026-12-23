package com.baidaidai.rootless_store.data.assistant.api.assistant.dto

import kotlinx.serialization.Serializable

/**
 * Shell 命令生成的模型原始输出容器（lenient 解码用，字段全 String?）。
 */
@Serializable
data class ShellCommandResponseDto(
    val status: String? = null,
    val shellCode: String? = null,
)
