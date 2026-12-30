package com.baidaidai.rootless_store.data.plugin.converter

import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import java.io.Closeable
import java.io.File

/**
 * 转换器交给调用方的临时归档。调用方通过 `use` 在安装结束后释放临时文件。
 *
 * @property archive 已转换完成的插件 ZIP 文件。
 * @property pluginManifest 与该归档对应的插件清单。
 * @property cleanup 释放本次转换拥有的临时文件或工作目录。
 * @lastModified 2026-12-25
 */
internal class ConvertedPluginPackage(
    val archive: File,
    val pluginManifest: PluginManifest,
    private val cleanup: () -> Unit
) : Closeable {

    override fun close(
    ){

        cleanup()

    }

}
