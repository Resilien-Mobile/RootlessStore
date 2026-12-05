package com.baidaidai.rootless_store.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * 将文本和标签写入系统剪贴板。
 *
 * @param context 用于获取系统剪贴板服务的上下文。
 * @param clipboardLabel 剪贴板内容的标签。
 * @param clipboardText 需要复制的文本。
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
fun copyTextToClipboard(
    context: Context,
    clipboardLabel: String = "",
    clipboardText: String = ""
) {

    val clipboardManager = context.getSystemService(
        Context.CLIPBOARD_SERVICE
    ) as ClipboardManager

    clipboardManager.setPrimaryClip(
        ClipData.newPlainText(clipboardLabel, clipboardText)
    )

}
