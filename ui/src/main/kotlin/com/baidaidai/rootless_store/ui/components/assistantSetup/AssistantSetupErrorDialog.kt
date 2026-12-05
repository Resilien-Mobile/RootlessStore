@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.ui.components.common.ExpressiveDialog
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示 Assistant 引导错误及其详细信息，并通过回调关闭弹窗。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-04
 */
@Composable
fun AssistantSetupErrorDialog(
    assistantError: AssistantError,
    onDismiss: () -> Unit
) {

    ExpressiveDialog(
        onDismissRequest = onDismiss,
        title = {

            Text(
                text = assistantError.errorMessage
            )

        },
        confirmButton = {

            TextButton(
                onClick = onDismiss
            ) {

                Text(
                    text = stringResource(R.string.assistant_setup_error_confirm)
                )

            }

        },
        content = {

            AssistantSetupErrorDialogContent(
                assistantError = assistantError
            )

        }
    )

}
