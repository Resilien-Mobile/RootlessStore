package com.baidaidai.rootless_store.ui.layout.processManager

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
    var selectedProcessFilter by rememberSaveable { mutableStateOf(ProcessManagerFilter.All) }
    var selectedProcessSortOrder by rememberSaveable { mutableStateOf(ProcessManagerSortOrder.Default) }

    // Filter and Sort
    /**
     * 根据三个param进行update状态
     *
     * 先filter再sort，全程不进行cache，直接劫持原list进行操作
     */
    val displayedProcessList = remember(
        key1 = processList,
        key2 = selectedProcessFilter,
        key3 = selectedProcessSortOrder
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

        when (selectedProcessSortOrder) {
            ProcessManagerSortOrder.Default -> filteredProcessList
            ProcessManagerSortOrder.PidAscending -> filteredProcessList.sortedBy { processInfo ->
                processInfo.pid
            }
            ProcessManagerSortOrder.PidDescending -> filteredProcessList.sortedByDescending { processInfo ->
                processInfo.pid
            }
            ProcessManagerSortOrder.NameAscending -> filteredProcessList.sortedWith(
                compareBy<ProcessInfo> { processInfo ->
                    processNameForSorting(processInfo = processInfo).lowercase()
                }.thenBy { processInfo ->

                    processInfo.pid

                }
            )
            ProcessManagerSortOrder.NameDescending -> filteredProcessList.sortedWith(
                compareByDescending<ProcessInfo> { processInfo ->
                    processNameForSorting(processInfo = processInfo).lowercase()
                }.thenBy { processInfo ->

                    processInfo.pid

                }
            )
        }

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

        }
    ) { contentPadding ->

        ProcessManagerScreen(
            processList = displayedProcessList,
            uiState = processManagerUiState,
            contentPadding = contentPadding,
            onKillProcess = processManagerViewModel::killProcess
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
 * 获取与进程列表展示内容一致的名称，用于名称排序。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
private fun processNameForSorting(
    processInfo: ProcessInfo
): String {

    return when (processInfo.processType) {
        ProcessType.Unknown -> "Unknown"
        else -> processInfo.processName
            ?: processInfo.packageName
            ?: processInfo.processType.name
    }

}
