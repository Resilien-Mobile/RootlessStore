package com.baidaidai.rootless_store.ui.model

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baidaidai.rootless_store.application.environment.ResolveEnvironmentShareUriUseCase
import com.baidaidai.rootless_store.application.install.InstallLocalPackageUseCase
import com.baidaidai.rootless_store.application.install.PrepareLocalPackageInstallUseCase
import com.baidaidai.rootless_store.application.install.CleanupPreparedLocalPackageUseCase
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.baidaidai.rootless_store.domain.environment.manifest.EnvironmentManifest
import com.baidaidai.rootless_store.domain.environment.model.EnvironmentStatus
import com.baidaidai.rootless_store.application.plugin.ObservePluginsUseCase
import com.baidaidai.rootless_store.application.plugin.AbortPluginProcessUseCase
import com.baidaidai.rootless_store.application.plugin.UninstallPluginUseCase
import com.baidaidai.rootless_store.application.plugin.ObservePluginStatusUseCase
import com.baidaidai.rootless_store.application.plugin.ObservePluginTotalCountUseCase
import com.baidaidai.rootless_store.application.environment.ObserveEnvironmentsUseCase
import com.baidaidai.rootless_store.application.environment.ObserveEnvironmentStatusUseCase
import com.baidaidai.rootless_store.application.environment.DisableEnvironmentUseCase
import com.baidaidai.rootless_store.application.environment.EnableEnvironmentUseCase
import com.baidaidai.rootless_store.application.environment.InstallEnvironmentUseCase
import com.baidaidai.rootless_store.application.plugin.DisablePluginUseCase
import com.baidaidai.rootless_store.application.plugin.EnablePluginUseCase
import com.baidaidai.rootless_store.application.environment.UninstallEnvironmentUseCase
import com.baidaidai.rootless_store.application.plugin.InstallPluginUseCase
import com.baidaidai.rootless_store.application.plugin.ResolvePluginShareUriUseCase
import com.baidaidai.rootless_store.application.plugin.ResolvePluginWebUiUriUseCase
import com.baidaidai.rootless_store.core.util.onFinally
import com.baidaidai.rootless_store.domain.install.model.LocalPackageType
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.plugin.model.PluginStatus
import com.baidaidai.rootless_store.ui.uistate.RootlessStorePluginScreenUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.github.michaelbull.result.onErr
import com.github.michaelbull.result.onOk
import javax.inject.Inject
import kotlin.collections.emptyList

