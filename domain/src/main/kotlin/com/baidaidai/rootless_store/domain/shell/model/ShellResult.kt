package com.baidaidai.rootless_store.domain.shell.model

import com.baidaidai.rootless_store.domain.execution.model.ExecutionResultTag

/**
 * 单次执行和持久会话共用的 Shell 记录。
 * 持久会话按管道逐行发送输出。Shell 页由 ViewModel 生成命令回显并维护历史。
 *
 * @property resultTag 区分普通内容和错误内容。标准错误本身不会结束会话。
 * @property command 显示用的命令行，单独的输出或会话提示为 null。
 * @property output 本次输出的文本或会话提示，单独记录命令时为空字符串。
 * @lastModified 2026-12-28
 */
data class ShellResult(
    val resultTag: ExecutionResultTag,
    val command: String?,
    val output: String
)
