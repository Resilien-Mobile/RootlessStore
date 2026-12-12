package com.baidaidai.rootless_store.ui.model

import androidx.lifecycle.ViewModel
import com.baidaidai.rootless_store.application.process.AbortProcessUseCase
import com.baidaidai.rootless_store.application.process.FindProcessDetailsUseCase
import com.baidaidai.rootless_store.application.process.ObservePinnedProcessesUseCase
import com.baidaidai.rootless_store.application.process.SyncProcessPinUseCase
import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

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

    private val _processDetailsUiState = MutableStateFlow(ProcessDetailsUiState())
    val processDetailsUiState = _processDetailsUiState.asStateFlow()

    /**
     * 同步当前进程的详情、加载状态及置顶状态。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
     */
    suspend fun findProcessDetails(
        processInfo: ProcessInfo
    ): ProcessDetails? {

        _processError.value = null

        _processDetailsUiState.update { processDetailsUiState ->
            processDetailsUiState.copy(
                isLoading = true,
            )
        }

        val processDetails = findProcessDetailsUseCase(
            processInfo = processInfo
        ).getOrElse { processError ->

            _processError.value = processError
            null

        }
        val isPinned = isProcessPined(
            processInfo = processInfo
        )

        _processDetailsUiState.update { processDetailsUiState ->
            processDetailsUiState.copy(
                isLoading = false,
                isPinned = isPinned
            )
        }

        return processDetails

    }

    /**
     * 根据进程命令行判断当前进程是否已置顶。
     *
     * @since 2026-12-12
     * @lastModified 2026-12-12
     */
    private suspend fun isProcessPined(
        processInfo: ProcessInfo
    ): Boolean {

        val processCmdLine = processInfo.processCmdLine
        if (processCmdLine.isNullOrBlank()) {
            return false
        }

        val pinnedProcessIdentities = observePinnedProcessesUseCase().first()
        return processCmdLine in pinnedProcessIdentities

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
        val processCmdLine = processInfo.processCmdLine

        if (processCmdLine.isNullOrBlank()) {

            _processError.value = ProcessError(
                errorMessage = "Cannot pin process",
                errorCompanion = "This process has no stable name to save."
            )
            return

        }

        syncProcessPinUseCase(
            processCmdLine = processCmdLine,
            isPinned = isPinned
        ).onOk {

            _processDetailsUiState.update { processDetailsUiState ->

                processDetailsUiState.copy(
                    isPinned = isPinned
                )

            }

        }.onErr { processError ->

            _processError.value = processError

        }

    }

    fun clearProcessError() {

        _processError.value = null

    }

}
