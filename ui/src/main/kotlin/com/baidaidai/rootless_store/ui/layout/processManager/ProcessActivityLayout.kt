package com.baidaidai.rootless_store.ui.layout.processManager

import androidx.compose.material3.Scaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerNecessaryComponents
import com.baidaidai.rootless_store.ui.model.ProcessManagerViewModel
import com.baidaidai.rootless_store.ui.model.ProcessDetailsViewModel
import com.baidaidai.rootless_store.ui.navigation.model.ProcessDetailsScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.ProcessManagerScreenKey
import com.baidaidai.rootless_store.ui.navigation.rootlessStoreBackTransition
import com.baidaidai.rootless_store.ui.navigation.rootlessStoreForwardTransition
import com.baidaidai.rootless_store.ui.screens.ProcessManagerScreen
import com.baidaidai.rootless_store.ui.screens.ProcessDetailsScreen

/** 管理进程列表和仅携带 PID 的详情路由，详情数据由各页面进入后按需加载。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcessActivityLayout(

) {

    val processManagerViewModel: ProcessManagerViewModel = hiltViewModel()
    var selectedProcessFilter by rememberSaveable { mutableStateOf(ProcessManagerFilter.All) }
    var selectedProcessSortOrder by rememberSaveable { mutableStateOf(ProcessManagerSortOrder.Default) }
    var processSearchQuery by rememberSaveable { mutableStateOf("") }
    val processManagerBackStack = rememberNavBackStack(ProcessManagerScreenKey)
    val currentProcessDestination = processManagerBackStack.lastOrNull()
    val detailsScrollBehavior = key(currentProcessDestination) {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }

    /**
     * 返回上一层进程详情或进程列表，保留导航栈中的根页面。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
     */
    fun navigateBack() {

        if (processManagerBackStack.size > 1) {

            processManagerBackStack.removeLastOrNull()

        }

    }

    Scaffold(
        modifier = if (currentProcessDestination is ProcessDetailsScreenKey) {
            Modifier.nestedScroll(detailsScrollBehavior.nestedScrollConnection)
        } else {
            Modifier
        },
        topBar = {

            when (currentProcessDestination) {
                ProcessManagerScreenKey -> {

                    ProcessManagerNecessaryComponents.ProcessManagerTopAppBar(
                        selectedFilter = selectedProcessFilter,
                        selectedSortOrder = selectedProcessSortOrder,
                        onFilterSelected = { processFilter ->

                            selectedProcessFilter = processFilter

                        },
                        onSortOrderSelected = { processSortOrder ->

                            selectedProcessSortOrder = processSortOrder

                        }
                    )

                }
                is ProcessDetailsScreenKey -> {

                    ProcessManagerNecessaryComponents.ProcessDetailsTopAppBar(
                        onBack = ::navigateBack,
                        scrollBehavior = detailsScrollBehavior
                    )

                }
                else -> Unit
            }

        },
        bottomBar = {

            if (currentProcessDestination == ProcessManagerScreenKey) {

                ProcessManagerNecessaryComponents.ProcessManagerSearchBottomBar(
                    searchQuery = processSearchQuery,
                    onSearchQueryChanged = { searchQuery ->

                        processSearchQuery = searchQuery

                    }
                )

            }

        }
    ) { contentPadding ->

        NavDisplay(
            backStack = processManagerBackStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            onBack = ::navigateBack,
            transitionSpec = {

                rootlessStoreForwardTransition()

            },
            popTransitionSpec = {

                rootlessStoreBackTransition()

            },
            predictivePopTransitionSpec = {

                rootlessStoreBackTransition()

            },
            entryProvider = entryProvider {

                entry<ProcessManagerScreenKey> {

                    ProcessManagerScreen(
                        selectedProcessFilter = selectedProcessFilter,
                        selectedProcessSortOrder = selectedProcessSortOrder,
                        processSearchQuery = processSearchQuery,
                        contentPadding = contentPadding,
                        onProcessSelected = { selectedProcessInfo ->

                            // 操作 1：从列表项取出 PID，进入详情后再查询完整信息。
                            if (processManagerBackStack.lastOrNull() == ProcessManagerScreenKey) {

                                processManagerBackStack.add(
                                    ProcessDetailsScreenKey(
                                        pid = selectedProcessInfo.pid
                                    )
                                )

                            }

                        },
                        processManagerViewModel = processManagerViewModel
                    )

                }

                entry<ProcessDetailsScreenKey> { processDetailsScreenKey ->

                    // 操作 2：为当前详情页保留独立 ViewModel，父子页面分别按 PID 加载。
                    val processDetailsViewModel: ProcessDetailsViewModel = hiltViewModel()

                    ProcessDetailsScreen(
                        processPid = processDetailsScreenKey.pid,
                        contentPadding = contentPadding,
                        onBack = ::navigateBack,
                        onProcessSelected = { parentPid ->

                            // 操作 3：点击父进程后只传递 PPID，由目标页面懒加载其详情。
                            if (processManagerBackStack.lastOrNull() == processDetailsScreenKey &&
                                parentPid > 0 && parentPid != processDetailsScreenKey.pid
                            ) {
                                processManagerBackStack.add(
                                    ProcessDetailsScreenKey(pid = parentPid)
                                )
                            }

                        },
                        processDetailsViewModel = processDetailsViewModel
                    )

                }

            }
        )

    }

}
