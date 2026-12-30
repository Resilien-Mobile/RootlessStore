package com.baidaidai.rootless_store.data.plugin.installer

import com.baidaidai.rootless_store.data.plugin.converter.MagiskPackageConverter
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import java.io.File
import javax.inject.Inject

/**
 * 将 Magisk 模块转换为插件归档，并交给 Shell 安装器安装。
 *
 * @lastModified 2026-12-25
 */
class MagiskPluginInstaller @Inject constructor(
    private val magiskPackageConverter: MagiskPackageConverter,
    private val shellPluginInstaller: ShellPluginInstaller
) {

    /**
     * 在调用方提供的文件操作调度器上转换并安装 Magisk 模块。
     * 转换后的归档会在 Shell 安装结束后关闭并清理。
     *
     * @param packageFile 已准备好的 Magisk 压缩包。
     * @return 文件安装成功，或转换、安装过程返回的错误。
     * @lastModified 2026-12-25
     */
    internal fun install(
        packageFile: File
    ): Result<Unit, PluginError> {

        // 操作 1：转换 Magisk 模块。转换失败时直接返回原始错误。
        val convertedPackage = magiskPackageConverter.convert(
            packageFile = packageFile
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：使用同一份归档及清单安装 Shell 插件，退出时清理转换工作区。
        return convertedPackage.use { converted ->
            shellPluginInstaller.install(
                packageFile = converted.archive,
                pluginManifest = converted.pluginManifest
            )
        }

    }

}
