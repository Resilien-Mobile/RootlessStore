@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.assistantSetup

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ContainedLoadingIndicator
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
 * 根据模型导入状态展示等待、格式检查、成功或失败的页面内容。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Composable
fun AssistantSetupModelPage(
    isImportingModel: Boolean,
    isModelReady: Boolean,
    isModelImportFailed: Boolean
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(state = rememberScrollState())
            .padding(
                horizontal = 24.dp,
                vertical = 32.dp
            )
    ) {

        if (isImportingModel) {

            ContainedLoadingIndicator(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size = 112.dp)
            )

        } else {

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size = 112.dp)
                    .background(
                        color = if (isModelImportFailed) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = CircleShape
                    )
            ) {

                when {
                    isModelImportFailed -> Icon(
                        painter = painterResource(id = R.drawable.outline_close_24),
                        contentDescription = stringResource(R.string.assistant_setup_model_failed_title),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(size = 56.dp)
                    )

                    isModelReady -> Icon(
                        painter = painterResource(id = R.drawable.material_symbols_check),
                        contentDescription = stringResource(R.string.assistant_setup_model_ready_title),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(size = 56.dp)
                    )

                    else -> Icon(
                        painter = painterResource(id = R.drawable.material_symbols_folder_open),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(size = 48.dp)
                    )
                }

            }

        }

        VerticalSpacer(height = 32.dp)
        Text(
            text = when {
                isImportingModel -> stringResource(R.string.assistant_setup_model_importing_title)
                isModelImportFailed -> stringResource(R.string.assistant_setup_model_failed_title)
                isModelReady -> stringResource(R.string.assistant_setup_model_ready_title)
                else -> stringResource(R.string.assistant_setup_model_select_title)
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        VerticalSpacer(height = 16.dp)
        Text(
            text = when {
                isImportingModel -> stringResource(R.string.assistant_setup_model_importing_description)
                isModelImportFailed -> stringResource(R.string.assistant_setup_model_failed_description)
                isModelReady -> stringResource(R.string.assistant_setup_model_ready_description)
                else -> stringResource(R.string.assistant_setup_model_select_description)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

    }

}

/**
 * 预览等待选择模型时的页面。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupModelPageWaitingPreview() {

    RootlessStoreTheme {
        AssistantSetupModelPage(
            isImportingModel = false,
            isModelReady = false,
            isModelImportFailed = false
        )
    }

}

/**
 * 预览模型导入与格式检查时的页面。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupModelPageImportingPreview() {

    RootlessStoreTheme {
        AssistantSetupModelPage(
            isImportingModel = true,
            isModelReady = false,
            isModelImportFailed = false
        )
    }

}

/**
 * 预览模型格式检查通过后的页面。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupModelPageReadyPreview() {

    RootlessStoreTheme {
        AssistantSetupModelPage(
            isImportingModel = false,
            isModelReady = true,
            isModelImportFailed = false
        )
    }

}

/**
 * 预览模型导入失败后的页面。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@PreviewLightDark
@Composable
private fun AssistantSetupModelPageFailedPreview() {

    RootlessStoreTheme {
        AssistantSetupModelPage(
            isImportingModel = false,
            isModelReady = false,
            isModelImportFailed = true
        )
    }

}
