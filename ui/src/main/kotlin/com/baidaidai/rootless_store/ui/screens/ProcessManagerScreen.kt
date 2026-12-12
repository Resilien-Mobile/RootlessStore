package com.baidaidai.rootless_store.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.domain.process.model.ProcessType
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.VerticalSpacer
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerErrorDialog
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerListItem
import com.baidaidai.rootless_store.ui.model.ProcessManagerUiState
import com.baidaidai.rootless_store.ui.model.ProcessManagerViewModel
import com.baidaidai.rootless_store.ui.theme.getExpressiveListItemShape
import kotlinx.coroutines.launch

@Composable
fun ProcessManagerScreen(
    selectedProcessFilter: ProcessManagerFilter,
    selectedProcessSortOrder: ProcessManagerSortOrder,
    processSearchQuery: String,
    contentPadding: PaddingValues,
    onProcessSelected: (ProcessInfo) -> Unit,
    processManagerViewModel: ProcessManagerViewModel
) {

    // State
    val processListFlow = remember(processManagerViewModel) {

        processManagerViewModel.observeProcessesInfoList()

    }
    val processList by processListFlow.collectAsState(initial = emptyList())
    val processManagerUiState by processManagerViewModel.uiState.collectAsState()
    val processError by processManagerViewModel.processError.collectAsState()
    val pinnedProcessIdentitiesList by processManagerViewModel.pinnedProcessIdentities.collectAsState()

    // Filter, Search, Sort and Pin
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
                ) || processInfo.processCmdLine?.contains(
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

            processInfo.processCmdLine in pinnedProcessIdentitiesList

        }
        val unpinnedProcessList = sortedProcessList.filterNot { processInfo ->

            processInfo.processCmdLine in pinnedProcessIdentitiesList

        }

        ProcessManagerDisplayLists(
            pinnedProcessList = pinnedProcessList,
            unpinnedProcessList = unpinnedProcessList
        )

    }

    ProcessManagerContent(
        pinnedProcessList = displayedProcessLists.pinnedProcessList,
        unpinnedProcessList = displayedProcessLists.unpinnedProcessList,
        uiState = processManagerUiState,
        contentPadding = contentPadding,
        onProcessSelected = onProcessSelected,
        onKillProcess = processManagerViewModel::killProcess,
        onSetProcessPinned = processManagerViewModel::syncProcessPinned
    )

    processError?.let { error ->

        ProcessManagerErrorDialog(
            processError = error,
            onDismiss = processManagerViewModel::clearProcessError
        )

    }

}

@Composable
private fun ProcessManagerContent(
    pinnedProcessList: List<ProcessInfo>,
    unpinnedProcessList: List<ProcessInfo>,
    uiState: ProcessManagerUiState,
    contentPadding: PaddingValues,
    onProcessSelected: (ProcessInfo) -> Unit,
    onKillProcess: suspend (Int) -> Boolean,
    onSetProcessPinned: suspend (ProcessInfo, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val processList = remember(pinnedProcessList, unpinnedProcessList) {

        pinnedProcessList + unpinnedProcessList

    }

    if (uiState.isProcessListUnavailable) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding())
        ) {
            Icon(
                painter = painterResource(R.drawable.material_symbols_disabled),
                modifier = Modifier.size(64.dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Text(
                text = stringResource(R.string.process_manager_empty_state_message),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }

    } else if (processList.isEmpty()) {

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding())
        ) {

            Text(
                text = stringResource(R.string.process_manager_no_matches),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

        }

    } else {

        LazyColumn(
            contentPadding = PaddingValues(
                bottom = contentPadding.calculateBottomPadding(),
            ),
            modifier = modifier
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding()
                )
                .padding(horizontal = 16.dp)
        ) {

            itemsIndexed(
                items = pinnedProcessList,
                key = { _, processInfo -> processInfo.pid },
            ) { index, processInfo ->

                ProcessManagerSwipeableItem(
                    processInfo = processInfo,
                    isProcessPinned = true,
                    processIndex = index,
                    processList = processList,
                    onProcessSelected = onProcessSelected,
                    onKillProcess = onKillProcess,
                    onSetProcessPinned = onSetProcessPinned
                )

                if (index != processList.lastIndex) {
                    VerticalSpacer(height = 2.dp)
                }

            }

            itemsIndexed(
                items = unpinnedProcessList,
                key = { _, processInfo -> processInfo.pid },
            ) { index, processInfo ->

                val processIndex = pinnedProcessList.size + index
                ProcessManagerSwipeableItem(
                    processInfo = processInfo,
                    isProcessPinned = false,
                    processIndex = processIndex,
                    processList = processList,
                    onProcessSelected = onProcessSelected,
                    onKillProcess = onKillProcess,
                    onSetProcessPinned = onSetProcessPinned
                )

                if (processIndex != processList.lastIndex) {
                    VerticalSpacer(height = 2.dp)
                }

            }

        }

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
        ProcessType.AndroidPackage -> processInfo.packageName
            ?: processInfo.processCmdLine
            ?: unknownName
        ProcessType.LinuxProcess -> processInfo.processCmdLine
            ?: processInfo.packageName
            ?: unknownName
    }

}

/**
 * 展示进程条目，并处理置顶及结束进程的滑动操作。
 *
 * 后续可以考虑变成公共组件
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
@Composable
private fun ProcessManagerSwipeableItem(
    processInfo: ProcessInfo,
    isProcessPinned: Boolean,
    processIndex: Int,
    processList: List<ProcessInfo>,
    onProcessSelected: (ProcessInfo) -> Unit,
    onKillProcess: suspend (Int) -> Boolean,
    onSetProcessPinned: suspend (ProcessInfo, Boolean) -> Unit
) {

    val coroutineScope = rememberCoroutineScope()
    val swipeToDismissBoxState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = swipeToDismissBoxState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        onDismiss = { dismissDirection ->

            when (dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> {

                    coroutineScope.launch {

                        swipeToDismissBoxState.reset()
                        onSetProcessPinned(processInfo, !isProcessPinned)

                    }

                }
                SwipeToDismissBoxValue.EndToStart -> {

                    coroutineScope.launch {

                        val isProcessKilled = onKillProcess(processInfo.pid)
                        if (!isProcessKilled) {
                            swipeToDismissBoxState.reset()
                        }

                    }

                }
                SwipeToDismissBoxValue.Settled -> Unit
            }

        },
        backgroundContent = {

            val isPinDirection = swipeToDismissBoxState.dismissDirection ==
                SwipeToDismissBoxValue.StartToEnd

            Box(
                contentAlignment = if (isPinDirection) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = if (isPinDirection) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    )
            ) {

                if (isPinDirection) {

                    Icon(
                        painter = painterResource(R.drawable.material_symbols_star),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(start = 16.dp)
                    )

                } else {

                    Icon(
                        painter = painterResource(R.drawable.material_symbols_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(end = 16.dp)
                    )

                }

            }

        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                shape = getExpressiveListItemShape(
                    index = processIndex,
                    list = processList
                )
            )
    ) {

        ProcessManagerListItem(
            processInfo = processInfo,
            isPinned = isProcessPinned,
            onClick = {

                onProcessSelected(processInfo)

            }
        )

    }

}
