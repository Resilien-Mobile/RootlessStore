package com.baidaidai.rootless_store.ui.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.process.AbortProcessUseCase
import com.baidaidai.rootless_store.application.process.FindProcessDetailsUseCase
import com.baidaidai.rootless_store.application.process.ObservePinnedProcessesUseCase
import com.baidaidai.rootless_store.application.process.SyncProcessPinUseCase
import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProcessDetailsUiState(
    val isLoading: Boolean = true,
    val isPinned: Boolean = false
)

@HiltViewModel
class ProcessDetailsViewModel @Inject constructor(
    private val findProcessDetailsUseCase: FindProcessDetailsUseCase,
    private val abortProcessUseCase: AbortProcessUseCase,
    private val observePinnedProcessesUseCase: ObservePinnedProcessesUseCase,
    private val syncProcessPinUseCase: SyncProcessPinUseCase
) : ViewModel() {

    private val _processError = MutableStateFlow<ProcessError?>(null)
    val processError = _processError.asStateFlow()

    private val isLoading = MutableStateFlow(true)
    private val currentProcessIdentity = MutableStateFlow<String?>(null)

    val processDetailsUiState: StateFlow<ProcessDetailsUiState> = combine(
        flow = isLoading,
        flow2 = currentProcessIdentity,
        flow3 = observePinnedProcessesUseCase()
    ) { isProcessLoading, processIdentity, pinnedProcessIdentities ->

        ProcessDetailsUiState(
            isLoading = isProcessLoading,
            isPinned = processIdentity != null && processIdentity in pinnedProcessIdentities
        )

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000),
        initialValue = ProcessDetailsUiState()
    )

    /**
     * 同步当前进程的详情、加载状态及置顶状态。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
     */
    suspend fun syncProcessInfo(
        processInfo: ProcessInfo
    ): ProcessDetails? {

        isLoading.value = true
        currentProcessIdentity.value = processInfo.processIdentity

        val processDetails = findProcessDetails(
            processInfo = processInfo
        )
        isLoading.value = false

        return processDetails

    }

    /**
     * 读取进程详情；无法读取时返回 null，不触发错误弹窗。
     *
     * @since 2026-12-06
     * @lastModified 2026-12-12
     */
    suspend fun findProcessDetails(
        processInfo: ProcessInfo
    ): ProcessDetails? {

        _processError.value = null

        return findProcessDetailsUseCase(
            processInfo = processInfo
        ).getOrElse { null }

    }

    /**
     * 结束指定进程，失败时交由页面的错误弹窗展示。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
     */
    suspend fun killProcess(
        progressPid: Int
    ): Boolean {

        _processError.value = null

        abortProcessUseCase(progressPid = progressPid)
            .getOrElse { processError ->

                _processError.value = processError
                return false

            }

        return true

    }

    /**
     * 同步进程的置顶状态，失败时交由页面的错误弹窗展示。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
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
