package com.baidaidai.rootless_store.core.filesystem

import java.io.File

/**
 * 按 [File.resolve] 的规则解析路径。相对路径以当前文件为基准，绝对路径直接作为结果。
 *
 * @param relative 要解析的路径。
 * @return 解析后的文件路径。
 * @since 2026-12-25
 * @lastModified 2026-12-25
 */
fun File.addChild(
    relative: String
): File = resolve(relative = relative)