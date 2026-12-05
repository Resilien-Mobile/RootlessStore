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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.VerticalSpacer
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerListItem
import com.baidaidai.rootless_store.ui.model.ProcessManagerUiState
import com.baidaidai.rootless_store.ui.theme.getExpressiveListItemShape
import kotlinx.coroutines.launch

@Composable
fun ProcessManagerScreen(
    pinnedProcessList: List<ProcessInfo>,
    unpinnedProcessList: List<ProcessInfo>,
    uiState: ProcessManagerUiState,
    contentPadding: PaddingValues,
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
 * 展示进程条目，并处理置顶及结束进程的滑动操作。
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
                        painter = painterResource(R.drawable.material_symbols_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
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
            isPinned = isProcessPinned
        )

    }

}
