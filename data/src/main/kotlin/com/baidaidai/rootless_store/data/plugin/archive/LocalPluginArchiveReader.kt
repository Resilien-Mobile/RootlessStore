package com.baidaidai.rootless_store.data.plugin.archive

import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemReadOperatorGatewayImpl
import com.baidaidai.rootless_store.data.plugin.converter.MagiskPackageConverter
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.status.model.ExecutionContext
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.mapError
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import com.github.michaelbull.result.runCatching
import java.io.File
import javax.inject.Inject
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 识别已准备的本地插件归档，并读取安装和登记所需的清单。
 * 调用方在文件操作调度器中调用这些读取方法。
 *
 * @lastModified 2026-12-25
 */
class LocalPluginArchiveReader @Inject constructor(
    private val androidFileSystemReadOperatorGatewayImpl: AndroidFileSystemReadOperatorGatewayImpl,
    private val magiskPackageConverter: MagiskPackageConverter
) {

    private val nativeManifestJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * 读取原生插件清单的运行环境，或在原生清单缺失时检查 Magisk 属性文件。
     *
     * @param packageFile 准备完成的本地 ZIP 归档。
     * @return Magisk 与 Shell 安装标记，或读取和识别时发生的错误。
     * @lastModified 2026-12-25
     */
    internal fun detectPluginArchiveType(
        packageFile: File
    ): Result<LocalPluginArchiveType, PluginError> {

        // 操作 1：优先读取原生清单中的 requiredEnvironment，完整清单留到安装分支读取。
        readNativePluginManifestText(
            packageFile = packageFile
        ).onOk { manifestText ->
            if (manifestText.isNotBlank()) {
                return runCatching {
                    val manifestEnvironment = nativeManifestJson.decodeFromString<PluginManifestEnvironment>(
                        string = manifestText
                    )
                    LocalPluginArchiveType(
                        isMagiskPlugin = false,
                        isShellPlugin = manifestEnvironment.requiredEnvironment == ExecutionContext.ADB
                    )
                }.mapError { error ->
                    nativePluginManifestParseError(
                        error = error
                    )
                }
            }
        }.onErr { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：原生清单缺失时检查 module.prop，Magisk 模块使用 Shell 环境。
        magiskPackageConverter.readModuleProperties(
            packageFile = packageFile
        ).onOk { moduleProperties ->
            if (moduleProperties.isBlank()) {
                return Err(
                    error = PluginError(
                        errorMessage = "Can't parse plugin manifest",
                        errorCompanion = "The archive does not contain PluginManifest.json or module.prop."
                    )
                )
            }
        }.onErr { error ->
            return Err(
                error = error
            )
        }
        return Ok(
            value = LocalPluginArchiveType(
                isMagiskPlugin = true,
                isShellPlugin = true
            )
        )

    }

    /**
     * 读取已识别为原生插件的归档中的完整清单。
     *
     * @param packageFile 原生插件的本地 ZIP 归档。
     * @return 完整插件清单，或读取和解析时发生的错误。
     * @lastModified 2026-12-25
     */
    internal fun readNativePluginManifest(
        packageFile: File
    ): Result<PluginManifest, PluginError> {

        // 操作 1：读取原生清单文本，成功时解析完整清单。
        readNativePluginManifestText(
            packageFile = packageFile
        ).onOk { manifestText ->
            if (manifestText.isNotBlank()) {
                return parseNativePluginManifest(
                    manifestText = manifestText
                )
            }
        }.onErr { error ->
            return Err(
                error = error
            )
        }
        return Err(
            error = PluginError(
                errorMessage = "Can't parse plugin manifest",
                errorCompanion = "Rootless Store could not read PluginManifest.json from the package."
            )
        )

    }

    /**
     * 读取安装登记所需的完整清单。原生清单缺失时，由转换器从 Magisk 属性生成清单。
     *
     * @param packageFile 本次安装使用的本地 ZIP 归档。
     * @return 用于登记的插件清单，或读取和解析时发生的错误。
     * @lastModified 2026-12-25
     */
    internal fun readPluginManifest(
        packageFile: File
    ): Result<PluginManifest, PluginError> {

        // 操作 1：原生清单存在时，直接解析完整清单。
        readNativePluginManifestText(
            packageFile = packageFile
        ).onOk { manifestText ->
            if (manifestText.isNotBlank()) {
                return parseNativePluginManifest(
                    manifestText = manifestText
                )
            }
        }.onErr { error ->
            return Err(
                error = error
            )
        }

        // 操作 2：原生清单缺失时，读取 Magisk 模块的完整清单。
        return magiskPackageConverter.readPluginManifest(
            packageFile = packageFile
        )

    }

    /** 读取原生清单文本。归档未包含清单时，文件读取器返回空字符串。 */
    private fun readNativePluginManifestText(
        packageFile: File
    ): Result<String, PluginError> {

        return runCatching {
            androidFileSystemReadOperatorGatewayImpl.loadRawPluginManifest(
                file = packageFile
            )
        }.mapError { error ->
            PluginError(
                errorMessage = "Can't parse plugin manifest",
                errorCause = error.stackTraceToString(),
                errorCompanion = "Rootless Store could not read PluginManifest.json from the package."
            )
        }

    }

    /** 将原生清单文本解析为安装或登记需要的完整清单。 */
    private fun parseNativePluginManifest(
        manifestText: String
    ): Result<PluginManifest, PluginError> {

        return runCatching {
            androidFileSystemReadOperatorGatewayImpl.parsePluginManifest(
                jsonContent = manifestText
            )
        }.mapError { error ->
            nativePluginManifestParseError(
                error = error
            )
        }

    }

    /** 保留原生清单识别与完整解析的原始异常信息。 */
    private fun nativePluginManifestParseError(
        error: Throwable
    ): PluginError {

        return PluginError(
            errorMessage = "Can't parse plugin manifest",
            errorCause = error.stackTraceToString(),
            errorCompanion = "The manifest schema does not match the current plugin format."
        )

    }

}

/**
 * 本地插件归档的安装标记。Magisk 模块也需要 Shell 环境，安装入口应先判断 Magisk。
 *
 * @property isMagiskPlugin 归档是否来自需要转换的 Magisk 模块。
 * @property isShellPlugin 插件清单是否要求 ADB 执行环境。
 * @lastModified 2026-12-25
 */
internal data class LocalPluginArchiveType(
    val isMagiskPlugin: Boolean,
    val isShellPlugin: Boolean
)

/** 类型检测需要从原生清单解码的运行环境。 */
@Serializable
private data class PluginManifestEnvironment(
    val requiredEnvironment: ExecutionContext
)
