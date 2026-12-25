package com.baidaidai.rootless_store.core.filesystem

import com.baidaidai.rootless_store.domain.fileSystem.model.FileSystemOperationError
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import java.io.File
import javax.inject.Inject

/**
 * 设置目标文件的权限。
 *
 * @since 2026-12-25
 * @lastModified 2026-12-25
 */
class FilePermissionOperator @Inject constructor(
) {

    /**
     * 为文件的所有者设置执行权限。
     *
     * @param file 需要设置执行权限的目标文件。
     * @return 成功返回 [Unit]，失败返回包含目标路径、错误原因和堆栈的 [FileSystemOperationError]。
     * @since 2026-12-25
     * @lastModified 2026-12-25
     */
    fun setExecutable(
        file: File
    ): Result<Unit, FileSystemOperationError> {

        runCatching {
            // 操作 1：确认目标是文件。
            check(
                value = file.isFile
            ) { "The target is missing, inaccessible, or is not a regular file." }

            // 操作 2：为文件的所有者设置执行权限。
            check(
                value = file.setExecutable(
                    true
                )
            ) { "The file system could not set owner execute permission." }
        }.onErr { cause ->
            return Err(
                error = FileSystemOperationError(
                    errorMessage = "Could not set file execute permission",
                    errorCause = cause.stackTraceToString(),
                    errorCompanion = "File \"${file.path}\". ${cause.message ?: "The system did not provide a reason."}"
                )
            )
        }

        return Ok(
            value = Unit
        )

    }

}
