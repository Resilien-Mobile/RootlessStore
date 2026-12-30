package com.baidaidai.rootless_store.data.shell.adapter

import android.content.Context
import com.baidaidai.rootless_store.data.R
import com.baidaidai.rootless_store.domain.execution.model.ExecutionResultTag
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.io.BufferedReader

/**
 * 每个执行身份独立维护进程和三条管道。写入命令与监听输出互不依赖。
 *
 * @lastModified 2026-12-28
 */
interface PersistentShellAdapter {

    /** 只订阅此身份的新消息。创建订阅不会启动 Shell。 */
    fun observeOutput(
    ): SharedFlow<ShellResult>

    /**
     * 首次提交时准备进程，之后直接写入同一条标准输入管道。
     *
     * @param shellCommand 提交给当前身份的原始文本。
     */
    suspend fun executeCommand(
        shellCommand: String
    )

    /** 终止当前进程并停止读取，保留输出流供下一次启动使用。 */
    fun kill(
    )

}

/**
 * 在适配器的 IO 作用域中持续读取一条管道，每读到一行就通知订阅者。
 * 空字符串表示空行，只有读到 null 才表示管道结束。
 *
 * @param reader 本次进程的标准输出或标准错误读取器。
 * @param resultTag 对应管道的消息类型。
 * @param results 当前执行身份的消息流。
 * @return 当前管道的读取任务，用来确保退出提示排在最后一行之后。
 * @lastModified 2026-12-28
 */
internal fun CoroutineScope.readResults(
    reader: BufferedReader,
    resultTag: ExecutionResultTag,
    results: MutableSharedFlow<ShellResult>
): Job = launch {

    // 操作 1：独立读取当前管道，另一条管道和命令写入均可同时工作。
    runCatching {
        reader.use {
            while (true) {
                val message = reader.readLine() ?: break
                results.emit(
                    value = ShellResult(
                        resultTag = resultTag,
                        command = null,
                        output = message
                    )
                )
            }
        }
    }.onErr { failure ->
        // 操作 2：读取失败时向同一条消息流发送原始错误。
        results.emit(
            value = ShellResult(
                resultTag = ExecutionResultTag.Error,
                command = null,
                output = failure.toString()
            )
        )
    }

}

/** 两条管道都读完后，根据退出码标记最后一条进程提示。 */
internal fun Context.exitResult(
    exitCode: Int
): ShellResult {

    return ShellResult(
        resultTag = if (exitCode == 0) ExecutionResultTag.Normal else ExecutionResultTag.Error,
        command = null,
        output = getString(
            R.string.shell_session_exited,
            exitCode
        )
    )

}
