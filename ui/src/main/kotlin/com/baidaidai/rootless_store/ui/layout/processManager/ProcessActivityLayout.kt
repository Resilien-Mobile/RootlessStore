package com.baidaidai.rootless_store.ui.layout.processManager

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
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

@Composable
fun ProcessActivityLayout(

) {

    val processManagerViewModel: ProcessManagerViewModel = hiltViewModel()
    val processDetailsViewModel: ProcessDetailsViewModel = hiltViewModel()
    var selectedProcessFilter by rememberSaveable { mutableStateOf(ProcessManagerFilter.All) }
    var selectedProcessSortOrder by rememberSaveable { mutableStateOf(ProcessManagerSortOrder.Default) }
    var processSearchQuery by rememberSaveable { mutableStateOf("") }
    val processManagerBackStack = rememberNavBackStack(ProcessManagerScreenKey)
    val currentProcessDestination = processManagerBackStack.lastOrNull()

    /**
     * 返回进程列表，保留导航栈中的根页面。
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
                        onBack = ::navigateBack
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

                            if (processManagerBackStack.lastOrNull() == ProcessManagerScreenKey) {

                                processManagerBackStack.add(
                                    ProcessDetailsScreenKey(
                                        processInfo = selectedProcessInfo
                                    )
                                )

                            }

                        },
                        processManagerViewModel = processManagerViewModel
                    )

                }

                entry<ProcessDetailsScreenKey> { processDetailsScreenKey ->

                    ProcessDetailsScreen(
                        processInfo = processDetailsScreenKey.processInfo,
                        contentPadding = contentPadding,
                        onBack = ::navigateBack,
                        processDetailsViewModel = processDetailsViewModel
                    )

                }

            }
        )

    }

}
