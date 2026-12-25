package com.baidaidai.rootless_store.application.plugin

import com.baidaidai.rootless_store.domain.codebrick.model.CodeBrickConfig
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.gateway.PluginGateway
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.plugin.model.PluginOrigin
import com.baidaidai.rootless_store.domain.plugin.model.PluginRunModel
import com.baidaidai.rootless_store.domain.plugin.repository.PluginRepository
import com.baidaidai.rootless_store.domain.plugin.repository.PluginStatusRepository
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.runCatching
import java.io.File
import javax.inject.Inject

/**
 * 编排本地包、代码砖和市场插件的安装及入库。
 *
 * @lastModified 2026-12-25
 */
class InstallPluginUseCase @Inject constructor(
    private val androidFileSystemDefaultOperatorGateway: AndroidFileSystemDefaultOperatorGateway,
    private val pluginGateway: PluginGateway,
    private val pluginRepository: PluginRepository,
    private val pluginStatusRepository: PluginStatusRepository
) {

    /**
     * 从准备目录取得 `package.zip`，安装用户已确认的本地插件或 Magisk 模块。
     *
     * @return 安装和入库的结果。
     * @lastModified 2026-12-25
     */
    suspend operator fun invoke(
    ): Result<Unit, PluginError> {

        // 操作 1：定位准备阶段写入缓存的本地归档。
        val packageDirectory = androidFileSystemDefaultOperatorGateway
            .getExternalAppPackageCacheDirectoryFile()
        val localPackageFile = File(packageDirectory, "package.zip")

        // 操作 2：交给文件重载完成安装和登记。
        return invoke(
            packageFile = localPackageFile
        )

    }

    /**
     * 安装本地插件包，在资源安装和插件入库均成功后返回成功。
     *
     * @param packageFile 要交给 Gateway 安装的本地插件包。
     * @return 安装和入库的结果。
     */
    suspend operator fun invoke(
        packageFile: File
    ): Result<Unit, PluginError> {

        // 操作 1，将本地包交给 Gateway 安装文件。
        pluginGateway.installPlugin(
            packageFile = packageFile
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2，安装完成后读取这个归档的清单并登记。
        return registerPluginInstallation(
            packageFile = packageFile
        )

    }

    /**
     * 将代码砖安装为所选运行模式的插件。
     *
     * @param codeBrickConfig 用户选中的代码砖配置。
     * @param runModel 插件的运行模式，默认单次运行。
     * @return 安装和入库的结果。
     */
    suspend operator fun invoke(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel = PluginRunModel.OneTime
    ): Result<Unit, PluginError> {

        // 操作 1，按用户选中的模式安装代码砖。
        pluginGateway.installPlugin(
            codeBrickConfig = codeBrickConfig,
            runModel = runModel
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2，安装完成后按相同配置与模式登记。
        return registerPluginInstallation(
            codeBrickConfig = codeBrickConfig,
            runModel = runModel
        )

    }

    /**
     * 安装插件市场中的插件。
     *
     * @param pluginUrl 市场插件归档的下载地址。
     * @param pluginManifest 用户选中的市场插件清单。
     * @return 安装和入库的结果。
     */
    suspend operator fun invoke(
        pluginUrl: String,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError> {

        // 操作 1，将市场归档地址和已有清单交给 Gateway 安装。
        pluginGateway.installPlugin(
            pluginUrl = pluginUrl,
            pluginManifest = pluginManifest
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2，安装完成后直接登记已有清单和市场来源。
        return registerPluginInstallation(
            pluginManifest = pluginManifest,
            origin = PluginOrigin.Official
        )

    }

    /**
     * 从已安装的本地包获取清单，按本地来源登记。
     *
     * @param packageFile 本次安装使用的本地 ZIP 归档。
     * @return 清单读取或登记的结果。
     */
    internal suspend fun registerPluginInstallation(
        packageFile: File
    ): Result<Unit, PluginError> {

        return registerPluginInstallation(
            pluginManifest = pluginGateway.readLocalPluginManifest(
                packageFile = packageFile
            ).getOrElse { error ->
                return Err(
                    error = error
                )
            },
            origin = PluginOrigin.Local
        )

    }

    /**
     * 用已安装代码砖的配置和运行模式生成清单，按本地来源登记。
     *
     * @param codeBrickConfig 本次安装使用的代码砖配置。
     * @param runModel 本次安装选中的运行模式。
     * @return 插件登记的结果。
     */
    internal suspend fun registerPluginInstallation(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): Result<Unit, PluginError> {

        return registerPluginInstallation(
            pluginManifest = pluginGateway.createCodeBrickPluginManifest(
                codeBrickConfig = codeBrickConfig,
                runModel = runModel
            ),
            origin = PluginOrigin.Local
        )

    }

    /**
     * 先保存插件清单，再登记带有安装来源的初始状态。
     *
     * @param pluginManifest 实际安装的插件清单。
     * @param origin 本次安装的来源。
     * @return 插件入库的结果。
     * @lastModified 2026-12-25
     */
    internal suspend fun registerPluginInstallation(
        pluginManifest: PluginManifest,
        origin: PluginOrigin
    ): Result<Unit, PluginError> {

        runCatching {
            // 操作 1，将插件清单写入插件 Repository。
            pluginRepository.addPlugin(
                pluginManifest = pluginManifest
            )

            // 操作 2，按插件 ID 和安装来源登记初始状态。
            pluginStatusRepository.registerPluginStatus(
                pluginId = pluginManifest.pluginId,
                origin = origin
            )
        }.onErr { failure ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't register plugin",
                    errorCause = failure.stackTraceToString(),
                    errorCompanion = failure.message.orEmpty()
                )
            )
        }

        return Ok(Unit)

    }

}
