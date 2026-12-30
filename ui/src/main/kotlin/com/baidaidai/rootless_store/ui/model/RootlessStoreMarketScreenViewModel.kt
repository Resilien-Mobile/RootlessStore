package com.baidaidai.rootless_store.ui.model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.baidaidai.rootless_store.domain.market.error.MarketError
import com.baidaidai.rootless_store.application.market.FetchMarketManifestsUseCase
import com.baidaidai.rootless_store.domain.plugin.manifest.PluginManifest
import com.baidaidai.rootless_store.domain.environment.manifest.EnvironmentManifest
import com.baidaidai.rootless_store.application.environment.InstallEnvironmentFromMarketUseCase
import com.baidaidai.rootless_store.application.plugin.InstallPluginUseCase
import com.baidaidai.rootless_store.domain.market.model.MarketManifest
import com.baidaidai.rootless_store.domain.source.model.PluginSource
import com.github.michaelbull.result.onErr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootlessStoreMarketScreenViewModel @Inject constructor(
    private val fetchMarketManifestsUseCase: FetchMarketManifestsUseCase,
    private val installPluginUseCase: InstallPluginUseCase,
    private val installEnvironmentFromMarketUseCase: InstallEnvironmentFromMarketUseCase
): ViewModel() {

    private val _pluginSourceEndpoint = MutableStateFlow<String?>(null)

    // Market errors
    private val _marketError = MutableSharedFlow<MarketError?>()

    val marketError = _marketError.asSharedFlow()

    private val _currentPluginSource = MutableStateFlow<PluginSource?>(null)

    val currentPluginSource = _currentPluginSource.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val marketManifests = _pluginSourceEndpoint
        .filterNotNull()
        .flatMapLatest { pluginSourceEndpoint ->  // Use the latest value

            Log.d("RootlessStoreMarketScreenViewModel._pluginSourceEndpoint",pluginSourceEndpoint)

            fetchMarketManifestsUseCase(pluginSourceEndpoint){ error ->
                // Error Callback Lambda
                _marketError.emit(error)
            }

        }
        // cachedIn 一般放最后，缓存 PagingData 以及其上游变换结果
        .cachedIn(viewModelScope)

    fun setPluginSourceEndpoint(
        pluginSourceEndpoint: String
    ){
        _pluginSourceEndpoint.update { old ->
            if (pluginSourceEndpoint != old){
                Log.d("null2",pluginSourceEndpoint)
                pluginSourceEndpoint
            }else{
                old
            }
        }
    }

    fun selectPluginSource(
        pluginSource: PluginSource
    ){
        _currentPluginSource.update { old ->
            if(pluginSource != old) pluginSource else old
        }

    }

    /**
     * 提交用户从插件市场选中的安装项，并通过市场错误提示展示插件安装失败。
     *
     * @param marketManifest 选中的插件或环境清单。
     * @lastModified 2026-12-24
     */
    fun installMarketManifest(
        marketManifest: MarketManifest
    ){
        viewModelScope.launch {
            // 操作 1：根据市场清单类型选择插件安装或环境安装用例。
            when(marketManifest){
                is PluginManifest -> {
                    marketManifest.pluginUrl?.let { pluginUrl ->
                        installPluginUseCase(
                            pluginUrl = pluginUrl,
                            pluginManifest = marketManifest
                        ).onErr { pluginError ->
                            // 操作 2：将插件安装错误交给市场页面现有的提示流程。
                            _marketError.emit(
                                value = MarketError(
                                    errorMessage = pluginError.errorMessage,
                                    errorCause = pluginError.errorCause.orEmpty(),
                                    errorCompanion = pluginError.errorCompanion
                                )
                            )
                        }
                    }
                }
                is EnvironmentManifest -> {
                    marketManifest.environmentUrl?.let { environmentUrl ->
                        installEnvironmentFromMarketUseCase(
                            environmentUrl = environmentUrl,
                            environmentManifest = marketManifest
                        )
                    }
                }
                else -> Unit
            }
        }
    }

}
