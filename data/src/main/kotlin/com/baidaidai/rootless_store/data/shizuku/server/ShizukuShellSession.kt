package com.baidaidai.rootless_store.data.shizuku.server

import IPersistentShellCallback
import IPersistentShellSession
import android.os.IBinder
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.BufferedWriter

/**
 * 在 Shizuku 服务内持有一个常驻 sh 和它的三条标准流。
 * 同一进程的标准输出和标准错误各自逐行回调，进程退出后再通知应用。
 *
 * @lastModified 2026-12-28
 */
internal class ShizukuShellSession(
) : IPersistentShellSession.Stub() {

    private lateinit var process: Process
    private lateinit var writer: BufferedWriter
    private var client: IBinder? = null
    private val coroutineScope = CoroutineScope(
        context = SupervisorJob() + Dispatchers.IO
    )
    private val clientDeath = IBinder.DeathRecipient {
        kill()
    }

    /**
     * 一次写入应用提交的完整命令。启动和写入失败通过 [IPersistentShellCallback.onError] 上报。
     *
     * @param shellCommand 保留内部换行的原始命令。
     * @param callback 应用端为本次会话创建的回调，连续命令复用同一个实例。
     * @lastModified 2026-12-28
     */
    override fun executeCommand(
        shellCommand: String,
        callback: IPersistentShellCallback
    ) {

        runCatching {
            // 操作 1：第一条命令启动 sh 并绑定回调，后续命令沿用当前进程的工作目录和环境变量。
            if (!::process.isInitialized) {
                buildProcess(
                    callback = callback
                )
            }

            // 操作 2：只补缺少的行尾，立即刷新标准输入。
            writer.write(
                shellCommand
            )
            if (shellCommand.lastOrNull() != '\n') {
                writer.newLine()
            }
            writer.flush()
        }.onErr { failure ->

            // 操作 3：启动失败时允许下次重新启动，写入失败时结束失效进程并等待退出回调。
            runCatching {
                callback.onError(
                    failure.toString()
                )
            }.onErr {
                kill()
                return
            }
            if (::process.isInitialized && process.isAlive) {
                process.destroyForcibly()
            }

        }

    }

    /**
     * 为常驻 sh 准备标准输入和两条互相独立的输出流。
     * 读取器负责识别换行和流末尾，空行与没有行尾的最后一行都会交付应用。
     *
     * @param callback 接收每一行标准输出、标准错误以及最终的进程退出码。
     * @lastModified 2026-12-28
     */
    private fun buildProcess(
        callback: IPersistentShellCallback
    ) {

        // 操作 1：监听应用进程退出，创建 sh 并取得三条标准流。
        if (client == null) {
            callback.asBinder().linkToDeath(
                clientDeath,
                0
            )
            client = callback.asBinder()
        }
        process = ProcessBuilder(
            "sh"
        ).start()

        writer = process.outputStream.bufferedWriter()
        val reader = process.inputStream.bufferedReader()
        val errorReader = process.errorStream.bufferedReader()

        // 操作 2：标准输出每读到一行就直接调用应用端的 onResult。
        val standardOutput = coroutineScope.launch {
            runCatching {
                reader.use {
                    while (true) {
                        val result = reader.readLine() ?: break
                        callback.onResult(
                            result
                        )
                    }
                }
            }.onErr { failure ->
                runCatching {
                    callback.onError(
                        failure.toString()
                    )
                }.onErr {
                    kill()
                }
            }
        }

        // 操作 3：标准错误独立读取，命令写入 stderr 不会中断常驻进程。
        val standardError = coroutineScope.launch {
            runCatching {
                errorReader.use {
                    while (true) {
                        val error = errorReader.readLine() ?: break
                        callback.onError(
                            error
                        )
                    }
                }
            }.onErr { failure ->
                runCatching {
                    callback.onError(
                        failure.toString()
                    )
                }.onErr {
                    kill()
                }
            }
        }

        // 操作 4：等待两条输出流的末行交付后，单独通知进程退出。
        coroutineScope.launch {

            standardOutput.join()
            standardError.join()
            val exitCode = process.waitFor()
            runCatching {
                callback.onProcessExited(
                    exitCode
                )
            }
            kill()

        }

        // 操作 5：只在进程启动时进入默认目录，与第一条命令一起刷新。
        // 暂时取消
//        writer.write(
//            "cd '/sdcard'\n"
//        )

    }

    /**
     * 切换身份、客户端死亡或进程正常退出时，释放当前会话的进程和流。
     *
     * @lastModified 2026-12-28
     */
    override fun kill(
    ) {

        // 操作 1：停止回调，终止进程以解除两条标准流的阻塞读取。
        coroutineScope.cancel()
        if (::process.isInitialized && process.isAlive) {
            process.destroyForcibly()
        }

        // 操作 2：两个读取器由各自的 use 关闭，释放写入器并解除客户端死亡监听。
        if (::writer.isInitialized) {
            runCatching { writer.close() }
        }
        runCatching {
            client?.unlinkToDeath(
                clientDeath,
                0
            )
        }
        client = null

    }

}
