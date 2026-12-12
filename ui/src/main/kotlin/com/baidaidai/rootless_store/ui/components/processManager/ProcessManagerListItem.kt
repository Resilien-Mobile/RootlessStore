package com.baidaidai.rootless_store.ui.components.processManager

import android.graphics.Bitmap
import android.widget.Toast
import androidx.collection.intListOf
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.baidaidai.rootless_store.core.util.copyTextToClipboard
import com.baidaidai.rootless_store.domain.process.model.ProcessType
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.SelectionMenu
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme
import com.baidaidai.rootless_store.ui.theme.getListItemColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class ProcessCopyOption(
    val clipboardLabel: String
) {

    ProcessName("Process name"),
    Pid("PID"),
    ProcessNameAndPid("Process name and PID")

}

/**
 * 展示进程信息，并在长按时提供分别或同时复制进程名称和 PID 的菜单。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProcessManagerListItem(
    processInfo: ProcessInfo,
    isPinned: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isCopyMenuExpanded by remember { mutableStateOf(false) }
    var longPressPosition by remember { mutableStateOf(Offset.Zero) }

    val leadingIconResource = when (processInfo.processType) {
        ProcessType.LinuxProcess -> R.drawable.terminal_24px
        ProcessType.AndroidPackage -> R.drawable.material_symbols_applications
        ProcessType.Unknown -> R.drawable.materiral_symbols_help
    }

    val unknownProcessLabel = stringResource(id = R.string.process_manager_unknown_label)
    val displayedProcessName = when (processInfo.processType) {
        ProcessType.Unknown -> unknownProcessLabel
        ProcessType.AndroidPackage -> processInfo.packageName ?: processInfo.processCmdLine ?: unknownProcessLabel
        ProcessType.LinuxProcess -> processInfo.processCmdLine ?: processInfo.packageName ?: unknownProcessLabel
    }

    val packageName = processInfo.packageName?.takeIf {
        processInfo.processType == ProcessType.AndroidPackage && it.isNotBlank()
    }
    val packageIconBitmap = produceState<Bitmap?>(null, packageName) {
        value = null
        value = packageName?.let {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager.getApplicationIcon(it).toBitmap()
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = modifier
    ) {

        ListItem(
            headlineContent = {

                Text(
                    text = displayedProcessName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

            },
            leadingContent = {
                val appIconBitmap = packageIconBitmap.value
                val processIconShape = if (isPinned) {
                    MaterialShapes.VerySunny.toShape()
                } else {
                    CircleShape
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(size = 40.dp)
                        .clip(shape = processIconShape)
                        .background(color = MaterialTheme.colorScheme.secondaryContainer)
                ) {

                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.size(size = 24.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(leadingIconResource),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(size = 24.dp)
                        )
                    }

                }
            },
            trailingContent = {

                Text(
                    text = processInfo.pid.toString()
                )

            },
            colors = getListItemColors(),
            modifier = Modifier
                .pointerInput(processInfo.pid) {

                    awaitEachGesture {

                        val pointerDown = awaitFirstDown(requireUnconsumed = false)
                        longPressPosition = pointerDown.position

                    }

                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {

                        isCopyMenuExpanded = true

                    }
                )
        )

        Box(
            modifier = Modifier
                .absoluteOffset {

                    IntOffset(
                        x = longPressPosition.x.roundToInt(),
                        y = longPressPosition.y.roundToInt()
                    )

                }
                .size(size = 0.dp)
        ) {

            SelectionMenu<ProcessCopyOption?>(
                expanded = isCopyMenuExpanded,
                itemList = listOf(
                    ProcessCopyOption.ProcessName,
                    ProcessCopyOption.Pid,
                    ProcessCopyOption.ProcessNameAndPid
                ),
                itemText = { copyOption ->

                    when (copyOption) {
                        ProcessCopyOption.ProcessName -> "Copy process name"
                        ProcessCopyOption.Pid -> "Copy PID"
                        ProcessCopyOption.ProcessNameAndPid -> "Copy name and PID"
                        null -> ""
                    }

                },
                anchorPosition = rememberProcessCopyMenuAnchorPosition(),
                selectedItem = null,
                onDismissRequest = {

                    isCopyMenuExpanded = false

                },
                onItemSelected = { processCopyOption ->

                    val processNameForCopy =
                        when (processInfo.processType) {
                            ProcessType.Unknown -> processInfo.processCmdLine
                            else -> displayedProcessName
                        }
                    val clipboardText = when (processCopyOption) {
                        ProcessCopyOption.ProcessName -> processNameForCopy
                        ProcessCopyOption.Pid -> processInfo.pid.toString()
                        ProcessCopyOption.ProcessNameAndPid -> processNameForCopy
                            ?.takeIf { it.isNotBlank() }
                            ?.let { processName -> "$processName, ${processInfo.pid}" }

                        null -> null
                    }

                    if (clipboardText.isNullOrBlank()) {

                        Toast.makeText(
                            context,
                            "Process name unavailable",
                            Toast.LENGTH_SHORT
                        ).show()

                    } else {

                        copyTextToClipboard(
                            context = context,
                            clipboardLabel = processCopyOption?.clipboardLabel ?: "Process",
                            clipboardText = clipboardText
                        )

                    }

                    isCopyMenuExpanded = false

                }
            )

        }

    }

}

/**
 * 将复制菜单优先放在长按位置正上方，并在空间不足时选择可见位置。
 *
 * 未审核
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
@Composable
private fun rememberProcessCopyMenuAnchorPosition(): MenuAnchorPosition {

    val density = LocalDensity.current
    val menuGap = with(density) { 32.dp.roundToPx() }
    val horizontalMargin = with(density) { 8.dp.roundToPx() }
    val verticalMargin = with(density) { 48.dp.roundToPx() }

    return remember(menuGap, horizontalMargin, verticalMargin) {

        MenuAnchorPosition.Custom(
            xCandidates = { anchorBounds, windowSize, menuSize ->

                val maximumX = (windowSize.width - menuSize.width - horizontalMargin)
                    .coerceAtLeast(horizontalMargin)
                val centeredX = (anchorBounds.left - menuSize.width / 2)
                    .coerceIn(horizontalMargin, maximumX)

                intListOf(centeredX)

            },
            yCandidates = { anchorBounds, windowSize, menuSize ->

                val aboveAnchor = anchorBounds.top - menuSize.height - menuGap
                val belowAnchor = anchorBounds.bottom + menuGap
                val maximumY = (windowSize.height - menuSize.height - verticalMargin)
                    .coerceAtLeast(verticalMargin)
                val visibleY = aboveAnchor.coerceIn(verticalMargin, maximumY)

                intListOf(aboveAnchor, belowAnchor, visibleY)

            }
        )

    }

}

/**
 * 预览支持长按操作的进程列表项。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun ProcessManagerListItemPreview() {

    RootlessStoreTheme {

        ProcessManagerListItem(
            processInfo = ProcessInfo(
                pid = 1234,
                packageName = null,
                processType = ProcessType.LinuxProcess,
                processCmdLine = "/system/bin/sh"
            )
        )

    }

}
