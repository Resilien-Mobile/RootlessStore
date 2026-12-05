package com.baidaidai.rootless_store.ui.model

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.baidaidai.rootless_store.ui.R

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.assistant.ImportAssistantModelUseCase
import com.baidaidai.rootless_store.application.assistant.SetAssistantSetupCompletedUseCase
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 保存模型导入、格式检查和引导完成过程中的界面状态。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
data class AssistantSetupUiState(
    val isImportingModel: Boolean = false,
    val isModelReady: Boolean = false,
    val isModelImportFailed: Boolean = false,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false
)

/**
 * 协调 Assistant 模型导入与引导完成状态，并发送错误事件。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@HiltViewModel
class AssistantSetupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val importAssistantModelUseCase: ImportAssistantModelUseCase,
    private val setAssistantSetupCompletedUseCase: SetAssistantSetupCompletedUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssistantSetupUiState())
    val uiState = _uiState.asStateFlow()

    private val _assistantSetupError = MutableSharedFlow<AssistantError>()
    val assistantSetupError = _assistantSetupError.asSharedFlow()

    /**
     * 导入并检查用户选择的模型文件格式，更新界面状态；失败时发送错误事件。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    fun importModel(uri: Uri) {

        if (_uiState.value.isImportingModel) return

        _uiState.update { state ->
            state.copy(
                isImportingModel = true,
                isModelReady = false,
                isModelImportFailed = false
            )
        }

        viewModelScope.launch {
            importAssistantModelUseCase(uri = uri)
                .onOk {
                    _uiState.update { state ->
                        state.copy(isImportingModel = false, isModelReady = true)
                    }
                }
                .onErr { error ->
                    _uiState.update { state ->
                        state.copy(
                            isImportingModel = false,
                            isModelImportFailed = true
                        )
                    }
                    _assistantSetupError.emit(value = error)
                }
        }

    }

    /**
     * 在模型格式检查通过后保存引导完成状态；保存失败时发送错误事件。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    fun completeSetup() {

        if (!_uiState.value.isModelReady || _uiState.value.isSaving) return

        _uiState.update { state -> state.copy(isSaving = true) }

        viewModelScope.launch {
            runCatching {
                setAssistantSetupCompletedUseCase()
            }.onSuccess {
                _uiState.update { state -> state.copy(isSaving = false, isCompleted = true) }
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(isSaving = false)
                }
                _assistantSetupError.emit(
                    value = AssistantError(
                        errorMessage = context.getString(R.string.assistant_setup_error_save_title),
                        errorCause = error.stackTraceToString(),
                        errorCompanion = context.getString(R.string.assistant_setup_error_save_description)
                    )
                )
            }
        }

    }

}
