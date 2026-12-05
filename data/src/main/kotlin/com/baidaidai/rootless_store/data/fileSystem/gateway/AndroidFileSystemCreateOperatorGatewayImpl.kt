package com.baidaidai.rootless_store.data.fileSystem.gateway

import com.baidaidai.rootless_store.data.R

import android.content.Context
import android.net.Uri
import com.baidaidai.rootless_store.domain.fileSystem.gateway.AndroidFileSystemCreateOperatorGateway
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

class AndroidFileSystemCreateOperatorGatewayImpl @Inject constructor(
    @ApplicationContext private val context: Context
): AndroidFileSystemCreateOperatorGateway {

    // Create FS Operator
    fun ensureFilesDirectory(path: String) {
        if (!hasInternalDirectory(path)) {
            File(context.filesDir, path).mkdirs()
        }
    } // /File

    fun ensureCacheDirectory(path: String) {
        if (!hasCacheDirectory(path)) {
            File(context.cacheDir, path).mkdirs()
        }
    } // /Cache/path  e.g. /Cache/Plugin

    @Deprecated(
        message = "Not Longer Recommended",
        replaceWith = ReplaceWith("resolveChildFile(destinationDirectory, fileNameWithoutExtension + \".zip\").createNewFile()")
    )
    fun createEmptyZipFile(destinationDirectory: File, fileNameWithoutExtension: String): Boolean {
        val isZipFileCreated = File(destinationDirectory, "$fileNameWithoutExtension.zip").createNewFile()
        return isZipFileCreated
    }

    override fun resolveChildFile(parentDirectory: File, childName: String): File {
        return File(parentDirectory, childName)
    } // /File/Plugin/PLUGIN

    override fun ensureDirectory(directory: File): File? {
        return directory.takeIf {
            it.isDirectory || it.mkdirs()
        }
    }

    override fun createTemporaryFile(
        directory: File,
        prefix: String,
        suffix: String
    ): File {

        return File.createTempFile(prefix, suffix, directory)

    }

    fun writeTextFile(parentDirectory: File, fileName: String, content: String): File {
        val targetFile = File(parentDirectory, fileName)
        targetFile.writeText(content)
        return targetFile
    }

    /**
     * 将 URI 指向的内容复制到目标文件，必要时创建父目录。
     *
     * 本方法不会切换线程，调用方应在适合文件操作的调度器中调用。
     *
     * @param originFileUri 源文件的 Android URI。
     * @param targetFile 复制内容写入的目标文件。
     * @return 复制完成后的目标文件。
     * @since 2026-09-04
     * @lastModified 2026-12-04
     */
    suspend fun copyUriToFile(
        originFileUri: Uri,
        targetFile: File
    ): File {

        targetFile.parentFile?.mkdirs()
        val originInputStream = requireNotNull(
            context.contentResolver.openInputStream(originFileUri)
        ) {
            context.getString(R.string.file_system_read_selected_file_failed)
        }

        originInputStream.use { inputStream ->

            FileOutputStream(targetFile).use { targetOutputStream ->

                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val bytesRead = inputStream.read(buffer)
                    if (bytesRead < 0) break
                    targetOutputStream.write(buffer, 0, bytesRead)
                }

            }

        }

        return targetFile

    }

    /**
     * 将源文件内容复制到目标文件，必要时创建目标父目录，并保留源文件。
     *
     * 此方法支持直接覆盖已有目标文件，但复制不是原子操作。
     * 如果写入中断或失败，目标文件可能为空或只包含部分内容，原有内容无法保证保留。
     *
     * @param originFile 需要复制的源文件。
     * @param targetFile 复制内容写入的目标文件。
     * @return 复制完成后的目标文件。
     * @since 2026-10-21
     * @lastModified 2026-12-04
     */
    fun copyFileToFile(originFile: File, targetFile: File): File {
        targetFile.parentFile?.mkdirs()
        originFile.inputStream().use { originInputStream ->
            FileOutputStream(targetFile).use { targetOutputStream ->
                originInputStream.copyTo(targetOutputStream)
            }
        }

        return targetFile
    }

    private fun hasInternalDirectory(path: String): Boolean {
        val targetFile = File(context.filesDir, path)
        return targetFile.exists()
    } // /File/?

    private fun hasCacheDirectory(path: String): Boolean {
        val targetFile = File(context.cacheDir, path)
        return targetFile.exists()
    } // /Cache/?

}
