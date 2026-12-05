@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.SelectionMenu
import com.baidaidai.rootless_store.ui.components.common.HorizontalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示进程筛选菜单，并通过回调通知用户选择。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-05
 */
@Composable
fun ProcessManagerFilterButton(
    selectedFilter: ProcessManagerFilter,
    onFilterSelected: (ProcessManagerFilter) -> Unit
) {

    val context = LocalContext.current
    var isFilterMenuExpanded by remember { mutableStateOf(false) }

    Box {

        IconButton(
            onClick = {

                isFilterMenuExpanded = true

            },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (selectedFilter != ProcessManagerFilter.All) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                },
                contentColor = if (selectedFilter != ProcessManagerFilter.All) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    LocalContentColor.current
                }
            )
        ) {

            Icon(
                painter = painterResource(id = R.drawable.material_symbols_filter_list),
                contentDescription = stringResource(R.string.process_manager_filter_description)
            )

        }

        SelectionMenu(
            expanded = isFilterMenuExpanded,
            onDismissRequest = {

                isFilterMenuExpanded = false

            },
            itemList = ProcessManagerFilter.entries,
            onItemSelected = { processFilter ->

                onFilterSelected(processFilter)
                isFilterMenuExpanded = false

            },
            offset = DpOffset(
                x = 0.dp,
                y = 8.dp
            ),
            itemText = { processFilter ->

                when (processFilter) {
                    ProcessManagerFilter.All -> context.getString(R.string.process_manager_filter_all)
                    ProcessManagerFilter.AndroidPackage -> context.getString(R.string.process_manager_filter_android)
                    ProcessManagerFilter.LinuxProcess -> context.getString(R.string.process_manager_filter_linux)
                    ProcessManagerFilter.Unknown -> context.getString(R.string.process_manager_unknown_label)
                }

            }
        )

    }

}

/**
 * 预览进程筛选菜单入口。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@PreviewLightDark
@Composable
private fun ProcessManagerFilterButtonPreview() {

    RootlessStoreTheme {

        Row {

            ProcessManagerFilterButton(
                selectedFilter = ProcessManagerFilter.All,
                onFilterSelected = {}
            )

            HorizontalSpacer(width = 8.dp)

            ProcessManagerFilterButton(
                selectedFilter = ProcessManagerFilter.AndroidPackage,
                onFilterSelected = {}
            )

        }

    }

}
