@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 根据传入状态展示引导操作按钮，并通过回调处理点击。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Composable
fun AssistantSetupBottomBar(
    buttonText: String,
    isButtonEnabled: Boolean,
    isSaving: Boolean,
    onClick: () -> Unit
) {

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {

        Button(
            onClick = onClick,
            enabled = isButtonEnabled,
            modifier = Modifier
                .widthIn(max = 608.dp)
                .fillMaxWidth()
                .padding(
                    horizontal = 24.dp,
                    vertical = 16.dp
                )
                .heightIn(min = 56.dp)
        ) {

            if (isSaving) {

                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(size = 20.dp)
                )

            } else {

                Text(
                    text = buttonText
                )

            }

        }

    }

}

/**
 * 预览引导底部操作栏的浅色与深色主题。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupBottomBarPreview() {

    RootlessStoreTheme {

        AssistantSetupBottomBar(
            buttonText = stringResource(R.string.assistant_setup_bottom_bar_continue),
            isButtonEnabled = true,
            isSaving = false,
            onClick = {}
        )

    }

}
