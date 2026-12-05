@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.ui.components.common.SelectionMenu
import com.baidaidai.rootless_store.ui.components.common.HorizontalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示进程排序菜单，并通过回调通知用户选择。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-05
 */
@Composable
fun ProcessManagerSortButton(
    selectedSortOrder: ProcessManagerSortOrder,
    onSortOrderSelected: (ProcessManagerSortOrder) -> Unit
) {

    val context = LocalContext.current
    var isSortMenuExpanded by remember { mutableStateOf(false) }

    Box {

        IconButton(
            onClick = {

                isSortMenuExpanded = true

            },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (selectedSortOrder != ProcessManagerSortOrder.Default) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                },
                contentColor = if (selectedSortOrder != ProcessManagerSortOrder.Default) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    LocalContentColor.current
                }
            )
        ) {

            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = stringResource(R.string.process_manager_sort_description)
            )

        }

        SelectionMenu(
            expanded = isSortMenuExpanded,
            onDismissRequest = {

                isSortMenuExpanded = false

            },
            itemList = ProcessManagerSortOrder.entries,
            onItemSelected = { processSortOrder ->

                onSortOrderSelected(processSortOrder)
                isSortMenuExpanded = false

            },
            offset = DpOffset(
                x = 0.dp,
                y = 8.dp
            ),
            itemText = { processSortOrder ->

                when (processSortOrder) {
                    ProcessManagerSortOrder.Default -> context.getString(R.string.process_manager_sort_default)
                    ProcessManagerSortOrder.PidAscending -> context.getString(R.string.process_manager_sort_pid_ascending)
                    ProcessManagerSortOrder.PidDescending -> context.getString(R.string.process_manager_sort_pid_descending)
                    ProcessManagerSortOrder.NameAscending -> context.getString(R.string.process_manager_sort_name_ascending)
                    ProcessManagerSortOrder.NameDescending -> context.getString(R.string.process_manager_sort_name_descending)
                }

            }
        )

    }

}

/**
 * 预览进程排序菜单入口。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@PreviewLightDark
@Composable
private fun ProcessManagerSortButtonPreview() {

    RootlessStoreTheme {

        Row {

            ProcessManagerSortButton(
                selectedSortOrder = ProcessManagerSortOrder.Default,
                onSortOrderSelected = {}
            )

            HorizontalSpacer(width = 8.dp)

            ProcessManagerSortButton(
                selectedSortOrder = ProcessManagerSortOrder.PidAscending,
                onSortOrderSelected = {}
            )

        }

    }

}
