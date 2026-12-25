package com.baidaidai.rootless_store.core.filesystem

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/**
 * 提供 Android 应用的内部和外部文件目录、缓存目录。
 *
 * @param context 用于获取应用专属目录的 Android 应用上下文。
 * @since 2026-12-25
 * @lastModified 2026-12-25
 */
class AndroidDirectoryProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** 应用的内部文件目录。 */
    val internalFilesDirectory: File
        get() = context.filesDir

    /** 应用的内部缓存目录。 */
    val internalCacheDirectory: File
        get() = context.cacheDir

    /** 应用的外部文件目录，外部存储不可用时为 null。 */
    val externalFilesDirectory: File?
        get() = context.getExternalFilesDir(
            null
        )

    /** 应用的外部缓存目录，外部存储不可用时为 null。 */
    val externalCacheDirectory: File?
        get() = context.externalCacheDir

}
