package com.baidaidai.rootless_store.data.plugin.converter

import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemCreateOperatorGatewayImpl
import com.baidaidai.rootless_store.domain.codebrick.model.CodeBrickConfig
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.plugin.model.PluginRunModel
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.runCatching
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject

/**
 * 将代码砖的脚本和插件清单写入临时归档，并将归档的清理责任交给调用方。
 *
 * @lastModified 2026-12-25
 */
class CodeBrickPackageConverter @Inject constructor(
    private val defaultFileSystemGateway: AndroidFileSystemDefaultOperatorGateway,
    private val createFileSystemGateway: AndroidFileSystemCreateOperatorGatewayImpl
) {

    /**
     * 根据代码砖的现有标识、标题和执行环境构造插件清单。
     * 同一份规则用于生成插件归档和读取登记所需的清单。
     *
     * @param codeBrickConfig 要转换为插件的代码砖配置。
     * @param runModel 用户选择的单次运行或常驻模式。
     * @return 使用代码砖脚本作为入口的插件清单。
     * @lastModified 2026-12-24
     */
    internal fun createPluginManifest(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): PluginManifest {

        return PluginManifest(
            installedVersion = "1.0.0",
            pluginRenderingName = codeBrickConfig.codeBrickTitle,
            pluginPackageName = codeBrickConfig.codeBrickTitle,
            pluginId = codeBrickConfig.unixTimestamp.toString(),
            iconUri = null,
            author = "CodeBrick",
            pluginDescription = "Generated from CodeBrick",
            requiredEnvironment = codeBrickConfig.codeBrickEnvironment,
            entryPoint = "index.sh",
            pluginRunModel = runModel
        )

    }

    /**
     * 生成包含代码砖脚本和插件清单的临时归档，由调用方使用并关闭。
     * 调用方在文件操作调度器中调用本方法，并通过 [ConvertedPluginPackage.close] 清理归档。
     *
     * @param codeBrickConfig 脚本内容、标题及执行环境。
     * @param runModel 用户选择的单次运行或常驻模式。
     * @return 临时归档及其插件清单，或创建归档时发生的错误。
     * @lastModified 2026-12-25
     */
    internal fun convert(
        codeBrickConfig: CodeBrickConfig,
        runModel: PluginRunModel
    ): Result<ConvertedPluginPackage, PluginError> {

        // 操作 1：使用代码砖的现有标识和执行环境构造插件清单。
        val pluginManifest = createPluginManifest(
            codeBrickConfig = codeBrickConfig,
            runModel = runModel
        )

        var pendingArchive: File? = null
        val convertedPackage = runCatching {
            // 操作 2：在插件缓存目录创建本次转换独享的临时归档。
            val cacheDirectory = checkNotNull(
                value = createFileSystemGateway.ensureDirectory(
                    directory = defaultFileSystemGateway.getInternalPluginCacheDirectoryFile()
                )
            ) { "Could not create the plugin cache directory" }
            val archive = createFileSystemGateway.createTemporaryFile(
                directory = cacheDirectory,
                prefix = "codebrick-plugin-",
                suffix = ".zip"
            )
            pendingArchive = archive

            // 操作 3：将执行脚本和序列化后的插件清单写到归档根目录。
            ZipOutputStream(
                archive.outputStream()
            ).use { archiveOutputStream ->
                archiveOutputStream.writeTextEntry(
                    entryPath = pluginManifest.entryPoint,
                    content = codeBrickConfig.codeBrickContent
                )
                archiveOutputStream.writeTextEntry(
                    entryPath = "PluginManifest.json",
                    content = Json.encodeToString(
                        value = pluginManifest
                    )
                )
            }

            // 操作 4：归档写入完成后，将文件和对应清单交给调用方。
            ConvertedPluginPackage(
                archive = archive,
                pluginManifest = pluginManifest,
                cleanup = { runCatching { archive.delete() } }
            )
        }.getOrElse { installationException ->
            // 创建归档后若写入失败，清理本次生成的文件并保留原始异常。
            runCatching { pendingArchive?.delete() }
            return Err(
                error = PluginError(
                    errorMessage = "Could not install the CodeBrick plugin",
                    errorCause = installationException.stackTraceToString(),
                    errorCompanion = "Rootless Store could not prepare or install the plugin package generated from the CodeBrick."
                )
            )
        }
        return Ok(
            value = convertedPackage
        )

    }

    /**
     * 将文本以 UTF-8 编码写入一个归档条目，并关闭该条目。
     *
     * @param entryPath 归档内保存文本的相对路径。
     * @param content 要写入的文本内容。
     */
    private fun ZipOutputStream.writeTextEntry(
        entryPath: String,
        content: String
    ){

        putNextEntry(
            ZipEntry(
                entryPath
            )
        )
        write(
            content.encodeToByteArray()
        )
        closeEntry()

    }

}
