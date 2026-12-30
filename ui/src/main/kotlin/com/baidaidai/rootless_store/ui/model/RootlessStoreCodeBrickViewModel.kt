package com.baidaidai.rootless_store.ui.model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.codebrick.AddCodeBrickUseCase
import com.baidaidai.rootless_store.application.codebrick.AddCodeBrickFromClipboardUseCase
import com.baidaidai.rootless_store.application.plugin.InstallPluginUseCase
import com.baidaidai.rootless_store.application.codebrick.DeleteCodeBrickUseCase
import com.baidaidai.rootless_store.application.codebrick.ExecuteCodeBrickUseCase
import com.baidaidai.rootless_store.application.codebrick.ObserveCodeBricksUseCase
import com.baidaidai.rootless_store.application.codebrick.PostCodeBrickTokenUseCase
import com.baidaidai.rootless_store.application.codebrick.UpdateCodeBrickUseCase
import com.baidaidai.rootless_store.domain.codebrick.error.CodeBrickError
import com.baidaidai.rootless_store.domain.codebrick.model.CodeBrickConfig
import com.baidaidai.rootless_store.domain.plugin.model.PluginRunModel
import com.baidaidai.rootless_store.domain.status.model.ExecutionContext
import com.github.michaelbull.result.onErr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CodeBrickScreenUiState(
    val isCodeBrickEditorVisible: Boolean = false,
    val isExecutionResultVisible: Boolean = false,
    val isCodeBrickSettingsVisible: Boolean = false,
    val isCreationMenuExpanded: Boolean = false,
    val executionOutputLines: List<String> = emptyList(),
    val selectedCodeBrick: CodeBrickConfig = CodeBrickConfig(unixTimestamp = 1L,"", ExecutionContext.LIMITED,"")
)

