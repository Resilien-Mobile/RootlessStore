@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.ui.components.common.HorizontalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 提供 Process 页面 Scaffold 使用的顶部栏和底部搜索栏。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
object ProcessManagerNecessaryComponents {

    /**
     * 展示进程详情标题及返回操作。
     *
     * @since 2026-12-06
     * @lastModified 2026-12-06
     */
    @Composable
    fun ProcessDetailsTopAppBar(
        onBack: () -> Unit,
        scrollBehavior: TopAppBarScrollBehavior
    ) {

        LargeFlexibleTopAppBar(
            title = {

                Text(text = stringResource(R.string.process_details_title))

            },
            navigationIcon = {

                IconButton(
                    onClick = onBack
                ) {

                    Icon(
                        painter = painterResource(R.drawable.material_symbols_arrow_back),
                        contentDescription = stringResource(R.string.process_details_back)
                    )

                }

            },
            scrollBehavior = scrollBehavior
        )

    }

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
                    text = stringResource(R.string.process_manager_top_app_bar_title)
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

    /**
     * 在底部展示进程搜索框，并避让系统导航栏和输入法。
     *
     * @since 2026-12-04
     * @lastModified 2026-12-04
     */
    @Composable
    fun ProcessManagerSearchBottomBar(
        searchQuery: String,
        onSearchQueryChanged: (String) -> Unit
    ) {

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                )
        ) {

            ProcessManagerSearchField(
                searchQuery = searchQuery,
                onSearchQueryChanged = onSearchQueryChanged,
                modifier = Modifier.widthIn(max = 608.dp)
            )

        }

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

/**
 * 预览进程底部搜索栏。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@PreviewLightDark
@Composable
private fun ProcessManagerSearchBottomBarPreview() {

    RootlessStoreTheme {

        ProcessManagerNecessaryComponents.ProcessManagerSearchBottomBar(
            searchQuery = "",
            onSearchQueryChanged = {}
        )

    }

}
