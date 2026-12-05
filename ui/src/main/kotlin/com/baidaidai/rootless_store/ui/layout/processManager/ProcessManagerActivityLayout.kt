package com.baidaidai.rootless_store.ui.layout.processManager

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerFilter
import com.baidaidai.rootless_store.domain.process.model.ProcessManagerSortOrder
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerNecessaryComponents
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerErrorDialog
import com.baidaidai.rootless_store.ui.model.ProcessManagerViewModel
import com.baidaidai.rootless_store.ui.screens.ProcessManagerScreen

@Composable
fun ProcessManagerActivityLayout(

) {

    val processManagerViewModel: ProcessManagerViewModel = hiltViewModel()
    val processError by processManagerViewModel.processError.collectAsState()
    var selectedProcessFilter by rememberSaveable { mutableStateOf(ProcessManagerFilter.All) }
    var selectedProcessSortOrder by rememberSaveable { mutableStateOf(ProcessManagerSortOrder.Default) }
    var processSearchQuery by rememberSaveable { mutableStateOf("") }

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
            selectedProcessFilter = selectedProcessFilter,
            selectedProcessSortOrder = selectedProcessSortOrder,
            processSearchQuery = processSearchQuery,
            contentPadding = contentPadding,
            processManagerViewModel = processManagerViewModel
        )

        processError?.let { error ->

            ProcessManagerErrorDialog(
                processError = error,
                onDismiss = processManagerViewModel::clearProcessError
            )

        }

    }

}
