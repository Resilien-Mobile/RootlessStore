package com.baidaidai.rootless_store.data.shell.gateway

import com.baidaidai.rootless_store.data.shell.adapter.AdbShellAdapter
import com.baidaidai.rootless_store.data.shell.adapter.AppShellAdapter
import com.baidaidai.rootless_store.data.shell.adapter.RootShellAdapter
import com.baidaidai.rootless_store.domain.shell.gateway.PersistentShellGateway
import com.baidaidai.rootless_store.domain.shell.model.ShellEnvironment
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 按执行身份路由 Shell 页的输入。只记录当前选择，进程和三条管道由对应的适配器持有。
 *
 * @lastModified 2026-12-28
 */
@Singleton
class PersistentShellGatewayImpl @Inject constructor(
    private val appShellAdapter: AppShellAdapter,
    private val adbShellAdapter: AdbShellAdapter,
    private val rootShellAdapter: RootShellAdapter
) : PersistentShellGateway {

    private var selectedEnvironment = ShellEnvironment.AppShell

    /**
     * 选中不同身份时立即停止旧适配器。切换本身不会启动新进程或请求 Root 授权。
     *
     * @param shellEnvironment 新选中的执行身份。
     * @lastModified 2026-12-28
     */
    override fun switchShellEnvironment(
        shellEnvironment: ShellEnvironment
    ) {

        // 操作 1：重复选择同一身份时保留原进程、工作目录和环境变量。
        if (selectedEnvironment == shellEnvironment) {
            return
        }

        // 操作 2：按当前保存的身份找到旧适配器，直接终止它持有的进程。
        when (selectedEnvironment) {
            ShellEnvironment.AppShell -> {
                appShellAdapter.kill()
            }

            ShellEnvironment.AdbShell -> {
                adbShellAdapter.kill()
            }

            ShellEnvironment.RootShell -> {
                rootShellAdapter.kill()
            }
        }

        // 操作 3：旧适配器完成清理后再更新身份。新适配器在收到第一条命令时启动进程。
        selectedEnvironment = shellEnvironment

    }

    /**
     * 订阅当前身份的进程输出、错误和退出提示。订阅本身不会启动进程或请求授权。
     * 输出流不重放历史，页面应在首次提交命令前开始收集。最后一个订阅结束时释放进程。
     *
     * @param shellEnvironment 要监听的执行身份。
     * @return 当前身份共享的只读输出流。
     * @lastModified 2026-12-28
     */
    override fun observeOutput(
        shellEnvironment: ShellEnvironment
    ): SharedFlow<ShellResult> {

        when (shellEnvironment) {
            ShellEnvironment.AppShell -> {
                return appShellAdapter.observeOutput()
            }

            ShellEnvironment.AdbShell -> {
                return adbShellAdapter.observeOutput()
            }

            ShellEnvironment.RootShell -> {
                return rootShellAdapter.observeOutput()
            }
        }

    }

    /**
     * 将原始命令写入指定身份的进程，写完即可返回。执行结果和写入错误通过 [observeOutput] 发送。
     *
     * @param shellCommand 用户提交的原始命令，允许包含多行。
     * @param shellEnvironment 提交时选择的执行身份。
     * @lastModified 2026-12-28
     */
    override suspend fun executeCommand(
        shellCommand: String,
        shellEnvironment: ShellEnvironment
    ) {

        // 操作 1：页面重新创建后也以本次传入的身份为准，避免沿用之前的提权进程。
        switchShellEnvironment(
            shellEnvironment = shellEnvironment
        )

        // 操作 2：同一身份的连续输入交给同一个适配器。
        when (shellEnvironment) {
            ShellEnvironment.AppShell -> {
                return appShellAdapter.executeCommand(
                    shellCommand = shellCommand
                )
            }

            ShellEnvironment.AdbShell -> {
                return adbShellAdapter.executeCommand(
                    shellCommand = shellCommand
                )
            }

            ShellEnvironment.RootShell -> {
                return rootShellAdapter.executeCommand(
                    shellCommand = shellCommand
                )
            }
        }

    }

}
