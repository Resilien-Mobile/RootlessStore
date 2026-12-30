package com.baidaidai.rootless_store.ui.model

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.assistant.FindAssistantModelFileUseCase
import com.baidaidai.rootless_store.application.assistant.GetAssistantSetupCompletedUseCase
import com.baidaidai.rootless_store.application.assistant.InitializeAssistantEngineUseCase
import com.baidaidai.rootless_store.application.assistant.ObserveAssistantEngineStatusUseCase
import com.baidaidai.rootless_store.application.assistant.ResolveMaskedResponseUseCase
import com.baidaidai.rootless_store.application.shell.ExecuteShellCommandUseCase
import com.baidaidai.rootless_store.application.shell.GetRootShellAvailabilityUseCase
import com.baidaidai.rootless_store.application.shell.ObserveAdbShellAvailabilityUseCase
import com.baidaidai.rootless_store.application.shell.ObserveShellContextPreferencesUseCase
import com.baidaidai.rootless_store.application.shell.ObserveShellOutputUseCase
import com.baidaidai.rootless_store.application.shell.SetShellDirectoryJumpEnabledUseCase
import com.baidaidai.rootless_store.application.shell.SwitchShellEnvironmentUseCase
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.domain.assistant.model.AssistantEngineStatus
import com.baidaidai.rootless_store.domain.assistant.model.AssistantJudgeStatus
import com.baidaidai.rootless_store.domain.assistant.model.AssistantResponse
import com.baidaidai.rootless_store.domain.execution.model.ExecutionResultTag
import com.baidaidai.rootless_store.domain.shell.model.ShellEnvironment
import com.baidaidai.rootless_store.domain.shell.model.ShellResult
import com.baidaidai.rootless_store.ui.R
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RootlessStoreShellScreenUiState(
    val shellEnvironment: ShellEnvironment = ShellEnvironment.AppShell,
    val isEngineBoardVisible: Boolean = false,
    val isTextFieldEnabled: Boolean = true,
    val isAssistantEngineReloading: Boolean = false,
    val isAssistantEngineReloadSuccessful: Boolean = false,
    val isAssistantModelFileChecking: Boolean = false,
    val isAssistantModelFileAvailable: Boolean = false
)

