package com.baidaidai.rootless_store.data.plugin.preparation

import androidx.core.net.toUri
import com.baidaidai.rootless_store.core.util.formatAsMultilineString
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemCreateOperatorGatewayImpl
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemReadOperatorGatewayImpl
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDeleteOperatorGateway
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemUnzipOperatorGateway
import com.baidaidai.rootless_store.domain.install.model.PackageSignatureInfo
import com.baidaidai.rootless_store.domain.install.model.PackageSignatureStatus
import com.baidaidai.rootless_store.domain.install.model.PreparedLocalPackage
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.signature.gateway.PackageSignatureGateway
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import com.github.michaelbull.result.runCatching
import java.io.Closeable
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 准备本地安装包并管理签名确认流程使用的工作区。
 *
 * @lastModified 2026-12-25
 */
class LocalPackagePreparation @Inject constructor(
    private val androidFileSystemCreateOperatorGatewayImpl: AndroidFileSystemCreateOperatorGatewayImpl,
    private val androidFileSystemDefaultOperatorGateway: AndroidFileSystemDefaultOperatorGateway,
    private val androidFileSystemDeleteOperatorGateway: AndroidFileSystemDeleteOperatorGateway,
    private val androidFileSystemReadOperatorGatewayImpl: AndroidFileSystemReadOperatorGatewayImpl,
    private val androidFileSystemUnzipOperatorGateway: AndroidFileSystemUnzipOperatorGateway,
    private val packageSignatureGateway: PackageSignatureGateway
) {

    /**
     * 在文件操作调度器中复制并归一化所选安装包，返回归档及签名确认信息。
     *
     * @param packageUri Android 文件选择器返回的 URI 字符串。
     * @return 准备完成的本地包或准备错误。无需确认时，签名信息为空。
     * @lastModified 2026-12-25
     */
    suspend fun prepare(
        packageUri: String
    ): Result<PreparedLocalPackage, PluginError> {

        return withContext(
            context = Dispatchers.IO
        ) {

            // 操作 1：管理准备工作区，准备成功后将归档留给安装流程。
            var preparedLocalPackage: PreparedLocalPackage? = null
            Closeable {
                if (preparedLocalPackage == null) {
                    runCatching {
                        deletePackageDirectory()
                    }
                }
            }.use {

                // 操作 2：复制归档，按签名状态归一化为 package.zip。
                runCatching {
                    val signatureInfo = preparePackage(
                        packageUri = packageUri
                    )
                    PreparedLocalPackage(
                        packageFile = preparedPackageFile(),
                        signatureInfo = signatureInfo
                    )
                }.onOk { preparedPackage ->
                    preparedLocalPackage = preparedPackage
                }.onErr { exception ->
                    return@withContext Err(
                        error = PluginError(
                            errorMessage = "Can't prepare local package",
                            errorCause = exception.stackTrace.formatAsMultilineString(),
                            errorCompanion = "Rootless Store could not copy or normalize the selected package for installation."
                        )
                    )
                }

                // 操作 3：将归档及签名确认信息交给调用方。
                Ok(
                    value = checkNotNull(
                        value = preparedLocalPackage
                    )
                )

            }

        }

    }

    /** 将所选归档准备为统一的安装包，供识别和签名确认使用。 */
    private suspend fun preparePackage(
        packageUri: String
    ): PackageSignatureInfo? {

        // 操作 1：准备稳定的 cache/Package 工作区，并先将 SAF 内容落到本地文件。
        val packageDirectory = androidFileSystemDefaultOperatorGateway
            .getExternalAppPackageCacheDirectoryFile()
        val previousPackageDirectoryDeleted = androidFileSystemDeleteOperatorGateway
            .deleteFileOrDirectory(
                filePath = packageDirectory.path
            )

        // 确认工作区已清空，并重新创建目录。
        check(
            value = previousPackageDirectoryDeleted || !packageDirectory.exists()
        ) {
            "Could not clear package preparation directory: ${packageDirectory.path}"
        }
        check(
            value = packageDirectory.mkdirs() || packageDirectory.isDirectory
        ) {
            "Could not create package preparation directory: ${packageDirectory.path}"
        }

        // 操作 2：在 data 层转换 URI，复制选中的归档到工作区。
        val sourcePackageFile = packageDirectory.resolve(
            relative = "source.zip"
        )
        val normalizedPackageFile = packageDirectory.resolve(
            relative = "package.zip"
        )
        androidFileSystemCreateOperatorGatewayImpl.copyUriToFile(
            originFileUri = packageUri.toUri(),
            targetFile = sourcePackageFile
        )

        // 操作 3：按现有规则保留 Magisk 模块，由统一安装入口识别和转换。
        val magiskModuleProp = androidFileSystemReadOperatorGatewayImpl
            .loadRawMagiskModuleProp(
                file = sourcePackageFile
            )
        if (magiskModuleProp.isNotBlank()) {
            copyFileToFile(
                sourcePackageFile = sourcePackageFile,
                normalizedPackageFile = normalizedPackageFile
            )
            return null
        }

        // 操作 4：根据外层签名状态选择解包或 2.x 无签名兼容路径。
        val packageSignatureStatus = packageSignatureGateway
            .resolvePackageSignature(
                packageContainerFile = sourcePackageFile
            )
        if (packageSignatureStatus == PackageSignatureStatus.Unsigned) {

            // 2.x 兼容：无签名包复制并统一命名
            copyFileToFile(
                sourcePackageFile = sourcePackageFile,
                normalizedPackageFile = normalizedPackageFile
            )
            return null

        }

        // 操作 5：签名包只解出约定的内层包和签名文件，安装流程后续只接收 package.zip。
        androidFileSystemUnzipOperatorGateway.extractFilesFromZip(
            originFile = sourcePackageFile,
            targetDirectory = packageDirectory,
            fileNames = setOf(
                "package.zip",
                "sign.p7s"
            )
        )
        check(
            value = normalizedPackageFile.isFile
        ) { "Signed package.zip was not found" }
        val signatureFile = packageDirectory.resolve(
            relative = "sign.p7s"
        )
        check(
            value = signatureFile.isFile
        ) { "Signed sign.p7s was not found" }
        check(
            value = sourcePackageFile.delete()
        ) { "Could not remove outer signed package" }

        // 操作 6：从已归一化的内层包构造签名确认信息。
        return packageSignatureGateway.resolveSignedPackageInfo(
            packageFile = normalizedPackageFile,
            signatureStatus = packageSignatureStatus
        )

    }

    /** 按稳定文件名保留兼容的原始包，并在复制成功后删除源副本。 */
    private fun copyFileToFile(
        sourcePackageFile: File,
        normalizedPackageFile: File
    ){

        androidFileSystemCreateOperatorGatewayImpl.copyFileToFile(
            originFile = sourcePackageFile,
            targetFile = normalizedPackageFile
        )
        check(
            value = sourcePackageFile.delete()
        ) { "Could not remove source package copy" }

    }

    /** 返回准备完成、供安装入口使用的归档。 */
    private fun preparedPackageFile(
    ): File {

        val packageDirectory = androidFileSystemDefaultOperatorGateway
            .getExternalAppPackageCacheDirectoryFile()
        return packageDirectory.resolve(
            relative = "package.zip"
        )

    }

    /**
     * 在文件操作调度器中清理本地安装工作区。
     *
     * @lastModified 2026-12-25
     */
    suspend fun cleanupPackageDirectory(
    ){

        withContext(
            context = Dispatchers.IO
        ) {
            deletePackageDirectory()
        }

    }

    /** 删除工作区的文件。调用方已切换到文件操作调度器。 */
    private fun deletePackageDirectory(
    ){

        val packageDirectory = androidFileSystemDefaultOperatorGateway
            .getExternalAppPackageCacheDirectoryFile()
        androidFileSystemDeleteOperatorGateway.deleteFileOrDirectory(
            filePath = packageDirectory.path
        )

    }

}
