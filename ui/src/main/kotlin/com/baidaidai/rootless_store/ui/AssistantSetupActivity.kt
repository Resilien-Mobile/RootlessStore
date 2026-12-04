package com.baidaidai.rootless_store.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.baidaidai.rootless_store.ui.layout.assistantSetup.AssistantSetupActivityLayout
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * 承载 Assistant 首次配置流程，并在流程结束时关闭当前 Activity。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@AndroidEntryPoint
class AssistantSetupActivity : ComponentActivity() {

    /**
     * 初始化 Activity 内容、主题和 Assistant 配置布局。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RootlessStoreTheme {
                AssistantSetupActivityLayout(
                    onFinish = this::finish
                )
            }
        }

    }

}
