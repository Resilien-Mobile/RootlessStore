package com.baidaidai.rootless_store.data.plugin.gateway

import com.baidaidai.rootless_store.data.plugin.archive.LocalPluginArchiveReader
import com.baidaidai.rootless_store.data.plugin.converter.CodeBrickPackageConverter
import com.baidaidai.rootless_store.data.plugin.installer.InternalPluginInstaller
import com.baidaidai.rootless_store.data.plugin.installer.MagiskPluginInstaller
import com.baidaidai.rootless_store.data.plugin.installer.ShellPluginInstaller
import com.baidaidai.rootless_store.domain.codebrick.model.CodeBrickConfig
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.gateway.PluginGateway
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.plugin.model.PluginRunModel
import com.baidaidai.rootless_store.domain.status.model.ExecutionContext
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 根据插件来源和运行环境选择安装器，并在需要时转换插件归档。
 *
 * @lastModified 2026-12-25
 */
@Singleton
class PluginGatewayImpl @Inject constructor(
    private val localPluginArchiveReader: LocalPluginArchiveReader,
    private val codeBrickPackageConverter: CodeBrickPackageConverter,
    private val internalPluginInstaller: InternalPluginInstaller,
    private val magiskPluginInstaller: MagiskPluginInstaller,
    private val shellPluginInstaller: ShellPluginInstaller
) : PluginGateway {

    /**
     * 本地文件重载。识别归档后，依次按 Magisk 模块、Shell 插件和普通插件分流。
     * 每个分支在自身的安装流程中读取或生成插件清单。
     *
     * @param packageFile 准备好的本地 ZIP 归档。
     * @return 本地插件的安装结果。
     * @lastModified 2026-12-25
     */
    override suspend fun installPlugin(
        packageFile: File
    ): Result<Unit, PluginError> {

        return runCatching {
            withContext(
                context = Dispatchers.IO
            ) {

                // 操作 1，识别归档的 Magisk 和 Shell 标记。
                val pluginType = localPluginArchiveReader.detectPluginArchiveType(
                    packageFile = packageFile
                ).getOrElse { error ->
                    return@withContext Err(
                        error = error
                    )
                }

                // 操作 2，根据识别结果在本重载中直接选择安装器。
                when {

                    // Magisk 分支，由专用安装器完成转换和 Shell 安装。
                    pluginType.isMagiskPlugin -> magiskPluginInstaller.install(
                        packageFile = packageFile
                    )

                    pluginType.isShellPlugin -> shellPluginInstaller.install(
                        packageFile = packageFile
                    )

                    // 普通插件分支，读取清单并交给应用内部安装器。
                    else -> internalPluginInstaller.install(
                        packageFile = packageFile
                    )

                }

            }
        }.getOrElse { error ->

            // 操作 3，将安装过程的异常转换为安装错误。
            Err(
                error = PluginError(
                    errorMessage = "Can't install plugin",
                    errorCause = error.stackTraceToString()
                )
            )

        }

    }

    override suspend fun readLocalPluginManifest(
        packageFile: File
    ): Result<PluginManifest, PluginError> {

        return withContext(
            context = Dispatchers.IO
        ) {
            localPluginArchiveReader.readPluginManifest(
                packageFile = packageFile
            )
        }

    }

    /**
     * 代码砖重载。使用代码砖转换器生成归档，再按生成的清单安装。
     *
     * @param codeBrickConfig 代码砖配置。
     * @param runModel 用户选择的单次运行或常驻模式。
     * @return 归档转换或插件安装的结果。
     * @lastModified 2026-12-25
     */
    override suspend fun installPlugin(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): Result<Unit, PluginError> {

        return runCatching {
            withContext(
                context = Dispatchers.IO
            ) {
                // 操作 1，生成临时归档和对应的插件清单。
                val convertedPackage = codeBrickPackageConverter.convert(
                    codeBrickConfig = codeBrickConfig,
                    runModel = runModel
                ).getOrElse { error ->
                    return@withContext Err(
                        error = error
                    )
                }

                // 操作 2，将转换结果交给对应的安装器。使用结束后关闭归档。
                runCatching {
                    convertedPackage.use { converted ->
                        installCodeBrickPluginFiles(
                            packageFile = converted.archive,
                            pluginManifest = converted.pluginManifest
                        )
                    }
                }.getOrElse { error ->
                    Err(
                        error = PluginError(
                            errorMessage = "Could not install the CodeBrick plugin",
                            errorCause = error.stackTraceToString(),
                            errorCompanion = "Rootless Store could not prepare or install the plugin package generated from the CodeBrick."
                        )
                    )
                }
            }
        }.getOrElse { error ->
            // 操作 3，将安装过程的异常转换为安装错误。
            Err(
                error = PluginError(
                    errorMessage = "Can't install plugin",
                    errorCause = error.stackTraceToString()
                )
            )
        }

    }

    override fun createCodeBrickPluginManifest(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): PluginManifest {

        return codeBrickPackageConverter.createPluginManifest(
            codeBrickConfig = codeBrickConfig,
            runModel = runModel
        )

    }

    /**
     * 按代码砖生成的清单选择应用内部安装器或 Shell 安装器。
     *
     * @param packageFile 代码砖转换器生成的 ZIP 归档。
     * @param pluginManifest 与归档对应的代码砖插件清单。
     * @return 所需安装步骤的结果。
     * @lastModified 2026-12-25
     */
    private suspend fun installCodeBrickPluginFiles(
        packageFile: File,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        val requiresShell = pluginManifest.requiredEnvironment == ExecutionContext.ADB

        // 操作 1，普通代码砖插件安装到应用内部。需要 WebUI 时一并发布应用内部副本。
        if (!requiresShell || pluginManifest.webUiEntryPoint != null) {
            internalPluginInstaller.install(
                packageFile = packageFile,
                pluginManifest = pluginManifest
            ).onErr { error ->
                return Err(
                    error = error
                )
            }
        }

        // 操作 2，ADB 代码砖使用 Shell 安装器。
        return if (requiresShell) {
            shellPluginInstaller.install(
                packageFile = packageFile,
                pluginManifest = pluginManifest
            )
        } else {
            Ok(
                value = Unit
            )
        }

    }

    /**
     * 市场重载。将下载地址和市场清单交给应用内部安装器。
     *
     * @param pluginUrl 市场归档下载地址。
     * @param pluginManifest 市场提供的插件清单。
     * @return 市场插件的安装结果。
     * @lastModified 2026-12-25
     */
    override suspend fun installPlugin(
        pluginUrl: String,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        return runCatching {
            withContext(
                context = Dispatchers.IO
            ) {
                // 操作 1，交由应用内部安装器下载、解压和发布。
                internalPluginInstaller.installFromMarket(
                    pluginUrl = pluginUrl,
                    pluginManifest = pluginManifest
                )
            }
        }.getOrElse { error ->
            // 操作 2，将安装过程的异常转换为安装错误。
            Err(
                error = PluginError(
                    errorMessage = "Can't install plugin",
                    errorCause = error.stackTraceToString()
                )
            )
        }

    }

    override fun uninstallPlugin(
        pluginPackageName: String
    ): kotlin.Result<Unit> {

        return internalPluginInstaller.uninstall(
            pluginPackageName = pluginPackageName
        )

    }

}
