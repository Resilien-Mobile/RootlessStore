package com.baidaidai.rootless_store.data.plugin.installer

import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemCreateOperatorGatewayImpl
import com.baidaidai.rootless_store.data.plugin.archive.LocalPluginArchiveReader
import com.baidaidai.rootless_store.data.shizuku.gateway.ShizukuUserServiceGatewayImpl
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import java.io.Closeable
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import javax.inject.Inject

/**
 * 安装 Shell 插件，带 WebUI 的插件同时安装应用内副本。
 *
 * @lastModified 2026-12-25
 */
class ShellPluginInstaller @Inject constructor(
    private val androidFileSystemDefaultOperatorGateway: AndroidFileSystemDefaultOperatorGateway,
    private val androidFileSystemCreateOperatorGatewayImpl: AndroidFileSystemCreateOperatorGatewayImpl,
    private val shizukuUserServiceGatewayImpl: ShizukuUserServiceGatewayImpl,
    private val localPluginArchiveReader: LocalPluginArchiveReader,
    private val internalPluginInstaller: InternalPluginInstaller
) {

    /**
     * 读取原生 Shell 插件的清单，按需安装 WebUI 所需的应用内副本，再安装 Shell 插件。
     * 调用方负责在文件操作调度器中执行。
     *
     * @param packageFile 已识别为原生 Shell 插件的本地 ZIP 归档。
     * @return 文件安装结果，或清单读取与安装时发生的错误。
     * @lastModified 2026-12-25
     */
    internal suspend fun install(
        packageFile: File
    ): Result<Unit, PluginError> {

        // 操作 1：读取原生清单，确认 WebUI 入口与 Shell 插件入口。
        val pluginManifest = localPluginArchiveReader.readNativePluginManifest(
            packageFile = packageFile
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：带 WebUI 的 Shell 插件先安装应用内副本。
        if (pluginManifest.webUiEntryPoint != null) {
            internalPluginInstaller.install(
                packageFile = packageFile,
                pluginManifest = pluginManifest
            ).onErr { error ->
                return Err(
                    error = error
                )
            }
        }

        // 操作 3：使用同一份归档和清单完成 Shell 安装。
        return install(
            packageFile = packageFile,
            pluginManifest = pluginManifest
        )

    }

    /**
     * 使用调用方已取得的清单，通过 Shizuku 解包并设置 Shell 入口脚本权限。
     * 调用方负责在文件操作调度器中执行。
     *
     * @param packageFile 已准备好的插件 ZIP 归档。
     * @param pluginManifest 归档对应的插件清单，包含 Shell 插件目录名和入口路径。
     * @return Shell 文件安装结果或文件、服务调用错误。
     * @lastModified 2026-12-25
     */
    internal fun install(
        packageFile: File,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        // 操作 1：创建本次安装专用的暂存目录。
        runCatching {
            val externalFilesDirectory = androidFileSystemDefaultOperatorGateway
                .getExternalAppFilesDirectoryFile()
            val stagingDirectory = Files.createTempDirectory(
                externalFilesDirectory.toPath(),
                "plugin-"
            ).toFile()
            val stagingCleanup = Closeable {
                cleanupStagingDirectory(
                    directory = stagingDirectory
                )
            }
            stagingCleanup.use {
                // 操作 2：按 Shizuku 约定的文件名复制归档并发起安装。
                val stagingArchive = stagingDirectory.resolve(
                    relative = "_template_.zip"
                )
                androidFileSystemCreateOperatorGatewayImpl.copyFileToFile(
                    originFile = packageFile,
                    targetFile = stagingArchive
                )
                val shellService = requireNotNull(
                    value = shizukuUserServiceGatewayImpl.findShizukuUserService()
                )
                check(
                    value = shellService.installShellPlugin(
                        stagingArchive.path,
                        pluginManifest.pluginPackageName,
                        pluginManifest.entryPoint
                    )
                ) { "Shizuku could not extract the plugin or set its entry point executable" }
            }
        }.onErr { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Install shell plugin failed",
                    errorCause = error.stackTraceToString(),
                    errorCompanion = "Shizuku could not install the archive into the com.android.shell private plugin directory."
                )
            )
        }
        return Ok(
            value = Unit
        )

    }

    /** 清理本次安装专用的暂存目录，符号链接按链接本身删除。 */
    private fun cleanupStagingDirectory(
        directory: File
    ){

        kotlin.runCatching {
            val directoryPath = directory.toPath()
            if (Files.exists(
                    directoryPath,
                    NOFOLLOW_LINKS
                )
            ) {
                Files.walk(
                    directoryPath
                ).use { stagingPaths ->
                    stagingPaths.sorted(
                        Comparator.reverseOrder()
                    ).forEach { stagingPath ->
                        Files.deleteIfExists(
                            stagingPath
                        )
                    }
                }
            }
        }

    }

}
