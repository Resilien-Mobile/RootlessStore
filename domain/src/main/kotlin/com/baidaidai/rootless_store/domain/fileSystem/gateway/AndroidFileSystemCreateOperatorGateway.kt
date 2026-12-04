package com.baidaidai.rootless_store.domain.fileSystem.gateway

import java.io.File

interface AndroidFileSystemCreateOperatorGateway {

    fun resolveChildFile(
        parentDirectory: File,
        childName: String
    ): File

    fun ensureDirectory(
        directory: File
    ): File?

    /**
     * 在指定目录中创建具有唯一名称的临时文件。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    fun createTemporaryFile(
        directory: File,
        prefix: String,
        suffix: String
    ): File

}
