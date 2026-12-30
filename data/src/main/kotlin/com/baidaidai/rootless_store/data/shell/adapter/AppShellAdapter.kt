package com.baidaidai.rootless_store.data.shell.adapter

import android.content.Context
import com.baidaidai.rootless_store.data.shell.provider.ShellExecutionContextProviderImpl
import com.baidaidai.rootless_store.domain.execution.model.ExecutionResultTag
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 以应用身份运行常驻 sh，启动时加载应用路径和环境变量。
 * 同一身份下连续输入复用进程及三条管道，切换身份时立即结束进程。
 *
 * @lastModified 2026-12-28
 */
@Singleton
class AppShellAdapter @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val shellExecutionContextProvider: ShellExecutionContextProviderImpl,
    private val androidFileSystemDefaultOperatorGateway: AndroidFileSystemDefaultOperatorGateway
) : PersistentShellAdapter {

    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null
    private var errorReader: BufferedReader? = null

    // 读取任务只随进程启停。命令写完后，两个读取协程继续向同一条消息流发送结果。
    private val coroutineScope = CoroutineScope(
        context = SupervisorJob() + Dispatchers.IO
    )
    private val results = MutableSharedFlow<ShellResult>()
    private val commandDispatcher = Dispatchers.IO.limitedParallelism(
        parallelism = 1
    )

    /**
     * 订阅应用 Shell 的输出和错误。订阅时不启动进程，也不重放旧消息。
     *
     * @lastModified 2026-12-28
     */
    override fun observeOutput(): SharedFlow<ShellResult> = results.asSharedFlow()

    /**
     * 首次提交时准备进程，之后只写入标准输入。启动和写入错误通过 [observeOutput] 发送。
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
                // 操作 1：按需启动进程，复用已有的工作目录、环境变量和三条管道。
                if (process == null) {
                    buildProcess()
                }

                // 操作 2：直接写入并刷新，只在命令末尾缺少换行时补一次。
                writer?.apply {
                    write(
                        shellCommand
                    )
                    if (shellCommand.lastOrNull() != '\n') {
                        newLine()
                    }
                    flush()
                }
            }.onErr { failure ->
                // 操作 3：释放失效的进程，保留订阅以便下一次输入重新启动。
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
     * 为应用身份的 sh 准备插件环境、初始目录和三条读写管道。
     * 进程就绪后只启动一对读取协程，进程退出时再释放管道。
     *
     * @lastModified 2026-12-28
     */
    private fun buildProcess(
    ) {

        // 操作 1：读取应用 Shell 配置，选择初始目录并转义路径中的单引号。
        val configuration = runBlocking {
            shellExecutionContextProvider.resolveAppShellContext()
        }
        val initialDirectory = if (configuration.shouldJumpToDirectory) {
            androidFileSystemDefaultOperatorGateway.getInternalFilesRootDirectoryPath()
        } else {
            "/sdcard"
        }.replace(
            oldValue = "'",
            newValue = "'\\''"
        )

        // 操作 2：叠加插件路径，保留系统的命令和动态库搜索路径。
        val processBuilder = ProcessBuilder(
            "sh"
        )
        processBuilder.environment().apply {
            this["PATH"] = configuration.environmentPath + ":" + this["PATH"].orEmpty()
            this["LD_LIBRARY_PATH"] = configuration.environmentLdPath + ":" + this["LD_LIBRARY_PATH"].orEmpty()
            putAll(
                from = configuration.environmentConfig
            )
        }

        // 操作 3：创建进程和三条管道。切换目录的指令随首条命令一起刷新。
        process = processBuilder.start().apply {
            writer = outputStream.bufferedWriter()
            reader = inputStream.bufferedReader()
            errorReader = errorStream.bufferedReader()
            writer?.write(
                "cd '$initialDirectory'\n"
            )
        }

        // 操作 4：分别监听标准输出和标准错误，收到完整的一行就发送给页面。
        val standardOutput = coroutineScope.readResults(
            reader = reader ?: return,
            resultTag = ExecutionResultTag.Normal,
            results = results
        )
        val standardError = coroutineScope.readResults(
            reader = errorReader ?: return,
            resultTag = ExecutionResultTag.Error,
            results = results
        )

        // 操作 5：退出提示排在两条管道的最后一行之后，等待过程不占用写入线程。
        coroutineScope.launch {
            standardOutput.join()
            standardError.join()

            results.emit(
                value = context.exitResult(
                    exitCode = process?.waitFor() ?: return@launch
                )
            )

            kill()
        }

        // 操作 6：最后一个订阅者离开时回收进程，避免页面销毁后仍有管道阻塞在读取上。
        coroutineScope.launch {
            results.subscriptionCount.first { count ->
                count == 0
            }
            kill()
        }

    }

    /**
     * 切换身份或进程退出时终止应用 Shell，释放三条管道的引用。
     *
     * @lastModified 2026-12-28
     */
    override fun kill(
    ) {

        // 取消监听并终止进程，解除 readLine 的阻塞。保留作用域供下次启动使用。
        coroutineScope.coroutineContext.cancelChildren()
        process?.destroyForcibly()
        process = null
        writer = null
        reader = null
        errorReader = null

    }

}
