@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.ui.components.common.HorizontalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 提供 Process 页面 Scaffold 使用的顶部栏。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
object ProcessManagerNecessaryComponents {

    /**
     * 展示 Process 标题以及筛选、排序操作。
     *
     * @since 2026-12-04
     * @lastModified 2026-12-04
     */
    @Composable
    fun ProcessManagerTopAppBar(
        selectedFilter: ProcessManagerFilter,
        selectedSortOrder: ProcessManagerSortOrder,
        onFilterSelected: (ProcessManagerFilter) -> Unit,
        onSortOrderSelected: (ProcessManagerSortOrder) -> Unit
    ) {

        LargeFlexibleTopAppBar(
            title = {

                Text(
                    text = "Process"
                )

            },
            actions = {

                ProcessManagerFilterButton(
                    selectedFilter = selectedFilter,
                    onFilterSelected = onFilterSelected
                )

                HorizontalSpacer(width = 8.dp)

                ProcessManagerSortButton(
                    selectedSortOrder = selectedSortOrder,
                    onSortOrderSelected = onSortOrderSelected
                )

            },
            scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        )

    }

}

/**
 * 预览 Process 顶部栏。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@PreviewLightDark
@Composable
private fun ProcessManagerTopAppBarPreview() {

    RootlessStoreTheme {

        ProcessManagerNecessaryComponents.ProcessManagerTopAppBar(
            selectedFilter = ProcessManagerFilter.All,
            selectedSortOrder = ProcessManagerSortOrder.Default,
            onFilterSelected = {},
            onSortOrderSelected = {}
        )

    }

}
