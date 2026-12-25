package com.baidaidai.rootless_store.domain.plugin.gateway

import com.baidaidai.rootless_store.domain.codebrick.model.CodeBrickConfig
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.plugin.model.PluginRunModel
import com.github.michaelbull.result.Result
import java.io.File

/**
 * 提供插件文件安装、卸载及插件清单读取操作。
 *
 * @lastModified 2026-12-25
 */
interface PluginGateway {

    /**
     * 读取原生安装包的清单，或从 Magisk 模块生成对应的插件清单。
     *
     * @param packageFile 准备好的本地 ZIP 归档。
     * @return 插件清单或读取错误。
     */
    suspend fun readLocalPluginManifest(
        packageFile: File
    ): Result<PluginManifest, PluginError>

    /**
     * 按与代码砖安装相同的规则生成插件清单。
     *
     * @param codeBrickConfig 用户选中的代码砖配置。
     * @param runModel 插件的运行模式。
     * @return 代码砖对应的插件清单。
     */
    fun createCodeBrickPluginManifest(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): PluginManifest

    /**
     * 安装本地的原生插件或 Magisk 归档。
     *
     * @param packageFile 准备好的本地 ZIP 归档。
     * @return 文件安装的结果。
     */
    suspend fun installPlugin(
        packageFile: File
    ): Result<Unit, PluginError>

    /**
     * 将代码砖生成插件并安装文件。
     *
     * @param codeBrickConfig 代码砖配置。
     * @param runModel 用户选择的插件运行模式。
     * @return 文件安装的结果。
     */
    suspend fun installPlugin(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): Result<Unit, PluginError>

    /**
     * 下载市场归档并安装文件。
     *
     * @param pluginUrl 市场归档地址。
     * @param pluginManifest 对应的市场清单。
     * @return 文件安装的结果。
     */
    suspend fun installPlugin(
        pluginUrl: String,
        pluginManifest: PluginManifest
    ): Result<Unit, PluginError>

    /** 删除应用内部的插件目录。 */
    fun uninstallPlugin(
        pluginPackageName: String
    ): kotlin.Result<Unit>

}
