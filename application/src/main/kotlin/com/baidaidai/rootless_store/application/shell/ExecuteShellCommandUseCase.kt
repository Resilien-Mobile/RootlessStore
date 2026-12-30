package com.baidaidai.rootless_store.application.shell

import com.baidaidai.rootless_store.domain.shell.gateway.PersistentShellGateway
import com.baidaidai.rootless_store.domain.shell.model.ShellEnvironment
import javax.inject.Inject

/**
 * 向当前执行环境提交一次输入。进程输出和写入错误由 [ObserveShellOutputUseCase] 统一提供。
 *
 * @lastModified 2026-12-28
 */
class ExecuteShellCommandUseCase @Inject constructor(
    private val persistentShellGateway: PersistentShellGateway
) {

    /**
     * @param shellCommand 用户提交的原始命令，允许包含多行。
     * @param shellEnvironment 提交时选择的执行身份。
     * @lastModified 2026-12-28
     */
    suspend operator fun invoke(
        shellCommand: String,
        shellEnvironment: ShellEnvironment
    ) {

        persistentShellGateway.executeCommand(
            shellCommand = shellCommand,
            shellEnvironment = shellEnvironment
        )

    }

}
