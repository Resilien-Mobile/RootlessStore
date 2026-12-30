package com.baidaidai.rootless_store.data.shell.adapter

import IPersistentShellCallback
import IPersistentShellSession
import IShellService
import android.content.Context
import android.os.IBinder
import com.baidaidai.rootless_store.data.R
import com.baidaidai.rootless_store.data.shizuku.gateway.ShizukuUserServiceGatewayImpl
import com.baidaidai.rootless_store.domain.execution.model.ExecutionResultTag
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 将完整命令和应用端回调交给 Shizuku。远端持有进程和三条标准流，
 * 应用端将 onResult 和 onError 收到的每一行转换为 [ShellResult]。
 *
 * @lastModified 2026-12-28
 */
@Singleton
class AdbShellAdapter @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val shizukuUserServiceGateway: ShizukuUserServiceGatewayImpl
) : PersistentShellAdapter {

    private var process: IPersistentShellSession? = null
    private var callback: IPersistentShellCallback? = null
    private val coroutineScope = CoroutineScope(
        context = SupervisorJob() + Dispatchers.IO
    )
    private val results = MutableSharedFlow<ShellResult>(
        extraBufferCapacity = 64
    )
    private val commandDispatcher = Dispatchers.IO.limitedParallelism(
        parallelism = 1
    )

    // Shizuku 异常退出时无法再收到进程退出通知，释放失效句柄并通知页面。
    private val serviceDeath = IBinder.DeathRecipient {
        kill()
        coroutineScope.launch {
            results.emit(
                value = ShellResult(
                    resultTag = ExecutionResultTag.Error,
                    command = null,
                    output = context.getString(
                        R.string.process_gateway_shizuku_unavailable_cause
                    )
                )
            )
        }
    }

    /**
     * 订阅远端 sh 的输出和错误。订阅时不启动进程，也不重放旧消息。
     *
     * @lastModified 2026-12-28
     */
    override fun observeOutput(
    ): SharedFlow<ShellResult> = results.asSharedFlow()

    /**
     * 每次提交调用一次远端 executeCommand，同一会话内的命令共用回调。
     *
     * @param shellCommand 原始命令，保留多行内容。
     * @lastModified 2026-12-28
     */
    override suspend fun executeCommand(
        shellCommand: String
    ) {

        withContext(
            context = commandDispatcher
        ) {
            runCatching {
                // 操作 1：首次提交时获取远端句柄并准备应用端回调。
                if (process == null) {
                    val service = shizukuUserServiceGateway.findShizukuUserService()
                    if (service == null) {
                        results.emit(
                            value = ShellResult(
                                resultTag = ExecutionResultTag.Error,
                                command = null,
                                output = context.getString(
                                    R.string.process_gateway_shizuku_unavailable_cause
                                )
                            )
                        )
                        return@withContext
                    }
                    buildProcess(
                        service = service
                    )
                }

                // 操作 2：原样提交完整命令，由 Shizuku 写入标准输入并逐行回调。
                process?.executeCommand(
                    shellCommand,
                    callback ?: return@withContext
                )
            }.onErr { failure ->
                // 操作 3：Binder 调用失败时清理当前会话，下一条命令可以重新连接。
                kill()
                results.emit(
                    value = ShellResult(
                        resultTag = ExecutionResultTag.Error,
                        command = null,
                        output = failure.toString()
                    )
                )
            }
        }

    }

    /**
     * 为当前远端进程创建应用端回调，分别接收标准输出、标准错误和退出通知。
     *
     * @param service 已连接的 Shizuku 服务。
     * @lastModified 2026-12-28
     */
    private fun buildProcess(
        service: IShellService
    ) {

        // 操作 1：两条输出回调各自处理完整的一行，命令回显仍由页面模型负责。
        callback = object : IPersistentShellCallback.Stub() {
            override fun onResult(
                result: String
            ) {
                publish(
                    result = ShellResult(
                        resultTag = ExecutionResultTag.Normal,
                        command = null,
                        output = result
                    )
                )
            }
            override fun onError(
                error: String
            ) {
                publish(
                    result = ShellResult(
                        resultTag = ExecutionResultTag.Error,
                        command = null,
                        output = error
                    )
                )
            }
            override fun onProcessExited(
                exitCode: Int
            ) {
                publish(
                    result = context.exitResult(
                        exitCode = exitCode
                    ),
                    processExited = true
                )
            }

            /**
             * 忽略已关闭会话的迟到回调。缓冲区满时按回调顺序挂起发送，
             * 让 Binder 线程及时返回，并在退出提示交付后释放当前会话。
             */
            private fun publish(
                result: ShellResult,
                processExited: Boolean = false
            ) {

                if (callback !== this) return

                // 发了后，优先尝试tryEmit
                // 如果发成功了，则退出
                // 否则尝试suspend的emit
                results.tryEmit(
                    result
                ).let { bool ->
                    if (bool){
                        if (processExited) kill()
                        return
                    }
                }

                val currentCallback = this
                coroutineScope.launch(
                    start = CoroutineStart.UNDISPATCHED
                ) {
                    results.emit(
                        value = result
                    )
                    if (processExited && callback === currentCallback) {
                        kill()
                    }
                }

            }
        }

        // 操作 2：建立会话并监听 Shizuku 服务退出，首条命令到达时才启动 sh。
        process = service.openPersistentSession()
        process
            ?.asBinder()
            ?.linkToDeath(
                serviceDeath,
                0
            )

        // 操作 3：最后一个订阅者离开后停止远端进程。
        coroutineScope.launch {
            results.subscriptionCount.first { count ->
                count == 0
            }
            kill()
        }

    }

    /**
     * 切换身份、页面销毁或进程退出时，停止接收旧回调并终止远端 sh。
     *
     * @lastModified 2026-12-28
     */
    override fun kill(
    ) {

        callback = null
        coroutineScope.coroutineContext.cancelChildren()
        runCatching {
            process?.asBinder()?.unlinkToDeath(
                serviceDeath,
                0
            )
        }
        runCatching { process?.kill() }
        process = null

    }

}
