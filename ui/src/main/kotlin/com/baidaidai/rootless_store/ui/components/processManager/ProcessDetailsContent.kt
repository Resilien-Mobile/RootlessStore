package com.baidaidai.rootless_store.ui.components.processManager

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.process.model.AndroidProcessDetails
import com.baidaidai.rootless_store.domain.process.model.LinuxProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.HorizontalSpacer
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme
import com.baidaidai.rootless_store.ui.theme.getExpressiveListItemShape
import com.baidaidai.rootless_store.ui.theme.getListItemColors
import java.text.DateFormat
import java.util.Date

private data class ProcessDetailsRow(
    val label: String,
    val value: String
)

/**
 * 展示进程详情及可选的系统应用信息入口。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-12
 */
@Composable
fun ProcessDetailsContent(
    processDetails: ProcessDetails,
    runningTimeMillis: Long?,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier
) {

    val unavailable = stringResource(R.string.process_details_unavailable)
    val runningTime = runningTimeMillis?.let { durationMillis ->

        DateUtils.formatElapsedTime(durationMillis / 1_000L)

    } ?: unavailable
    val startTime = processDetails.startTimeMillis?.let { startTimeMillis ->

        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM)
            .format(Date(startTimeMillis))

    } ?: unavailable

    val detailRows = buildList {

        add(
            ProcessDetailsRow(
                label = stringResource(R.string.process_details_pid),
                value = processDetails.pid.toString()
            )
        )
        when (processDetails) {

            is AndroidProcessDetails -> processDetails.packageName?.let { packageName ->

                add(
                    ProcessDetailsRow(
                        label = stringResource(R.string.process_details_package),
                        value = packageName
                    )
                )

            }

            is LinuxProcessDetails -> processDetails.commandDisplayValue?.let { command ->

                add(
                    ProcessDetailsRow(
                        label = stringResource(R.string.process_details_command),
                        value = command
                    )
                )

            }

        }
        add(
            ProcessDetailsRow(
                label = stringResource(R.string.process_details_user),
                value = processDetails.userDisplayValue
            )
        )
        add(
            ProcessDetailsRow(
                label = stringResource(R.string.process_details_running_time),
                value = runningTime
            )
        )
        add(
            ProcessDetailsRow(
                label = stringResource(R.string.process_details_start_time),
                value = startTime
            )
        )
        add(
            ProcessDetailsRow(
                label = stringResource(R.string.process_details_parent),
                value = stringResource(R.string.process_details_parent_placeholder)
            )
        )

    }

    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxWidth()
    ) {

        detailRows.forEachIndexed { index, detailRow ->

            ListItem(
                headlineContent = {

                    Text(text = detailRow.label)

                },
                supportingContent = {

                    Text(text = detailRow.value)

                },
                colors = getListItemColors(),
                modifier = Modifier.clip(
                    shape = getExpressiveListItemShape(
                        index = index,
                        list = detailRows
                    )
                )
            )

        }

        if (processDetails is AndroidProcessDetails && !processDetails.packageName.isNullOrBlank()) {

            FilledTonalButton(
                onClick = onOpenAppInfo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {

                Icon(
                    painter = painterResource(R.drawable.material_symbols_info_i),
                    contentDescription = null
                )
                HorizontalSpacer(width = 8.dp)
                Text(text = stringResource(R.string.process_details_app_info))

            }

        }

    }

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun AndroidProcessDetailsContentPreview() {

    RootlessStoreTheme {

        ProcessDetailsContent(
            processDetails = AndroidProcessDetails(
                pid = 1234,
                processCmdLine = "com.example.app:remote",
                packageName = "com.example.app",
                displayNameValue = "Example app",
                userDisplayValue = "u0_a123 (10123)",
                userName = "u0_a123",
                userId = 10123,
                runningTimeMillis = 3_600_000L,
                startTimeMillis = 1_764_000_000_000L
            ),
            runningTimeMillis = 3_600_000L,
            onOpenAppInfo = {}
        )

    }

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun LinuxProcessDetailsContentPreview() {

    RootlessStoreTheme {

        ProcessDetailsContent(
            processDetails = LinuxProcessDetails(
                pid = 1234,
                processCmdLine = "/system/bin/example",
                displayNameValue = "example",
                commandDisplayValue = "/system/bin/example",
                userDisplayValue = "shell (2000)",
                userName = "shell",
                userId = 2000,
                runningTimeMillis = 3_600_000L,
                startTimeMillis = 1_764_000_000_000L
            ),
            runningTimeMillis = 3_600_000L,
            onOpenAppInfo = {}
        )

    }

}
