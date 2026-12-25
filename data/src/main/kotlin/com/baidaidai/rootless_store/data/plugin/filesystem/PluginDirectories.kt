package com.baidaidai.rootless_store.data.plugin.filesystem

import javax.inject.Inject

/**
 * 定义插件储存入口的相对目录名，由安装器选择应用目录并拼接路径。
 *
 * @since 2026-12-25
 * @lastModified 2026-12-25
 */
class PluginDirectories @Inject constructor(
) {

    /** 插件储存入口的目录名 `Plugin`。 */
    val rootDirectoryName: String = "Plugin"

}
