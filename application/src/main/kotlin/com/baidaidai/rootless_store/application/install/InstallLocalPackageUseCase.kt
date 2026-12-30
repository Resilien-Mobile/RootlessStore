package com.baidaidai.rootless_store.application.install

import com.baidaidai.rootless_store.application.environment.InstallEnvironmentUseCase
import com.baidaidai.rootless_store.application.plugin.InstallPluginUseCase
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemReadOperatorGatewayImpl
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.install.model.LocalPackageType
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Result
import java.io.File
import javax.inject.Inject

/**
 * 根据已准备安装包的类型编排安装，并返回所选安装入口的结果。
 * 供无签名本地包使用，安装文件来自准备阶段写入缓存的 `package.zip`。
 *
 * @lastModified 2026-12-25
 */
class InstallLocalPackageUseCase @Inject constructor(
    private val androidFileSystemDefaultOperatorGateway: AndroidFileSystemDefaultOperatorGateway,
    private val androidFileSystemReadOperatorGatewayImpl: AndroidFileSystemReadOperatorGatewayImpl,
    private val installPluginUseCase: InstallPluginUseCase,
    private val installEnvironmentUseCase: InstallEnvironmentUseCase
) {

    /**
     * 识别本地包类型，再转交相应的安装入口。
     *
     * 在无签名包完成准备后调用，从缓存取得已准备好的本地 ZIP 归档。
     *
     * @return 安装结果或本地包识别错误。
     * @lastModified 2026-12-25
     */
    suspend operator fun invoke(
    ): Result<Unit, PluginError> {

        // 从缓存取得无签名包准备阶段生成的归档。
        val packageDirectory = androidFileSystemDefaultOperatorGateway
            .getExternalAppPackageCacheDirectoryFile()
        val packageFile = File(packageDirectory, "package.zip")

        /**
         * 关于为什么这里反而需要文件指针，对于此我是这样想的
         *
         * 虽然，不使用文件指针，可以让结构更清晰，但是相对的，重复样板代码会散落到
         * 各个use case中，导致代码冗长；而直接提供指针，则恢复逻辑不会散落到use case中
         * 虽然多些耦合，但是代码看着不烧心
         */
        return when (resolveLocalPackageType(packageFile)) {
            LocalPackageType.MagiskModule,
            LocalPackageType.Plugin -> installPluginUseCase(packageFile)
            LocalPackageType.Environment -> installEnvironmentUseCase(packageFile)

            null -> {
                Err(
                    PluginError(
                        errorMessage = "Neither PluginManifest.json nor EnvironmentManifest.json was found.",
                        errorCause = "Unsupported local package: ${packageFile.path}"
                    )
                )
            }
        }
    }

    /**
     * 按原有顺序识别无签名归档的插件清单、环境清单或 Magisk 属性。
     *
     * @param packageFile 缓存中的本地 ZIP 归档。
     * @return 识别出的本地包类型。归档没有对应内容时返回空值。
     * @lastModified 2026-12-25
     */
    private fun resolveLocalPackageType(
        packageFile: File
    ): LocalPackageType? {

        val pluginManifestJson = androidFileSystemReadOperatorGatewayImpl.loadRawPluginManifest(packageFile)
        if (pluginManifestJson.isNotBlank()) {
            return LocalPackageType.Plugin
        }

        val environmentManifestJson = androidFileSystemReadOperatorGatewayImpl.loadRawEnvironmentManifest(packageFile)
        if (environmentManifestJson.isNotBlank()) {
            return LocalPackageType.Environment
        }

        val magiskModuleProp = androidFileSystemReadOperatorGatewayImpl.loadRawMagiskModuleProp(packageFile)
        if (magiskModuleProp.isNotBlank()) {
            return LocalPackageType.MagiskModule
        }

        return null
    }
}
