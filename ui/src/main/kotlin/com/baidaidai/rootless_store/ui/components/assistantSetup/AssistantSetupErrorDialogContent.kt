@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示 Assistant 引导错误的说明和详细原因。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@Composable
fun AssistantSetupErrorDialogContent(
    assistantError: AssistantError
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .heightIn(max = 300.dp)
            .verticalScroll(state = rememberScrollState())
    ) {

        assistantError.errorCompanion?.let { errorCompanion ->

            Text(
                text = errorCompanion
            )

        }

        assistantError.errorCause?.let { errorCause ->

            Text(
                text = errorCause,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

        }

    }

}

/**
 * 预览 Assistant 引导错误正文的浅色与深色主题。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@PreviewLightDark
@Composable
private fun AssistantSetupErrorDialogContentPreview() {

    RootlessStoreTheme {

        AssistantSetupErrorDialogContent(
            assistantError = AssistantError(
                errorMessage = stringResource(R.string.assistant_setup_model_failed_title),
                errorCompanion = stringResource(R.string.assistant_setup_error_import_description),
                errorCause = stringResource(R.string.assistant_setup_error_read_cause)
            )
        )

    }

}
