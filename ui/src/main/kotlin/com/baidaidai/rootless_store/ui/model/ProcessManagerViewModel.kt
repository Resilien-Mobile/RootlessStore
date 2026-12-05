package com.baidaidai.rootless_store.ui.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.process.AbortProcessUseCase
import com.baidaidai.rootless_store.application.process.ObserveProcessesUseCase
import com.baidaidai.rootless_store.application.process.ObservePinnedProcessesUseCase
import com.baidaidai.rootless_store.application.process.SyncProcessPinUseCase
import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ProcessManagerUiState(
    val isProcessListUnavailable: Boolean = true
)

@HiltViewModel
class ProcessManagerViewModel @Inject constructor(
    private val observeProcessesUseCase: ObserveProcessesUseCase,
    private val abortProcessUseCase: AbortProcessUseCase,
    private val observePinnedProcessesUseCase: ObservePinnedProcessesUseCase,
    private val syncProcessPinUseCase: SyncProcessPinUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProcessManagerUiState())
    val uiState: StateFlow<ProcessManagerUiState> = _uiState.asStateFlow()

    private val _processError = MutableStateFlow<ProcessError?>(null)
    val processError = _processError.asStateFlow()

    val pinnedProcessIdentities: StateFlow<List<String>> = observePinnedProcessesUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000),
            initialValue = emptyList()
        )

    fun observeProcessesInfoList(): Flow<List<ProcessInfo>> =
        observeProcessesUseCase()
            .map { processInfoListResult ->

                processInfoListResult
                    .onOk { processInfoList ->
                        _uiState.value = ProcessManagerUiState(
                            isProcessListUnavailable = processInfoList.isEmpty()
                        )
                    }
                    .onErr { processError ->
                        _uiState.value = ProcessManagerUiState(
                            isProcessListUnavailable = true
                        )
                        _processError.value = processError
                    }
                    .getOrElse { emptyList() }

            }

    suspend fun killProcess(
        progressPid: Int
    ): Boolean {

        _processError.value = null

        abortProcessUseCase(progressPid)
            .getOrElse { processError ->
                _processError.value = processError
                return false
            }

        return true

    }

    /**
     * 同步进程的置顶状态；缺少稳定标识或保存失败时发送错误。
     *
     * @since 2026-12-05
     * @lastModified 2026-12-05
     */
    suspend fun syncProcessPinned(
        processInfo: ProcessInfo,
        isPinned: Boolean
    ) {

        _processError.value = null
        val processIdentity = processInfo.processIdentity

        if (processIdentity.isNullOrBlank()) {

            _processError.value = ProcessError(
                errorMessage = "Cannot pin process",
                errorCompanion = "This process has no stable name to save."
            )
            return

        }

        syncProcessPinUseCase(
            processIdentity = processIdentity,
            isPinned = isPinned
        ).onErr { processError ->

            _processError.value = processError

        }

    }

    fun clearProcessError() {

        _processError.value = null

    }

}
