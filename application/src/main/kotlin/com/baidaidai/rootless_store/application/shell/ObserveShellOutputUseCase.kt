package com.baidaidai.rootless_store.application.shell

import com.baidaidai.rootless_store.domain.shell.gateway.PersistentShellGateway
import com.baidaidai.rootless_store.domain.shell.model.ShellEnvironment
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject

/**
 * 观察指定执行环境的 Shell 消息。同一环境的多次命令共用一个订阅。
 *
 * @lastModified 2026-12-28
 */
class ObserveShellOutputUseCase @Inject constructor(
    private val persistentShellGateway: PersistentShellGateway
) {

    /**
     * @param shellEnvironment 页面当前选择的执行环境。
     * @return 当前环境的标准输出、标准错误、执行错误和退出提示。
     * @lastModified 2026-12-28
     */
    operator fun invoke(
        shellEnvironment: ShellEnvironment
    ): SharedFlow<ShellResult> {

        return persistentShellGateway.observeOutput(
            shellEnvironment = shellEnvironment
        )

    }

}
