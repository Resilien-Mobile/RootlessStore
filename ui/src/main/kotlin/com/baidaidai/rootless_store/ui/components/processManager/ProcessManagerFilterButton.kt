@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.SelectionMenu
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示进程筛选菜单，并通过回调通知用户选择。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@Composable
fun ProcessManagerFilterButton(
    selectedFilter: ProcessManagerFilter,
    onFilterSelected: (ProcessManagerFilter) -> Unit
) {

    SelectionMenu(
        options = ProcessManagerFilter.entries,
        selectedOption = selectedFilter,
        optionLabel = { processFilter ->

            when (processFilter) {
                ProcessManagerFilter.All -> "All processes"
                ProcessManagerFilter.AndroidPackage -> "Android apps"
                ProcessManagerFilter.LinuxProcess -> "Linux processes"
                ProcessManagerFilter.Unknown -> "Unknown"
            }

        },
        onOptionSelected = onFilterSelected,
        button = { onOpenMenu ->

            IconButton(
                onClick = onOpenMenu
            ) {

                Icon(
                    painter = painterResource(id = R.drawable.material_symbols_filter_list),
                    contentDescription = "Filter processes"
                )

            }

        }
    )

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

        ProcessManagerFilterButton(
            selectedFilter = ProcessManagerFilter.All,
            onFilterSelected = {}
        )

    }

}
