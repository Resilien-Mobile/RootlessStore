package com.baidaidai.rootless_store.domain.shell.gateway

import com.baidaidai.rootless_store.domain.shell.model.ShellEnvironment
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import kotlinx.coroutines.flow.SharedFlow

/**
 * Shell 页的持久执行入口。连续输入复用当前身份的进程，切换身份时终止旧进程。
 * WebUI 和 CodeBrick 仍通过 [ExecuteShellGateway] 单次执行。
 *
 * @lastModified 2026-12-28
 */
interface PersistentShellGateway {

    /**
     * 切换执行身份时立即通知旧适配器停止。新身份首次执行命令时才启动进程。
     *
     * @param shellEnvironment 页面选中的新执行身份。重复选择同一身份时保留当前进程。
     * @lastModified 2026-12-28
     */
    fun switchShellEnvironment(
        shellEnvironment: ShellEnvironment
    )

    /**
     * 订阅当前身份的进程输出、错误和退出提示。订阅本身不会启动进程或请求授权。
     * 输出流不重放历史，页面应在首次提交命令前开始收集。最后一个订阅结束时释放进程。
     *
     * @param shellEnvironment 要监听的执行身份。
     * @return 当前身份共享的只读输出流。
     * @lastModified 2026-12-28
     */
    fun observeOutput(
        shellEnvironment: ShellEnvironment
    ): SharedFlow<ShellResult>

    /**
     * 将原始命令写入指定身份的进程，写完即可返回。执行结果和写入错误通过 [observeOutput] 发送。
     *
     * @param shellCommand 用户提交的原始命令，允许包含多行。
     * @param shellEnvironment 提交时选择的执行身份。
     * @lastModified 2026-12-28
     */
    suspend fun executeCommand(
        shellCommand: String,
        shellEnvironment: ShellEnvironment
    )

}