@HiltViewModel
class RootlessStoreCodeBrickViewModel @Inject constructor(
    private val addCodeBrickUseCase: AddCodeBrickUseCase,
    private val observeCodeBricksUseCase: ObserveCodeBricksUseCase,
    private val executeCodeBrickUseCase: ExecuteCodeBrickUseCase,
    private val deleteCodeBrickUseCase: DeleteCodeBrickUseCase,
    private val updateCodeBrickUseCase: UpdateCodeBrickUseCase,
    private val addCodeBrickFromClipboardUseCase: AddCodeBrickFromClipboardUseCase,
    private val installPluginUseCase: InstallPluginUseCase,
    private val postCodeBrickTokenUseCase: PostCodeBrickTokenUseCase
): ViewModel() {

    private val _codeBrickScreenUiState = MutableStateFlow(CodeBrickScreenUiState())
    val codeBrickScreenUiState = _codeBrickScreenUiState.asStateFlow()

    private val _codeBrickError = MutableSharedFlow<CodeBrickError?>()
    val codeBrickError = _codeBrickError.asSharedFlow()

    val codeBricks = observeCodeBricksUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(1000),
            initialValue = emptyList()
        )

    fun setCodeBrickEditorVisible(
        isVisible: Boolean = false
    ){
        _codeBrickScreenUiState.update {
            it.copy(
                isCodeBrickEditorVisible = isVisible
            )
        }
    }
    fun showCodeBrickSettings(
        codeBrickConfig: CodeBrickConfig
    ){
        _codeBrickScreenUiState.update {
            it.copy(
                isCodeBrickSettingsVisible = true,
                selectedCodeBrick = codeBrickConfig
            )
        }
    }
    fun hideCodeBrickSettings(){
        _codeBrickScreenUiState.update {
            it.copy(
                isCodeBrickSettingsVisible = false,
            )
        }
    }
    fun setExecutionResultVisible(
        isVisible: Boolean = false
    ){
        _codeBrickScreenUiState.update {
            it.copy(
                isExecutionResultVisible = isVisible
            )
        }
    }
    fun setCreationMenuExpanded(
        isExpanded: Boolean = false
    ){
        _codeBrickScreenUiState.update {
            it.copy(
                isCreationMenuExpanded = isExpanded
            )
        }
    }

    /**
     * 按所选运行模式提交代码砖，并通过页面现有的错误提示展示安装失败。
     *
     * @param codeBrickConfig 要转换为插件的代码砖配置。
     * @param pluginRunModel 用户选中的插件运行模式。
     * @lastModified 2026-12-24
     */
    fun installPluginFromCodeBrick(
        codeBrickConfig: CodeBrickConfig,
        pluginRunModel: PluginRunModel = PluginRunModel.OneTime
    ){
        viewModelScope.launch {
            // 操作 1：根据用户选择提交单次运行插件或常驻插件。
            val installationResult = installPluginUseCase(
                codeBrickConfig = codeBrickConfig,
                runModel = pluginRunModel
            )

            // 操作 2：把安装错误交给代码砖页面的现有错误弹窗。
            installationResult.onErr { pluginError ->
                _codeBrickError.emit(
                    value = CodeBrickError(
                        errorMessage = pluginError.errorMessage,
                        errorCause = pluginError.errorCause.orEmpty(),
                        errorCompanion = pluginError.errorCompanion
                    )
                )
            }
        }
    }

    // CUDE

    // Create
    fun addCodeBrick(
        codeBrickTitle: String,
        codeBrickContent: String,
        codeBrickContext: ExecutionContext,
        boundTileIndex: Int?
    ){
        viewModelScope.launch {
            addCodeBrickUseCase(codeBrickTitle,codeBrickContent,codeBrickContext,boundTileIndex)
        }
    }

    fun addCodeBrickFromClipboard(){
        viewModelScope.launch {
            addCodeBrickFromClipboardUseCase()
                .onErr {
                    _codeBrickError.emit(it)
                }
        }
    }

    fun postCodeBrickToken(
        codeBrickConfig: CodeBrickConfig
    ) {
        viewModelScope.launch {
            postCodeBrickTokenUseCase(codeBrickConfig)
                .onErr {
                    _codeBrickError.emit(it)
                }
        }
    }

    // Update
    fun updateCodeBrick(
        codeBrickTitle: String,
        codeBrickContent: String,
        codeBrickContext: ExecutionContext,
        boundTileIndex: Int?,
        oldCodeBrickConfig: CodeBrickConfig
    ){
        viewModelScope.launch {
            updateCodeBrickUseCase(
                codeBrickTitle = codeBrickTitle,
                codeBrickContent = codeBrickContent,
                codeBrickContext = codeBrickContext,
                boundTileIndex = boundTileIndex,
                oldCodeBrickConfig = oldCodeBrickConfig
            )
        }
    }

    // Delete
    fun deleteCodeBrick(
        codeBrickConfig: CodeBrickConfig
    ){
        viewModelScope.launch {
            deleteCodeBrickUseCase(codeBrickConfig)
        }
    }

    // Execute
    fun executeCodeBrick(
        codeBrickConfig: CodeBrickConfig
    ){
        viewModelScope.launch {
            Log.d("CodeBrickExecution", codeBrickScreenUiState.value.executionOutputLines.toString())

            // Clean Up
            _codeBrickScreenUiState.update { codeBrickScreenUiState ->
                // Clean the cache
                val clearedUiState = codeBrickScreenUiState.copy(
                    executionOutputLines = emptyList()
                )
                // Fill the Void Content
                clearedUiState.copy(
                    executionOutputLines = clearedUiState.executionOutputLines + "Void"
                )
            }

            setExecutionResultVisible(true)

            executeCodeBrickUseCase(codeBrickConfig).collect { shellResult ->
                _codeBrickScreenUiState.update { codeBrickScreenUiState ->

                    // Clean the Void-Chars cache
                    val clearedUiState = codeBrickScreenUiState.copy(
                        executionOutputLines = codeBrickScreenUiState.executionOutputLines - "Void"
                    )

                    // Add results
                    clearedUiState.copy(
                        executionOutputLines = clearedUiState.executionOutputLines + shellResult.output
                    )
                }
            }

        }
    }
}
