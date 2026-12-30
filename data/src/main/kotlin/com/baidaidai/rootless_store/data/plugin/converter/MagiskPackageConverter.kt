package com.baidaidai.rootless_store.data.plugin.converter

import com.baidaidai.illusioncube.IllusionCube
import com.baidaidai.rootless_store.core.util.formatAsMultilineString
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemCreateOperatorGatewayImpl
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemReadOperatorGatewayImpl
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDeleteOperatorGateway
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemRezipOperatorGateway
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemUnzipOperatorGateway
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.manifest.MagiskProp
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.plugin.model.PluginRunModel
import com.baidaidai.rootless_store.domain.status.model.ExecutionContext
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import com.github.michaelbull.result.runCatching
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import javax.inject.Inject

/**
 * 将已识别的 Magisk 模块转换为普通插件归档，提供清单和工作区清理操作。
 *
 * @lastModified 2026-12-25
 */
class MagiskPackageConverter @Inject constructor(
    private val fileReader: AndroidFileSystemReadOperatorGatewayImpl,
    private val fileCreator: AndroidFileSystemCreateOperatorGatewayImpl,
    private val fileDeleter: AndroidFileSystemDeleteOperatorGateway,
    private val fileDirectories: AndroidFileSystemDefaultOperatorGateway,
    private val archiveExtractor: AndroidFileSystemUnzipOperatorGateway,
    private val archiveWriter: AndroidFileSystemRezipOperatorGateway,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * 读取 Magisk 模块的属性并生成插件清单，再将模块转换为普通插件归档。
     * 调用方负责切换到文件操作调度器，并通过 [ConvertedPluginPackage.close] 清理转换工作区。
     *
     * @param packageFile 已准备的 Magisk 压缩包。
     * @return 转换后的临时归档及其清单，或读取模块属性、创建归档时发生的错误。
     * @lastModified 2026-12-25
     */
    internal fun convert(
        packageFile: File
    ): Result<ConvertedPluginPackage, PluginError> {

        // 操作 1：读取模块属性并生成转换时使用的插件清单。
        val pluginManifest = readPluginManifest(
            packageFile = packageFile
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：准备本次转换专用的外部工作区。
        val stagingDirectory = runCatching {
            val parentDirectory = requireNotNull(
                value = fileCreator.ensureDirectory(
                    directory = fileDirectories.getExternalAppMagiskDirectoryFile()
                )
            )
            Files.createTempDirectory(
                parentDirectory.toPath(),
                "module-"
            ).toFile()
        }.getOrElse { exception ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't prepare magisk module",
                    errorCause = exception.stackTrace.formatAsMultilineString(),
                    errorCompanion = "Rootless Store could not create a temporary conversion directory for this Magisk module."
                )
            )
        }

        val cleanupStagingDirectory: () -> Unit = {
            runCatching {
                fileDeleter.deleteFileOrDirectory(
                    filePath = stagingDirectory.path
                )
            }
        }
        val templateDirectory = stagingDirectory.resolve(
            relative = "template"
        )
        val convertedPackageFile = stagingDirectory.resolve(
            relative = "package.zip"
        )

        // 操作 3：解包、写入清单并生成普通插件压缩包，转换失败时清理工作区。
        convertPackage(
            packageFile = packageFile,
            pluginManifest = pluginManifest,
            templateDirectory = templateDirectory,
            convertedPackageFile = convertedPackageFile
        ).onErr { error ->
            cleanupStagingDirectory()
            return Err(
                error = error
            )
        }

        // 操作 4：将转换产物及其工作区清理责任交给调用方。
        return Ok(
            value = ConvertedPluginPackage(
                archive = convertedPackageFile,
                pluginManifest = pluginManifest,
                cleanup = cleanupStagingDirectory
            )
        )

    }

    /**
     * 从压缩包读取 module.prop 正文，供归档类型识别和清单生成使用。
     *
     * @param packageFile 要读取的压缩包。
     * @return 读取的原始正文，文件缺失时返回空字符串，读取异常时返回错误。
     * @lastModified 2026-12-25
     */
    internal fun readModuleProperties(
        packageFile: File
    ): Result<String, PluginError> {

        val moduleProperties = runCatching {
            fileReader.loadRawMagiskModuleProp(
                file = packageFile
            )
        }.getOrElse { error ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't read magisk module.prop",
                    errorCause = error.stackTraceToString()
                )
            )
        }
        return Ok(
            value = moduleProperties
        )

    }

    /**
     * 读取压缩包内的 Magisk 模块属性，并根据属性和脚本入口生成插件清单。
     *
     * @param packageFile 要生成插件清单的 Magisk 压缩包。
     * @return 转换后的插件清单，或属性文件读取及解析错误。
     * @lastModified 2026-12-25
     */
    internal fun readPluginManifest(
        packageFile: File
    ): Result<PluginManifest, PluginError> {

        // 操作 1：读取必要的属性文件，缺失或空白时返回清单错误。
        val moduleProperties = readModuleProperties(
            packageFile = packageFile
        ).getOrElse { error ->
            return Err(
                error = error
            )
        }
        if (moduleProperties.isBlank()) {
            return Err(
                error = PluginError(
                    errorMessage = "Can't parse plugin manifest",
                    errorCompanion = "The archive does not contain PluginManifest.json or module.prop."
                )
            )
        }

        // 操作 2：校验属性内容，生成包含实际脚本入口的插件清单。
        return parsePluginManifest(
            packageFile = packageFile,
            moduleProperties = moduleProperties
        )

    }

    /**
     * 校验模块属性，并按照 action.sh 优先于 service.sh 的规则识别入口。
     *
     * @param packageFile 用于检查脚本入口的 Magisk 压缩包。
     * @param moduleProperties 已从 module.prop 读取的属性正文。
     * @return 从模块生成的插件清单，或属性与入口识别错误。
     * @lastModified 2026-12-25
     */
    private fun parsePluginManifest(
        packageFile: File,
        moduleProperties: String
    ): Result<PluginManifest, PluginError> {

        // 操作 1：检查已读取的 module.prop 是否符合 Magisk 属性格式。
        val hasValidModuleProperties = IllusionCube.Prop.validate(
            rawConfig = moduleProperties
        )
        if (!hasValidModuleProperties) {
            return Err(
                error = PluginError(
                    errorMessage = "Magisk module.prop is invalid",
                    errorCompanion = "module.prop exists, but its key-value content could not be recognized as a valid prop file.",
                )
            )
        }

        var pluginManifest: PluginManifest? = null

        // 操作 2：将模块属性解析成结构化数据。
        runCatching {
            val modulePropertiesJson = IllusionCube.Prop(
                rawConfig = moduleProperties
            ).encodeAsJson()
            json.decodeFromString<MagiskProp>(
                string = modulePropertiesJson
            )
        }.onErr { exception ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't parse magisk module.prop",
                    errorCause = exception.stackTrace.formatAsMultilineString(),
                    errorCompanion = "module.prop was converted to JSON, but the result does not match the required MagiskProp fields."
                )
            )
        }.onOk { magiskProperties ->
            // 操作 3：支持使用 action.sh 作为入口的模块，其余模块继续使用 service.sh。
            runCatching {
                fileReader.hasFileInZip(
                    file = packageFile,
                    fileName = "action.sh"
                )
            }.onErr { exception ->
                return Err(
                    error = PluginError(
                        errorMessage = "Can't detect magisk action script",
                        errorCause = exception.stackTrace.formatAsMultilineString(),
                        errorCompanion = "Rootless Store could not inspect whether this module uses action.sh as its entry point."
                    )
                )
            }.onOk { hasActionScript ->
                pluginManifest = PluginManifest(
                    installedVersion = magiskProperties.version,
                    pluginRenderingName = magiskProperties.name,
                    pluginPackageName = magiskProperties.name.replace(
                        oldValue = " ",
                        newValue = ""
                    ),
                    pluginId = magiskProperties.id,
                    iconUri = null,
                    author = magiskProperties.author,
                    pluginDescription = magiskProperties.description,
                    requiredEnvironment = ExecutionContext.ADB,
                    entryPoint = if (hasActionScript) "action.sh" else "service.sh",
                    pluginRunModel = PluginRunModel.Daemon
                )
            }
        }

        return Ok(
            value = checkNotNull(
                value = pluginManifest
            )
        )

    }

    /**
     * 将原包解压到临时目录，写入插件清单后重新压缩。
     *
     * @param packageFile 要解压的 Magisk 压缩包。
     * @param pluginManifest 要加入压缩包的 Rootless Store 插件清单。
     * @param templateDirectory 用于解压和写入清单的工作目录。
     * @param convertedPackageFile 保存转换结果的压缩包。
     * @return 转换成功，或解压、写入清单及重新压缩的错误。
     * @lastModified 2026-12-25
     */
    private fun convertPackage(
        packageFile: File,
        pluginManifest: PluginManifest,
        templateDirectory: File,
        convertedPackageFile: File,
    ): Result<Unit, PluginError> {

        // 操作 1：解压原始模块。
        runCatching {
            archiveExtractor.unzipFromFileToDirectory(
                originFile = packageFile,
                targetDirectory = templateDirectory,
            )
        }.onErr { exception ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't unzip magisk module",
                    errorCause = exception.stackTrace.formatAsMultilineString(),
                    errorCompanion = "The Magisk module was recognized, but Rootless Store could not extract it into the temporary conversion directory."
                )
            )
        }

        // 操作 2：将 Rootless Store 清单加入模块内容。
        runCatching {
            fileCreator.writeTextFile(
                parentDirectory = templateDirectory,
                fileName = "PluginManifest.json",
                content = json.encodeToString(value = pluginManifest),
            )
        }.onErr { exception ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't write PluginManifest.json",
                    errorCause = exception.stackTrace.formatAsMultilineString(),
                    errorCompanion = "The Magisk module was extracted, but Rootless Store could not write the generated PluginManifest.json."
                )
            )
        }

        // 操作 3：将写入清单后的工作目录压缩为插件归档。
        runCatching {
            archiveWriter.rezipFromFile(
                originPluginFile = templateDirectory,
                targetZipFile = convertedPackageFile,
            )
        }.onErr { exception ->
            return Err(
                error = PluginError(
                    errorMessage = "Can't rezip magisk module",
                    errorCause = exception.stackTrace.formatAsMultilineString(),
                    errorCompanion = "The converted Magisk module could not be compressed into a plugin archive."
                )
            )
        }

        return Ok(
            value = Unit
        )

    }

}
