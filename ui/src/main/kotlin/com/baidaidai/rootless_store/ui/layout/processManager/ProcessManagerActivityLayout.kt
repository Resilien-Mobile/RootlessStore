package com.baidaidai.rootless_store.ui.layout.processManager

import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.domain.process.model.ProcessType
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerErrorDialog
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerNecessaryComponents
import com.baidaidai.rootless_store.ui.model.ProcessManagerViewModel
import com.baidaidai.rootless_store.ui.screens.ProcessManagerScreen

@Composable
fun ProcessManagerActivityLayout(
    processManagerViewModel: ProcessManagerViewModel = hiltViewModel()
) {

    // State
    val processListFlow = remember(processManagerViewModel) {
        processManagerViewModel.observeProcessesInfoList()
    }
    val processList by processListFlow.collectAsState(initial = emptyList())
    val processManagerUiState by processManagerViewModel.uiState.collectAsState()
    val processError by processManagerViewModel.processError.collectAsState()
    val pinnedProcessIdentitiesList by processManagerViewModel.pinnedProcessIdentities.collectAsState()
    var selectedProcessFilter by rememberSaveable { mutableStateOf(ProcessManagerFilter.All) }
    var selectedProcessSortOrder by rememberSaveable { mutableStateOf(ProcessManagerSortOrder.Default) }
    var processSearchQuery by rememberSaveable { mutableStateOf("") }

    // Filter, Search, Sort and Pin
    /**
     * 根据进程列表、筛选、搜索、排序及置顶状态更新显示列表。
     *
     * 依次筛选类型、匹配搜索内容、排序并将置顶进程排列在最前，不修改原列表。
     */
    val unknownProcessName = stringResource(R.string.process_manager_unknown_label)
    val displayedProcessLists = remember(
        processList,
        selectedProcessFilter,
        selectedProcessSortOrder,
        processSearchQuery,
        unknownProcessName,
        pinnedProcessIdentitiesList
    ) {

        val filteredProcessList = when (selectedProcessFilter) {
            ProcessManagerFilter.All -> processList
            ProcessManagerFilter.AndroidPackage -> processList.filter { processInfo ->
                processInfo.processType == ProcessType.AndroidPackage
            }
            ProcessManagerFilter.LinuxProcess -> processList.filter { processInfo ->
                processInfo.processType == ProcessType.LinuxProcess
            }
            ProcessManagerFilter.Unknown -> processList.filter { processInfo ->
                processInfo.processType == ProcessType.Unknown
            }
        }

        val searchQuery = processSearchQuery.trim()
        val searchedProcessList = if (searchQuery.isEmpty()) {
            filteredProcessList
        } else {
            filteredProcessList.filter { processInfo ->
                processNameForSorting(processInfo = processInfo, unknownName = unknownProcessName).contains(
                    other = searchQuery,
                    ignoreCase = true
                ) || processInfo.processName?.contains(
                    other = searchQuery,
                    ignoreCase = true
                ) == true || processInfo.packageName?.contains(
                    other = searchQuery,
                    ignoreCase = true
                ) == true || processInfo.pid.toString().contains(other = searchQuery)
            }
        }

        val sortedProcessList = when (selectedProcessSortOrder) {
            ProcessManagerSortOrder.Default -> searchedProcessList
            ProcessManagerSortOrder.PidAscending -> searchedProcessList.sortedBy { processInfo ->
                processInfo.pid
            }
            ProcessManagerSortOrder.PidDescending -> searchedProcessList.sortedByDescending { processInfo ->
                processInfo.pid
            }
            ProcessManagerSortOrder.NameAscending -> searchedProcessList.sortedWith(
                compareBy<ProcessInfo> { processInfo ->
                    processNameForSorting(processInfo = processInfo, unknownName = unknownProcessName).lowercase()
                }.thenBy { processInfo ->

                    processInfo.pid

                }
            )
            ProcessManagerSortOrder.NameDescending -> searchedProcessList.sortedWith(
                compareByDescending<ProcessInfo> { processInfo ->
                    processNameForSorting(processInfo = processInfo, unknownName = unknownProcessName).lowercase()
                }.thenBy { processInfo ->

                    processInfo.pid

                }
            )
        }


        val pinnedProcessList = sortedProcessList.filter { processInfo ->

            processInfo.processIdentity in pinnedProcessIdentitiesList

        }
        val unpinnedProcessList = sortedProcessList.filterNot { processInfo ->

            processInfo.processIdentity in pinnedProcessIdentitiesList

        }

        ProcessManagerDisplayLists(
            pinnedProcessList = pinnedProcessList,
            unpinnedProcessList = unpinnedProcessList
        )

    }

    Scaffold(
        topBar = {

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

        },
        bottomBar = {

            ProcessManagerNecessaryComponents.ProcessManagerSearchBottomBar(
                searchQuery = processSearchQuery,
                onSearchQueryChanged = { searchQuery ->

                    processSearchQuery = searchQuery

                }
            )

        }
    ) { contentPadding ->

        ProcessManagerScreen(
            pinnedProcessList = displayedProcessLists.pinnedProcessList,
            unpinnedProcessList = displayedProcessLists.unpinnedProcessList,
            uiState = processManagerUiState,
            contentPadding = contentPadding,
            onKillProcess = processManagerViewModel::killProcess,
            onSetProcessPinned = processManagerViewModel::syncProcessPinned
        )

    }

    processError?.let { error ->
        ProcessManagerErrorDialog(
            processError = error,
            onDismiss = processManagerViewModel::clearProcessError
        )
    }

}

/**
 * 分别保存经过筛选的置顶进程和未置顶进程。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
private data class ProcessManagerDisplayLists(
    val pinnedProcessList: List<ProcessInfo>,
    val unpinnedProcessList: List<ProcessInfo>
)

/**
 * 获取与进程列表展示内容一致的名称，用于名称排序。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
private fun processNameForSorting(
    processInfo: ProcessInfo,
    unknownName: String
): String {

    return when (processInfo.processType) {
        ProcessType.Unknown -> unknownName
        else -> processInfo.processName
            ?: processInfo.packageName
            ?: unknownName
    }

}
