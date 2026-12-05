@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.VerticalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme
import com.baidaidai.rootless_store.ui.theme.getListItemColors

/**
 * 展示 Assistant 的能力、限制和当前模型运行方式。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Composable
fun AssistantSetupSummaryPage() {

    val assistantSetupListItemColors = getListItemColors()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        VerticalSpacer(height = 24.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size = 112.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                )
        ) {

            Icon(
                painter = painterResource(id = R.drawable.material_symbols_info_i),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size = 48.dp)
            )

        }
        VerticalSpacer(height = 24.dp)
        Text(
            text = stringResource(R.string.assistant_setup_summary_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        VerticalSpacer(height = 12.dp)
        Text(
            text = stringResource(R.string.assistant_setup_summary_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        VerticalSpacer(height = 24.dp)
        ListItem(
            colors = assistantSetupListItemColors,
            headlineContent = {

                Text(
                    text = stringResource(R.string.assistant_setup_summary_generate_title)
                )

            },
            supportingContent = {

                Text(
                    text = stringResource(R.string.assistant_setup_summary_generate_description)
                )

            },
            leadingContent = {
                Icon(
                    painter = painterResource(id = R.drawable.terminal_24px),
                    contentDescription = null
                )
            },
            modifier = Modifier.clip(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 4.dp
                )
            )
        )
        VerticalSpacer(height = 2.dp)
        ListItem(
            colors = assistantSetupListItemColors,
            headlineContent = {

                Text(
                    text = stringResource(R.string.assistant_setup_summary_accuracy_title)
                )

            },
            supportingContent = {

                Text(
                    text = stringResource(R.string.assistant_setup_summary_accuracy_description)
                )

            },
            leadingContent = {
                Icon(
                    painter = painterResource(id = R.drawable.material_symbols_info_i),
                    contentDescription = null
                )
            },
            modifier = Modifier.clip(shape = RoundedCornerShape(size = 4.dp))
        )
        VerticalSpacer(height = 2.dp)
        ListItem(
            colors = assistantSetupListItemColors,
            headlineContent = {

                Text(
                    text = stringResource(R.string.assistant_setup_summary_local_title)
                )

            },
            supportingContent = {

                Text(
                    text = stringResource(R.string.assistant_setup_summary_local_description)
                )

            },
            leadingContent = {
                Icon(
                    painter = painterResource(id = R.drawable.material_symbols_cloud_lock),
                    contentDescription = null
                )
            },
            modifier = Modifier.clip(
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 4.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                )
            )
        )
    }

}

/**
 * 预览能力说明页面的浅色与深色主题。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupSummaryPagePreview() {

    RootlessStoreTheme {

        AssistantSetupSummaryPage()

    }

}
