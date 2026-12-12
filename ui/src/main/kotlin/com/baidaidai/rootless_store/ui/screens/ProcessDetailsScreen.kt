package com.baidaidai.rootless_store.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.graphics.drawable.toBitmap
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessType
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.VerticalSpacer
import com.baidaidai.rootless_store.ui.components.processManager.ProcessDetailsContent
import com.baidaidai.rootless_store.ui.components.processManager.ProcessDetailsHeader
import com.baidaidai.rootless_store.ui.components.processManager.ProcessManagerErrorDialog
import com.baidaidai.rootless_store.ui.model.ProcessDetailsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ProcessApplicationDetails(
    val icon: Bitmap?,
    val launchIntent: Intent?
)

/**
 * 按需扫描并展示进程详情，提供系统应用信息入口。
 *
 * @since 2026-12-06
 * @lastModified 2026-12-12
 */
@Composable
fun ProcessDetailsScreen(
    processInfo: ProcessInfo,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    processDetailsViewModel: ProcessDetailsViewModel
) {

    // Environment
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // State
    val processError by processDetailsViewModel.processError.collectAsState()
    val processDetailsUiState by processDetailsViewModel.processDetailsUiState.collectAsState()
    val applicationPackageName = processInfo.packageName?.takeIf {

        processInfo.processType == ProcessType.AndroidPackage

    }
    val applicationDetails by produceState<ProcessApplicationDetails?>(
        initialValue = null,
        key1 = applicationPackageName
    ) {

        value = applicationPackageName?.let { packageName ->

            getProcessApplicationDetails(
                context = context,
                packageName = packageName
            )

        }

    }
    val processDetailsState = produceState<ProcessDetails?>(
        initialValue = null,
        key1 = processInfo
    ) {

        value = processDetailsViewModel.findProcessDetails(
            processInfo = processInfo
        )

    }

    val processDetails = processDetailsState.value
    if (!processDetailsUiState.isLoading && processDetails != null) {

        var runningTimeMillis by remember(processDetails) {

            mutableStateOf(processDetails.runningTimeMillis)

        }

        LaunchedEffect(key1 = processDetails) {

            val initialRunningTimeMillis = processDetails.runningTimeMillis
                ?: return@LaunchedEffect
            val sampleElapsedRealtimeMillis = SystemClock.elapsedRealtime()

            while (true) {

                runningTimeMillis = initialRunningTimeMillis +
                    SystemClock.elapsedRealtime() - sampleElapsedRealtimeMillis
                delay(timeMillis = 1_000L)

            }

        }

        val applicationLaunchIntent = applicationDetails?.launchIntent

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(state = rememberScrollState())
                .padding(
                    start = 16.dp,
                    top = contentPadding.calculateTopPadding(),
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                )
        ) {

            ProcessDetailsHeader(
                displayName = processDetails.displayNameValue,
                processType = processInfo.processType,
                applicationIcon = applicationDetails?.icon?.asImageBitmap(),
                isPinned = processDetailsUiState.isPinned,
                isRunEnabled = applicationLaunchIntent != null,
                onPin = {

                    coroutineScope.launch {

                        processDetailsViewModel.syncProcessPinned(
                            processInfo = processInfo,
                            isPinned = !processDetailsUiState.isPinned
                        )

                    }

                },
                onRun = {

                    if (applicationLaunchIntent != null) {

                        runCatching {

                            context.startActivity(applicationLaunchIntent)

                        }.onFailure {

                            Toast.makeText(
                                context,
                                R.string.process_details_launch_failed,
                                Toast.LENGTH_SHORT
                            ).show()

                        }

                    }

                },
                onKill = {

                    coroutineScope.launch {

                        val isProcessKilled = processDetailsViewModel.killProcess(
                            progressPid = processInfo.pid
                        )
                        if (isProcessKilled) {
                            onBack()
                        }

                    }

                }
            )

            ProcessDetailsContent(
                processDetails = processDetails,
                runningTimeMillis = runningTimeMillis,
                onOpenAppInfo = {

                    processInfo.packageName?.let { packageName ->

                        val applicationDetailsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            "package:$packageName".toUri()
                        )
                        context.startActivity(applicationDetailsIntent)

                    }

                }
            )

        }

    } else {

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {

            if (processDetailsUiState.isLoading) {

                CircularProgressIndicator()

            } else {

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        painter = painterResource(id = R.drawable.material_symbols_warning),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(size = 64.dp)
                    )
                    VerticalSpacer(height = 8.dp)
                    Text(
                        text = stringResource(id = R.string.process_details_unsupported),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                }

            }

        }

    }

    processError?.let { error ->

        ProcessManagerErrorDialog(
            processError = error,
            onDismiss = processDetailsViewModel::clearProcessError
        )

    }

}

/**
 * 读取应用图标和可选启动入口。
 *
 * @since 2026-12-12
 * @lastModified 2026-12-12
 */
private suspend fun getProcessApplicationDetails(
    context: Context,
    packageName: String
): ProcessApplicationDetails =
    withContext(context = Dispatchers.IO) {

        val packageManager = context.packageManager
        val applicationIcon = runCatching {

            packageManager.getApplicationIcon(packageName).toBitmap()

        }.getOrNull()
        val applicationLaunchIntent = runCatching {

            packageManager.getLaunchIntentForPackage(packageName)

        }.getOrNull()

        ProcessApplicationDetails(
            icon = applicationIcon,
            launchIntent = applicationLaunchIntent
        )

    }
