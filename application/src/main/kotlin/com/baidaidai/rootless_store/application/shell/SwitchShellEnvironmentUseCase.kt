package com.baidaidai.rootless_store.application.shell

import com.baidaidai.rootless_store.domain.shell.gateway.PersistentShellGateway
import com.baidaidai.rootless_store.domain.shell.model.ShellEnvironment
import javax.inject.Inject

/**
 * 在用户选择执行身份时切换 Shell。即使用户没有再输入命令，原身份的进程也会终止。
 *
 * @lastModified 2026-12-28
 */
class SwitchShellEnvironmentUseCase @Inject constructor(
    private val persistentShellGateway: PersistentShellGateway
) {

    /**
     * @param shellEnvironment 用户选中的新执行身份。重复选择当前身份时继续保留上下文。
     * @lastModified 2026-12-28
     */
    operator fun invoke(
        shellEnvironment: ShellEnvironment
    ) {

        persistentShellGateway.switchShellEnvironment(
            shellEnvironment = shellEnvironment
        )

    }

}
