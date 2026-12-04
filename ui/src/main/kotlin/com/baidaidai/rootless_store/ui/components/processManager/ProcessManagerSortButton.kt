@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.ui.components.common.SelectionMenu
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示进程排序菜单，并通过回调通知用户选择。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@Composable
fun ProcessManagerSortButton(
    selectedSortOrder: ProcessManagerSortOrder,
    onSortOrderSelected: (ProcessManagerSortOrder) -> Unit
) {

    SelectionMenu(
        options = ProcessManagerSortOrder.entries,
        selectedOption = selectedSortOrder,
        optionLabel = { processSortOrder ->

            when (processSortOrder) {
                ProcessManagerSortOrder.Default -> "Default order"
                ProcessManagerSortOrder.PidAscending -> "PID: low to high"
                ProcessManagerSortOrder.PidDescending -> "PID: high to low"
                ProcessManagerSortOrder.NameAscending -> "Name: A to Z"
                ProcessManagerSortOrder.NameDescending -> "Name: Z to A"
            }

        },
        onOptionSelected = onSortOrderSelected,
        button = { onOpenMenu ->

            IconButton(
                onClick = onOpenMenu
            ) {

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = "Sort processes"
                )

            }

        }
    )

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

        ProcessManagerSortButton(
            selectedSortOrder = ProcessManagerSortOrder.Default,
            onSortOrderSelected = {}
        )

    }

}
