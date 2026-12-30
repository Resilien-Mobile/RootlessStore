package com.baidaidai.rootless_store.domain.install.model

import java.io.File

/**
 * 文件选择和签名检查完成后，供安装流程使用的本地归档。
 *
 * @property packageFile 准备完成、可直接交给安装流程的 ZIP 文件。
 * @property signatureInfo 需要用户确认的签名信息，无需确认时为空。
 * @lastModified 2026-12-24
 */
data class PreparedLocalPackage(
    val packageFile: File,
    val signatureInfo: PackageSignatureInfo?
)
