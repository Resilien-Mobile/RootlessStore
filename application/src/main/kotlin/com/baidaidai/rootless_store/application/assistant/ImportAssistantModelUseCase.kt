package com.baidaidai.rootless_store.application.assistant

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.baidaidai.rootless_store.application.R

import android.net.Uri
import com.baidaidai.rootless_store.data.assistant.gateway.EngineGatewayImpl
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemCreateOperatorGatewayImpl
import com.baidaidai.rootless_store.data.fileSystem.gateway.AndroidFileSystemReadOperatorGatewayImpl
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDefaultOperatorGateway
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemDeleteOperatorGateway
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 编排 Assistant 模型的临时导入、格式检查、文件替换和临时文件清理。
 *
 * 文件头检查不保证模型完整或能在设备上加载；复制目标文件时发生错误可能损坏原模型。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-04
 */
class ImportAssistantModelUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val androidFileSystemDefaultOperatorGateway: AndroidFileSystemDefaultOperatorGateway,
    private val androidFileSystemCreateOperatorGatewayImpl: AndroidFileSystemCreateOperatorGatewayImpl,
    private val androidFileSystemReadOperatorGatewayImpl: AndroidFileSystemReadOperatorGatewayImpl,
    private val androidFileSystemDeleteOperatorGateway: AndroidFileSystemDeleteOperatorGateway,
    private val engineGatewayImpl: EngineGatewayImpl
) {

    /**
     * 导入用户选择的模型，完成文件头检查后更新模型文件，并清理临时文件。
     *
     * @param uri 用户通过 SAF 选择的模型文件 URI。
     * @return 导入成功时返回 Unit，失败时返回 AssistantError。
     * @since 2026-12-03
     * @lastModified 2026-12-04
     */
    suspend operator fun invoke(
        uri: Uri
    ): Result<Unit, AssistantError> = withContext(Dispatchers.IO) {

        var temporaryModelFile: File? = null

        // 准备模型目录及本次导入的临时文件。
        val importResult = runCatching {

            val modelDirectory = prepareModelDirectory()
            val stagedModelFile = androidFileSystemCreateOperatorGatewayImpl.createTemporaryFile(
                directory = modelDirectory,
                prefix = "assistant-model-",
                suffix = ".litertlm"
            )
            temporaryModelFile = stagedModelFile

            // 将所选文件复制到临时文件并检查格式。
            copyAndValidateModel(
                modelUri = uri,
                stagedModelFile = stagedModelFile
            )


            // 释放已加载的引擎，再更新约定位置的模型文件。
            replaceAssistantModel(
                modelDirectory = modelDirectory,
                stagedModelFile = stagedModelFile
            )

        }

        // 清理本次导入的临时文件。
        temporaryModelFile?.let { stagedModelFile ->

            androidFileSystemDeleteOperatorGateway.deleteFileOrDirectory(
                filePath = stagedModelFile.path
            )

        }

        importResult.fold(
            onSuccess = {

                Ok(value = Unit)

            },
            onFailure = { error ->

                Err(
                    error = AssistantError(
                        errorMessage = context.getString(R.string.assistant_model_import_error_title),
                        errorCause = error.stackTraceToString(),
                        errorCompanion = error.message ?: context.getString(R.string.assistant_model_import_error_description)
                    )
                )

            }
        )

    }

    /**
     * 获取应用外部文件目录，并准备 Assistant 模型目录。
     *
     * @since 2026-12-04
     * @lastModified 2026-12-04
     */
    private fun prepareModelDirectory(): File {

        val externalFilesDirectory = requireNotNull(
            androidFileSystemDefaultOperatorGateway.findExternalAppFilesDirectoryFile()
        ) {
            context.getString(R.string.assistant_model_import_storage_unavailable)
        }
        val modelDirectory = androidFileSystemCreateOperatorGatewayImpl.resolveChildFile(
            parentDirectory = externalFilesDirectory,
            childName = "models"
        )

        return requireNotNull(
            androidFileSystemCreateOperatorGatewayImpl.ensureDirectory(
                directory = modelDirectory
            )
        ) {
            context.getString(R.string.assistant_model_import_directory_unavailable)
        }

    }

    /**
     * 复制用户选择的文件，并根据文件头检查 LiteRT-LM 格式。
     *
     * @since 2026-12-04
     * @lastModified 2026-12-04
     */
    private suspend fun copyAndValidateModel(
        modelUri: Uri,
        stagedModelFile: File
    ) {

        androidFileSystemCreateOperatorGatewayImpl.copyUriToFile(
            originFileUri = modelUri,
            targetFile = stagedModelFile
        )

        val modelFileHeader = androidFileSystemReadOperatorGatewayImpl.readFileHeader(
            file = stagedModelFile,
            byteCount = 8
        )
        require(
            modelFileHeader.contentEquals("LITERTLM".toByteArray(Charsets.US_ASCII))
        ) {
            context.getString(R.string.assistant_model_import_invalid_format)
        }

    }

    /**
     * 关闭当前 Assistant 引擎，并将临时模型复制到约定位置。
     *
     * @since 2026-12-04
     * @lastModified 2026-12-04
     */
    private fun replaceAssistantModel(
        modelDirectory: File,
        stagedModelFile: File
    ) {

        val modelFile = androidFileSystemCreateOperatorGatewayImpl.resolveChildFile(
            parentDirectory = modelDirectory,
            childName = "Qwen.litertlm"
        )

        engineGatewayImpl.closeAssistantEngine()
        androidFileSystemCreateOperatorGatewayImpl.copyFileToFile(
            originFile = stagedModelFile,
            targetFile = modelFile
        )

    }

}
