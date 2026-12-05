@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示引导步骤，并通过回调处理返回操作。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Composable
fun AssistantSetupTopBar(
    stepText: String,
    onBack: () -> Unit
) {

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .widthIn(max = 608.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {

            IconButton(
                onClick = onBack
            ) {

                Icon(
                    painter = painterResource(id = R.drawable.material_symbols_arrow_back),
                    contentDescription = stringResource(R.string.assistant_setup_top_bar_back_description)
                )

            }

            Text(
                text = stepText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp)
            )

        }

    }

}

/**
 * 预览引导顶部栏的浅色与深色主题。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupTopBarPreview() {

    RootlessStoreTheme {

        AssistantSetupTopBar(
            stepText = "1 / 3",
            onBack = {}
        )

    }

}
