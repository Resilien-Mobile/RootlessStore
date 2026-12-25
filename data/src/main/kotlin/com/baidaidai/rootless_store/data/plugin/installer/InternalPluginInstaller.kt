package com.baidaidai.rootless_store.data.plugin.installer

import com.baidaidai.rootless_store.core.filesystem.AndroidDirectoryProvider
import com.baidaidai.rootless_store.core.filesystem.FilePermissionOperator
import com.baidaidai.rootless_store.core.filesystem.addChild
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemDeleteOperatorGatewayImpl
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemUnzipOperatorGatewayImpl
import com.baidaidai.rootless_store.data.market.remote.datasource.MarketPackageRemoteDataSource
import com.baidaidai.rootless_store.data.plugin.archive.LocalPluginArchiveReader
import com.baidaidai.rootless_store.data.plugin.filesystem.PluginDirectories
import com.baidaidai.rootless_store.domain.fileSystem.model.FileSystemOperationError
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import java.io.File
import javax.inject.Inject

/**
 * 将本地归档或市场归档安装到应用的私有插件目录，并处理该目录中的卸载。
 * 调用方负责切换到文件操作所需的 IO 调度器。
 *
 * @lastModified 2026-12-25
 */
class InternalPluginInstaller @Inject constructor(
    private val androidDirectoryProvider: AndroidDirectoryProvider,
    private val pluginDirectories: PluginDirectories,
    private val filePermissionOperator: FilePermissionOperator,
    private val fileSystemDeleteOperator: AndroidFileSystemDeleteOperatorGatewayImpl,
    private val fileSystemUnzipOperator: AndroidFileSystemUnzipOperatorGatewayImpl,
    private val marketPackageRemoteDataSource: MarketPackageRemoteDataSource,
    private val localPluginArchiveReader: LocalPluginArchiveReader
) {

    /**
     * 从原生归档读取清单，再将插件安装到应用私有目录。
     *
     * @param packageFile 已识别为普通插件的本地 ZIP 归档。
     * @return 清单读取或文件安装的结果。
     * @lastModified 2026-12-25
     */
    internal suspend fun install(
        packageFile: File
    ): Result<Unit, PluginError> {

        // 操作 1：从本地归档读取完整的原生插件清单。
        val pluginManifest = localPluginArchiveReader.readNativePluginManifest(
            packageFile = packageFile
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：校验并创建插件目录。
        val pluginDirectory = preparePluginDirectory(
            pluginPackageName = pluginManifest.pluginPackageName
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 3：将本地归档直接解包到插件目录。
        runCatching {
            fileSystemUnzipOperator.unzipFromFileToDirectory(
                originFile = packageFile,
                targetDirectory = pluginDirectory
            )
        }.onErr { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't Un-Zip / install Plugin",
                    errorCause = error.stackTraceToString(),
                    errorCompanion = "Rootless Store could not extract the plugin into app storage."
                )
            )
        }

        // 操作 4：设置入口及清单指定文件的执行权限，返回赋权结果。
        return configurePluginPermissions(
            pluginDirectory = pluginDirectory,
            pluginManifest = pluginManifest
        )

    }

    // 给Shell插件提供的冗余安装
    /**
     * 将已准备的本地归档解压到应用插件目录，并设置执行权限。
     *
     * @param packageFile 已识别格式的插件归档。
     * @param pluginManifest 与归档对应的插件清单。
     * @return 文件安装状态或对应的安装错误。
     * @lastModified 2026-12-25
     */
    internal suspend fun install(
        packageFile: File,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        // 操作 1：校验并创建插件目录。
        val pluginDirectory = preparePluginDirectory(
            pluginPackageName = pluginManifest.pluginPackageName
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：将本地归档直接解包到插件目录。
        runCatching {
            fileSystemUnzipOperator.unzipFromFileToDirectory(
                originFile = packageFile,
                targetDirectory = pluginDirectory
            )
        }.onErr { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't Un-Zip / install Plugin",
                    errorCause = error.stackTraceToString(),
                    errorCompanion = "Rootless Store could not extract the plugin into app storage."
                )
            )
        }

        // 操作 3：设置入口及清单指定文件的执行权限，返回赋权结果。
        return configurePluginPermissions(
            pluginDirectory = pluginDirectory,
            pluginManifest = pluginManifest
        )

    }

    /**
     * 下载安装包并解压到应用插件目录，为入口和清单声明的附加文件设置执行权限。
     *
     * @param pluginUrl 市场归档下载地址。
     * @param pluginManifest 市场提供的插件清单。
     * @return 市场文件安装结果或下载、安装错误。
     * @lastModified 2026-12-25
     */
    internal suspend fun installFromMarket(
        pluginUrl: String,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        // 操作 1：下载归档并检查 HTTP 状态。
        val response = runCatching {
            val packageResponse = marketPackageRemoteDataSource.fetchPackage(
                packageUrl = pluginUrl
            )
            check(
                value = packageResponse.status.isSuccess()
            ) { "Plugin download failed with HTTP ${packageResponse.status.value}" }
            packageResponse
        }.getOrElse { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't download plugin",
                    errorCause = error.stackTraceToString()
                )
            )
        }

        // 操作 2：校验并创建插件目录。
        val pluginDirectory = preparePluginDirectory(
            pluginPackageName = pluginManifest.pluginPackageName
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 3：从下载响应流直接解包到插件目录。
        runCatching {
            fileSystemUnzipOperator.unzipFromByteChannelToDirectory(
                originFileByteChannel = response.bodyAsChannel(),
                targetDirectory = pluginDirectory
            )
        }.onErr { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't Un-Zip / install Plugin",
                    errorCause = error.stackTraceToString(),
                    errorCompanion = "Rootless Store could not extract the plugin into app storage."
                )
            )
        }

        // 操作 4：设置入口及清单指定文件的执行权限，返回赋权结果。
        return configurePluginPermissions(
            pluginDirectory = pluginDirectory,
            pluginManifest = pluginManifest
        )

    }

    /**
     * 删除应用私有插件目录下的指定插件。
     *
     * @param pluginPackageName 插件目录使用的包名。
     * @return 删除结果或文件系统异常。
     * @lastModified 2026-12-25
     */
    internal fun uninstall(
        pluginPackageName: String
    ): kotlin.Result<Unit> {

        return kotlin.runCatching {
            check(
                value = fileSystemDeleteOperator.deleteDirectoryByPackageName(
                    pluginPackageName = pluginPackageName
                )
            ) { "Could not delete plugin directory" }
        }

    }

    /**
     * 校验插件目录位于应用插件根目录下，并在需要时创建它。
     *
     * @param pluginPackageName 插件清单声明的包名。
     * @return 插件目录或目录准备错误。
     * @lastModified 2026-12-25
     */
    private fun preparePluginDirectory(
        pluginPackageName: String
    ): Result<File, PluginError> {

        val pluginDirectory = runCatching {

            // 操作 1：拼接应用内部文件目录、插件储存入口和清单包名。
            val pluginRootDirectory = androidDirectoryProvider.internalFilesDirectory.addChild(
                relative = pluginDirectories.rootDirectoryName
            ).canonicalFile
            val targetDirectory = pluginRootDirectory.addChild(
                relative = pluginPackageName
            )

            // 操作 2：校验包名和目标路径，确保目标是插件根目录的直接子目录。
            require(
                value = pluginPackageName.isNotBlank() &&
                        pluginPackageName != "." &&
                        pluginPackageName != ".." &&
                        targetDirectory.name == pluginPackageName &&   /* 对齐文件名 */
                        targetDirectory.canonicalFile == targetDirectory &&  /* 对齐../之类的相对路径 */
                        targetDirectory.parentFile == pluginRootDirectory  /* 对齐父文件路径 */
            ) { "Invalid plugin package name: $pluginPackageName" }

            // 操作 3：创建插件目录，已存在的目录可直接使用。
            check(
                value = targetDirectory.isDirectory || targetDirectory.mkdirs()
            ) { "Could not create the plugin directory: $pluginPackageName" }
            targetDirectory

        }.getOrElse { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't prepare plugin directory",
                    errorCause = error.stackTraceToString()
                )
            )
        }
        return Ok(
            value = pluginDirectory
        )

    }

    /**
     * 为入口和清单中 `executableFiles` 声明的每个附加文件设置执行权限。
     *
     * @param pluginDirectory 当前插件的安装目录。
     * @param pluginManifest 声明入口与附加可执行文件的清单。
     * @return 权限设置结果或对应错误。
     * @lastModified 2026-12-25
     */
    private fun configurePluginPermissions(
        pluginDirectory: File,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        // 操作 1：为入口设置执行权限。
        setPluginExecutable(
            pluginDirectory = pluginDirectory,
            executableFilePath = pluginManifest.entryPoint
        ).onErr { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Could not prepare the plugin entry point",
                    errorCause = error.errorCause,
                    errorCompanion = error.errorCompanion.orEmpty()
                )
            )
        }

        // 操作 2：为清单声明的附加文件设置执行权限。未声明时列表为空。
        pluginManifest
            .executableFiles
            .orEmpty()
            .forEach { executableFilePath ->
                setPluginExecutable(
                    pluginDirectory = pluginDirectory,
                    executableFilePath = executableFilePath
                ).onErr { error ->
                    return Err(
                        error = PluginError(
                            errorMessage = "Could not prepare an additional plugin executable",
                            errorCause = error.errorCause,
                            errorCompanion = error.errorCompanion.orEmpty()
                        )
                    )
                }
            }
        return Ok(
            value = Unit
        )

    }

    /**
     * 将清单中的相对路径拼到插件安装目录，校验实际路径后交给文件权限操作器。
     *
     * @param pluginDirectory 已校验的插件安装目录。
     * @param executableFilePath 清单声明的相对文件路径。
     * @return 赋权结果或包含目标路径和原因的 [FileSystemOperationError]。
     * @lastModified 2026-12-25
     */
    private fun setPluginExecutable(
        pluginDirectory: File,
        executableFilePath: String
    ): Result<Unit, FileSystemOperationError> {

        // 操作 1：解析清单路径，校验解析符号链接后的文件仍在当前插件目录内。
        val declaredFile = pluginDirectory.addChild(
            relative = executableFilePath
        )
        val executableFile = runCatching {
            val canonicalFile = declaredFile.canonicalFile
            check(
                value = canonicalFile.toPath().startsWith(pluginDirectory.toPath())
            ) {
                "The resolved path \"${canonicalFile.path}\" is outside the plugin directory \"${pluginDirectory.path}\"."
            }
            canonicalFile
        }.getOrElse { cause ->
            return Err(
                error = FileSystemOperationError(
                    errorMessage = "Could not resolve the plugin executable path",
                    errorCause = cause.stackTraceToString(),
                    errorCompanion = "Could not use \"${declaredFile.path}\" as a plugin executable. " +
                        (cause.message ?: "The file system did not provide further details.")
                )
            )
        }

        // 操作 2：把已校验的文件交给 Core 设置执行权限。
        return filePermissionOperator.setExecutable(
            file = executableFile
        )

    }

}
