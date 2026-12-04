@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.VerticalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示 Assistant 引导的欢迎页面。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Composable
fun AssistantSetupWelcomePage() {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.apple_intelligence),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(size = 80.dp)
        )
        VerticalSpacer(height = 32.dp)
        Text(
            text = "欢迎迎接你的智能助理",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        VerticalSpacer(height = 16.dp)
        Text(
            text = "将你的想法转换成 Shell 命令，在执行前由你确认。",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }

}

/**
 * 预览欢迎页面的浅色与深色主题。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupWelcomePagePreview() {
    RootlessStoreTheme { AssistantSetupWelcomePage() }
}
