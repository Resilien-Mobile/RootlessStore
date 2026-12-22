package com.baidaidai.rootless_store.ui.model

import androidx.lifecycle.ViewModel
import com.baidaidai.rootless_store.application.process.AbortProcessUseCase
import com.baidaidai.rootless_store.application.process.FindProcessDetailsUseCase
import com.baidaidai.rootless_store.application.process.ObservePinnedProcessesUseCase
import com.baidaidai.rootless_store.application.process.SyncProcessPinUseCase
import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.github.michaelbull.result.getOrElse
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * 当前详情页的加载状态和星标状态。
 *
 * @property isLoading 是否正在按 PID 加载详情。
 * @property isPinned 加载完成的当前进程是否已设为星标。
 */
data class ProcessDetailsUiState(
    val isLoading: Boolean = true,
    val isPinned: Boolean = false
)

/** 为各自的详情页按需加载进程信息，并使用加载结果处理进程操作。 */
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
     * 进入页面后按 PID 加载详情，并使用本次查询到的命令行同步星标状态。
     *
     * @param processPid 当前详情页路由携带的 PID。
     * @return 当前进程详情；查询失败时返回 null，并更新页面错误状态。
     * @since 2026-12-12
     * @lastModified 2026-12-22
     */
    suspend fun findProcessDetails(
        processPid: Int
    ): ProcessDetails? {

        // 操作 1：清除上次错误，并将当前页面切换为加载状态。
        _processError.value = null

        _processDetailsUiState.update { processDetailsUiState ->
            processDetailsUiState.copy(
                isLoading = true,
            )
        }

        // 操作 2：按路由 PID 查询当前进程，查询失败时保存错误供页面展示。
        val processDetails = findProcessDetailsUseCase(
            processPid = processPid
        ).getOrElse { processError ->

            _processError.value = processError
            null

        }

        // 操作 3：根据加载后的命令行查询星标，不依赖列表中的 ProcessInfo。
        val isPinned = isProcessPinned(
            processCmdLine = processDetails?.processCmdLine
        )

        // 操作 4：结束加载并更新当前进程的星标状态。
        _processDetailsUiState.update { processDetailsUiState ->
            processDetailsUiState.copy(
                isLoading = false,
                isPinned = isPinned
            )
        }

        return processDetails

    }

    /**
     * 根据加载后的进程命令行判断当前进程是否已设为星标。
     *
     * @param processCmdLine 当前进程详情中的命令行。
     * @return 命令行存在且已保存到星标列表时返回 true。
     * @since 2026-12-12
     * @lastModified 2026-12-22
     */
    private suspend fun isProcessPinned(
        processCmdLine: String?
    ): Boolean {

        // 操作 1：命令行不可用时，没有可匹配的星标身份。
        if (processCmdLine.isNullOrBlank()) {
            return false
        }

        // 操作 2：读取已保存的星标命令行，判断当前进程是否匹配。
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
     * @param processDetails 当前页面按 PID 加载完成的进程详情。
     * @param isPinned 要保存的星标状态。
     * @since 2026-12-12
     * @lastModified 2026-12-22
     */
    suspend fun syncProcessPinned(
        processDetails: ProcessDetails,
        isPinned: Boolean
    ) {

        // 操作 1：从加载后的详情取得命令行，作为稳定的星标身份。
        _processError.value = null
        val processCmdLine = processDetails.processCmdLine

        // 操作 2：命令行不可用时展示错误，避免保存无效星标。
        if (processCmdLine.isNullOrBlank()) {

            _processError.value = ProcessError(
                errorMessage = "Cannot pin process",
                errorCompanion = "This process has no stable name to save."
            )
            return

        }

        // 操作 3：保存星标状态，成功后更新页面，失败时交给错误弹窗展示。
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
