package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.ProcessType
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示进程图标、名称及星标、运行、结束操作。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-12
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProcessDetailsHeader(
    displayName: String,
    processType: ProcessType,
    applicationIcon: ImageBitmap?,
    isPinned: Boolean,
    isRunEnabled: Boolean,
    onPin: () -> Unit,
    onRun: () -> Unit,
    onKill: () -> Unit,
    modifier: Modifier = Modifier
) {

    val processIconResource = when (processType) {
        ProcessType.AndroidPackage -> R.drawable.material_symbols_applications
        ProcessType.LinuxProcess -> R.drawable.terminal_24px
        ProcessType.Unknown -> R.drawable.materiral_symbols_help
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size = 80.dp)
                .clip(
                    shape = if (isPinned) {

                        MaterialShapes.VerySunny.toShape()

                    } else {

                        CircleShape

                    }
                )
                .background(color = MaterialTheme.colorScheme.secondaryContainer)
        ) {

            if (applicationIcon != null) {

                Image(
                    bitmap = applicationIcon,
                    contentDescription = null,
                    modifier = Modifier.size(size = 56.dp)
                )

            } else {

                Icon(
                    painter = painterResource(id = processIconResource),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(size = 40.dp)
                )

            }

        }

        Text(
            text = displayName,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 16.dp)
        )

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 24.dp)
        ) {

            ProcessDetailsAction(
                label = stringResource(
                    id = if (isPinned) R.string.process_details_unpin else R.string.process_details_pin
                ),
                iconResource = R.drawable.material_symbols_star,
                onClick = onPin,
                modifier = Modifier.weight(weight = 1f)
            )
            ProcessDetailsAction(
                label = stringResource(id = R.string.process_details_run),
                iconResource = R.drawable.material_symbols_play_arrow,
                enabled = isRunEnabled,
                onClick = onRun,
                modifier = Modifier.weight(weight = 1f)
            )
            ProcessDetailsAction(
                label = stringResource(id = R.string.process_details_kill),
                iconResource = R.drawable.material_symbols_delete,
                isDestructive = true,
                onClick = onKill,
                modifier = Modifier.weight(weight = 1f)
            )

        }

    }

}

@Composable
private fun ProcessDetailsAction(
    label: String,
    iconResource: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    modifier: Modifier = Modifier
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {

        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            colors = if (isDestructive) {
                IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            } else {
                IconButtonDefaults.filledTonalIconButtonColors()
            },
            modifier = Modifier.size(size = 64.dp)
        ) {

            Icon(
                painter = painterResource(id = iconResource),
                contentDescription = label,
                modifier = Modifier.size(size = 28.dp)
            )

        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
        )

    }

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun ProcessDetailsHeaderPreview() {

    RootlessStoreTheme {

        ProcessDetailsHeader(
            displayName = "Example process",
            processType = ProcessType.LinuxProcess,
            applicationIcon = null,
            isPinned = false,
            isRunEnabled = false,
            onPin = {},
            onRun = {},
            onKill = {}
        )

    }

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun PinnedProcessDetailsHeaderPreview() {

    RootlessStoreTheme {

        ProcessDetailsHeader(
            displayName = "Example process",
            processType = ProcessType.LinuxProcess,
            applicationIcon = null,
            isPinned = true,
            isRunEnabled = false,
            onPin = {},
            onRun = {},
            onKill = {}
        )

    }

}