@HiltViewModel
class RootlessStoreShellScreenViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val executeShellCommandUseCase: ExecuteShellCommandUseCase,
    private val observeShellOutputUseCase: ObserveShellOutputUseCase,
    private val switchShellEnvironmentUseCase: SwitchShellEnvironmentUseCase,
    private val getRootShellAvailabilityUseCase: GetRootShellAvailabilityUseCase,
    private val observeAdbShellAvailabilityUseCase: ObserveAdbShellAvailabilityUseCase,
    private val observeShellContextPreferencesUseCase: ObserveShellContextPreferencesUseCase,
    private val setShellDirectoryJumpEnabledUseCase: SetShellDirectoryJumpEnabledUseCase,
    private val resolveMaskedResponseUseCase: ResolveMaskedResponseUseCase,
    private val initializeAssistantEngineUseCase: InitializeAssistantEngineUseCase,
    private val observeAssistantEngineStatusUseCase: ObserveAssistantEngineStatusUseCase,
    private val findAssistantModelFileUseCase: FindAssistantModelFileUseCase,
    private val getAssistantSetupCompletedUseCase: GetAssistantSetupCompletedUseCase
) : ViewModel(){

    // 当前环境的输出订阅和命令提交共用此作用域，切换环境时可一并取消。
    private val coroutineScope = CoroutineScope(
        context = viewModelScope.coroutineContext + SupervisorJob(
            parent = viewModelScope.coroutineContext.job
        )
    )

    private val _shellOutputs = MutableStateFlow<List<ShellResult>>(
        value = emptyList()
    )
    private val _isRootShellAvailable = MutableStateFlow(getRootShellAvailabilityUseCase())
    private val _resolvedMaskedCommand = MutableSharedFlow<String>()
    private val _shellError = MutableSharedFlow<AssistantError?>()
    private val _shellScreenUiState = MutableStateFlow(RootlessStoreShellScreenUiState())
    val shellContextPreferences = observeShellContextPreferencesUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = observeShellContextPreferencesUseCase.defaultPreferences
        )

    val shellOutputs = _shellOutputs.asStateFlow()

    val isRootShellAvailable = _isRootShellAvailable.asStateFlow()
    val isAdbShellAvailable = observeAdbShellAvailabilityUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )
    val assistantEngineStatus = observeAssistantEngineStatusUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AssistantEngineStatus.Released
        )
    val resolvedMaskedCommand = _resolvedMaskedCommand.asSharedFlow()
    val shellError = _shellError.asSharedFlow()
    val shellScreenUiState = _shellScreenUiState.asStateFlow()

    init {
        // 页面创建时先订阅默认环境，首次输入前就能接收消息。
        observeShellOutput(
            shellEnvironment = _shellScreenUiState.value.shellEnvironment
        )
    }

    suspend fun getAssistantSetupCompleted(): Boolean {

        return getAssistantSetupCompletedUseCase()

    }

    fun onAssistantSetupError(error: Throwable) {

        viewModelScope.launch {
            _shellError.emit(
                value = AssistantError(
                    errorMessage = context.getString(R.string.shell_screen_assistant_error_open_title),
                    errorCause = error.stackTraceToString(),
                    errorCompanion = context.getString(R.string.shell_screen_assistant_error_open_description)
                )
            )
        }

    }

    /**
     * 切换执行环境时取消旧订阅，由适配器结束旧进程，清屏后订阅新环境。
     * 重复选择当前环境会保留正在运行的命令、工作目录和历史。
     *
     * @param shellEnvironment 选中的执行身份。
     * @lastModified 2026-12-28
     */
    fun selectShellEnvironment(
        shellEnvironment: ShellEnvironment
    ) {

        // 操作 1：仅在身份发生变化时取消旧订阅和未完成的提交。
        if (_shellScreenUiState.value.shellEnvironment == shellEnvironment) {
            return
        }
        coroutineScope.coroutineContext.cancelChildren()

        // 操作 2：通知底层切换适配器，随后清屏一次并展示新环境。
        switchShellEnvironmentUseCase(
            shellEnvironment = shellEnvironment
        )
        resetShellOutput()
        _shellScreenUiState.update { state ->
            state.copy(
                shellEnvironment = shellEnvironment
            )
        }

        // 操作 3：为新环境建立一次订阅，后续提交都沿用它。
        observeShellOutput(
            shellEnvironment = shellEnvironment
        )

    }

    /**
     * 持续接收当前环境的输出和错误。订阅随环境切换或页面模型销毁而取消。
     *
     * @param shellEnvironment 要订阅的执行环境。
     * @lastModified 2026-12-28
     */
    private fun observeShellOutput(
        shellEnvironment: ShellEnvironment
    ) {

        // 热流不重放历史，立即进入 collect，确保第一条命令写入前已完成订阅。
        coroutineScope.launch(
            start = CoroutineStart.UNDISPATCHED
        ) {
            observeShellOutputUseCase(
                shellEnvironment = shellEnvironment
            ).collect { result ->
                appendShellOutput(
                    result = result
                )
            }
        }

    }

    /**
     * 为命令回显和进程消息追加一条历史，保留空行与重复行，超出上限时移除最早的记录。
     *
     * @param result 本次要显示的单条记录。
     * @lastModified 2026-12-28
     */
    private fun appendShellOutput(
        result: ShellResult
    ) {

        _shellOutputs.update { history ->
            (history + result).takeLast(
                n = MAX_HISTORY_ENTRIES
            )
        }

    }

    /**
     * 回显本次输入并提交原始命令。进程消息由当前环境的订阅独立接收。
     *
     * @param shellCommand 用户点击运行时的原始文本，保留多行内容。
     * @param shellEnvironment 用户点击运行时选中的执行环境。
     * @lastModified 2026-12-28
     */
    fun executeCommand(
        shellCommand: String,
        shellEnvironment: ShellEnvironment
    ) {

        // 操作 1：忽略切换环境后旧界面传来的点击，避免再次启动刚刚结束的进程。
        if (_shellScreenUiState.value.shellEnvironment != shellEnvironment) {
            return
        }

        // 操作 2：每次提交只回显一次。提示符仅用于显示，传给进程的命令保持原样。
        val command = when (shellEnvironment) {
            ShellEnvironment.AppShell, ShellEnvironment.AdbShell -> {
                "~ $shellCommand"
            }

            ShellEnvironment.RootShell -> {
                "# $shellCommand"
            }
        }
        appendShellOutput(
            result = ShellResult(
                resultTag = ExecutionResultTag.Normal,
                command = command,
                output = ""
            )
        )

        // 操作 3：提交命令后结束本次任务，已有订阅继续接收输出。
        coroutineScope.launch {
            executeShellCommandUseCase(
                shellCommand = shellCommand,
                shellEnvironment = shellEnvironment
            )
        }

    }

    fun resolveMaskedCommand(prompt: String) {

        if (!_shellScreenUiState.value.isTextFieldEnabled) {
            return
        }

        viewModelScope.launch {
            _shellScreenUiState.update { uiState ->
                uiState.copy(isTextFieldEnabled = false)
            }

            resolveMaskedResponseUseCase(prompt = prompt)
                .onOk { assistantResponse ->
                    onAssistantResponse(assistantResponse = assistantResponse)
                }
                .onErr { assistantError ->
                    Log.d("ShellScreenViewModel", assistantError.errorMessage)
                    onAssistantError(assistantError = assistantError)
                }

            _shellScreenUiState.update { uiState ->
                uiState.copy(isTextFieldEnabled = true)
            }
        }
    }

    private suspend fun onAssistantResponse(
        assistantResponse: AssistantResponse
    ) {

        val shellCode = assistantResponse.shellCode

        when {
            assistantResponse.status == AssistantJudgeStatus.illegal -> {
                onAssistantError(
                    assistantError = AssistantError(
                        errorMessage = context.getString(
                            R.string.shell_screen_assistant_error_command_rejected_title
                        ),
                        errorCompanion = context.getString(
                            R.string.shell_screen_assistant_error_command_rejected_description
                        )
                    )
                )
            }
            shellCode == null -> {
                onAssistantError(
                    assistantError = AssistantError(
                        errorMessage = context.getString(
                            R.string.shell_screen_assistant_error_no_command_title
                        ),
                        errorCompanion = context.getString(
                            R.string.shell_screen_assistant_error_no_command_description
                        )
                    )
                )
            }
            else -> {
                _resolvedMaskedCommand.emit(value = shellCode)
            }
        }

    }

    private suspend fun onAssistantError(
        assistantError: AssistantError
    ) {

        _resolvedMaskedCommand.emit(value = "")
        _shellError.emit(value = assistantError)

    }

    /**
     * 清空当前页面的输出记录。单独点击清屏时，运行中的命令仍可继续输出。
     *
     * @lastModified 2026-12-28
     */
    fun resetShellOutput(
    ) {

        _shellOutputs.value = emptyList()

    }

    fun switchEngineBoardState() {
        _shellScreenUiState.update { uiState ->
            uiState.copy(isEngineBoardVisible = !uiState.isEngineBoardVisible)
        }
    }

    fun initializeAssistantEngine() {


        if (_shellScreenUiState.value.isAssistantEngineReloading) {
            return
        }
        _shellScreenUiState.update { uiState ->
            uiState.copy(
                isAssistantEngineReloading = true,
                isAssistantEngineReloadSuccessful = false
            )
        }

        viewModelScope.launch {

            initializeAssistantEngineUseCase()
                .onOk {
                    _shellScreenUiState.update { uiState ->
                        uiState.copy(
                            isAssistantEngineReloadSuccessful = true,
                            isAssistantEngineReloading = false
                        )
                    }
                }
                .onErr { assistantError ->
                    _shellScreenUiState.update { uiState ->
                        uiState.copy(isAssistantEngineReloading = false)
                    }

                    _shellError.emit(value = assistantError)
                }

        }
    }

    fun findAssistantModelFile() {

        if (_shellScreenUiState.value.isAssistantModelFileChecking) {
            return
        }
        _shellScreenUiState.update { uiState ->
            uiState.copy(
                isAssistantModelFileChecking = true,
                isAssistantModelFileAvailable = false
            )
        }

        viewModelScope.launch {

            val assistantModelFile = findAssistantModelFileUseCase()

            _shellScreenUiState.update { uiState ->
                uiState.copy(
                    isAssistantModelFileAvailable = assistantModelFile != null,
                    isAssistantModelFileChecking = false
                )
            }

            if (assistantModelFile == null) {
                _shellError.emit(
                    value = AssistantError(
                        errorMessage = context.getString(
                            R.string.shell_screen_assistant_error_model_file_not_found_title
                        ),
                        errorCompanion = context.getString(
                            R.string.shell_screen_assistant_error_model_file_not_found_description
                        )
                    )
                )

                _shellScreenUiState.update { uiState ->
                    uiState.copy(
                        isAssistantModelFileChecking = false
                    )
                }
            }
        }
    }

    fun setDirectoryJumpEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            setShellDirectoryJumpEnabledUseCase(isEnabled)
        }
    }

    private companion object {
        const val MAX_HISTORY_ENTRIES = 2000
    }

}