@HiltViewModel
class RootlessStorePluginScreenViewModel @Inject constructor(
    private val observePluginsUseCase: ObservePluginsUseCase,
    private val observeEnvironmentsUseCase: ObserveEnvironmentsUseCase,
    private val observeEnvironmentStatusUseCase: ObserveEnvironmentStatusUseCase,
    private val observePluginStatusUseCase: ObservePluginStatusUseCase,
    private val installLocalPackageUseCase: InstallLocalPackageUseCase,
    private val installPluginUseCase: InstallPluginUseCase,
    private val installEnvironmentUseCase: InstallEnvironmentUseCase,
    private val enablePluginUseCase: EnablePluginUseCase,
    private val disablePluginUseCase: DisablePluginUseCase,
    private val enableEnvironmentUseCase: EnableEnvironmentUseCase,
    private val disableEnvironmentUseCase: DisableEnvironmentUseCase,
    private val uninstallPluginUseCase: UninstallPluginUseCase,
    private val uninstallEnvironmentUseCase: UninstallEnvironmentUseCase,
    private val abortPluginProcessUseCase: AbortPluginProcessUseCase,
    private val resolvePluginShareUriUseCase: ResolvePluginShareUriUseCase,
    private val resolvePluginWebUiUriUseCase: ResolvePluginWebUiUriUseCase,
    private val resolveEnvironmentShareUriUseCase: ResolveEnvironmentShareUriUseCase,
    private val prepareLocalPackageInstallUseCase: PrepareLocalPackageInstallUseCase,
    private val cleanupPreparedLocalPackageUseCase: CleanupPreparedLocalPackageUseCase,
    observePluginTotalCountUseCase: ObservePluginTotalCountUseCase
): ViewModel() {

    private val _pluginScreenUiState = MutableStateFlow(RootlessStorePluginScreenUiState())

    private val _pluginError = MutableSharedFlow<PluginError?>()
    val pluginError = _pluginError.asSharedFlow()

    val plugins = observePluginsUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList<PluginManifest>()
    )

    val environments = observeEnvironmentsUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList<EnvironmentManifest>()
    )

    val pluginCount = observePluginTotalCountUseCase().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    val pluginScreenUiState = _pluginScreenUiState.asStateFlow()

    /**
     * 按 pluginId 单独观察某个插件的状态。
     * 卡片拿到 PluginManifest 后，通过本方法订阅自己的 PluginStatus，避免对齐两条 List 流。
     */
    fun observePluginStatus(pluginId: String): Flow<PluginStatus?> =
        observePluginStatusUseCase(pluginId)

    /**
     * 按 environmentId 单独观察某个环境的状态。
     */
    fun observeEnvironmentStatus(environmentId: String): Flow<EnvironmentStatus?> =
        observeEnvironmentStatusUseCase(environmentId)

    /**
     * 准备文件选择器返回的安装包，按签名信息决定是否等待用户确认。
     *
     * @param packageUri 文件选择器返回的 Android URI。
     * @lastModified 2026-12-24
     */
    fun prepareLocalPackageInstall(
        packageUri: Uri
    ){

        clearLocalPackageInstallConfirmation()
        viewModelScope.launch {

            // 操作 1：传递来源 URI，由准备流程生成可供安装的本地文件。
            prepareLocalPackageInstallUseCase(
                packageUri = packageUri.toString()
            )
                .onOk { preparedPackage ->
                    // 操作 2：无签名包直接安装，签名包展示确认信息。
                    val signatureInfo = preparedPackage.signatureInfo
                    if (signatureInfo == null) {
                        installLocalPackage()
                        return@launch
                    }

                    _pluginScreenUiState.update { uiState ->
                        uiState.copy(
                            packageSignatureInfo = signatureInfo,
                            isLocalPackageConfirmationSheetVisible = true
                        )
                    }
                }
                .onErr { pluginError ->
                    _pluginError.emit(value = pluginError)
                }

        }

    }

    /**
     * 安装用户确认的签名包，展示失败结果，完成后清理准备目录。
     *
     * @lastModified 2026-12-25
     */
    fun confirmLocalPackageInstall(
    ){

        val packageSignatureInfo = _pluginScreenUiState.value.packageSignatureInfo ?: return
        clearLocalPackageInstallConfirmation()

        viewModelScope.launch {
            runCatching {

                // 操作 1：按已确认的业务类型选择安装入口，由用例从缓存取包。
                val installationResult = when (packageSignatureInfo.packageType) {
                    LocalPackageType.Plugin,
                    LocalPackageType.MagiskModule -> installPluginUseCase()
                    LocalPackageType.Environment -> installEnvironmentUseCase()
                }
                // 操作 2：消费安装结果。失败仍通过当前页面的错误提示展示。
                installationResult.onErr { error ->
                    _pluginError.emit(
                        value = error
                    )
                }

            }.onFinally {
                cleanupPreparedLocalPackageUseCase()  /* 释放本次安装包的准备目录 */
            }.onFailure { failure ->

                // 操作 4：将安装异常转换为页面使用的错误事件。
                _pluginError.emit(
                    value = PluginError(
                        errorMessage = "Can't install signed package",
                        errorCause = failure.stackTraceToString(),
                        errorCompanion = failure.message.orEmpty()
                    )
                )

            }
        }

    }

    fun dismissLocalPackageInstallConfirmation(
    ){
        clearLocalPackageInstallConfirmation()
        viewModelScope.launch {
            cleanupPreparedLocalPackageUseCase()
        }
    }

    /**
     * 安装无需确认的归档，完成后清理准备目录。
     *
     * 安装入口从准备目录中取得归一化的 ZIP 文件。
     */
    private fun installLocalPackage(
    ){

        viewModelScope.launch {
            installLocalPackageUseCase()
                .onErr { error ->
                    _pluginError.emit(
                        value = error
                    )
                }.onFinally {
                    cleanupPreparedLocalPackageUseCase()
                }
        }

    }

    private fun clearLocalPackageInstallConfirmation(
    ){
        _pluginScreenUiState.update { uiState ->
            uiState.copy(
                packageSignatureInfo = null,
                isLocalPackageConfirmationSheetVisible = false
            )
        }
    }

    fun uninstallPlugin(
        pluginManifest: PluginManifest
    ){
        viewModelScope.launch {
            uninstallPluginUseCase(pluginManifest)
                .onErr {
                    _pluginError.emit(it)
                }
        }
    }

    fun uninstallEnvironment(
        environmentManifest: EnvironmentManifest
    ){
        viewModelScope.launch {
            uninstallEnvironmentUseCase(environmentManifest)
        }
    }

    fun setPluginEnabled(
        pluginId: String,
        isEnabled: Boolean
    ){
        viewModelScope.launch {
            if (isEnabled) {
                enablePluginUseCase(pluginId)
            } else {
                disablePluginUseCase(pluginId)
            }
        }
    }

    fun setEnvironmentEnabled(
        environmentId: String,
        isEnabled: Boolean
    ){
        viewModelScope.launch {
            if (isEnabled) {
                enableEnvironmentUseCase(environmentId)
            } else {
                disableEnvironmentUseCase(environmentId)
            }
        }
    }

    fun resolvePluginShareUri(
        pluginManifest: PluginManifest
    ): Uri {
        val shareUri = resolvePluginShareUriUseCase(pluginManifest)
        return shareUri
    }

    fun resolvePluginWebUiUri(
        pluginManifest: PluginManifest
    ): String {
        val webUiUri = resolvePluginWebUiUriUseCase(pluginManifest)
        return webUiUri
    }

    fun resolveEnvironmentShareUri(
        environmentManifest: EnvironmentManifest
    ): Uri {
        val shareUri = resolveEnvironmentShareUriUseCase(environmentManifest)
        return shareUri
    }


}
