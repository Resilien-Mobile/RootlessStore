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
import com.baidaidai.rootless_store.domain.process.model.AndroidProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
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

/** 已加载的 Android 进程对应的应用图标和可选启动入口。 */
private data class ProcessApplicationDetails(
    val icon: Bitmap?,
    val launchIntent: Intent?
)

/**
 * 仅接收路由 PID，进入页面后加载当前进程详情，再加载对应应用的图标和启动入口。
 * 父进程只展示 PID，点击后将 PPID 交给路由，由目标页面查询其详情。
 *
 * @param processPid 当前页面要查询的进程 PID。
 * @param contentPadding 外层 Scaffold 提供的内容边距。
 * @param onBack 返回上一层详情或进程列表。
 * @param onProcessSelected 点击父进程后，将其 PID 传给导航层。
 * @param processDetailsViewModel 当前导航条目独立持有的详情 ViewModel。
 * @since 2026-12-06
 * @lastModified 2026-12-22
 */
@Composable
fun ProcessDetailsScreen(
    processPid: Int,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onProcessSelected: (Int) -> Unit,
    processDetailsViewModel: ProcessDetailsViewModel
) {

    // 操作 1：取得页面环境及当前导航条目的加载、错误和星标状态。
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val processError by processDetailsViewModel.processError.collectAsState()
    val processDetailsUiState by processDetailsViewModel.processDetailsUiState.collectAsState()

    // 操作 2：进入页面后按 PID 查询当前进程，查询完成前使用加载状态占位。
    val processDetailsState = produceState<ProcessDetails?>(
        initialValue = null,
        key1 = processPid
    ) {

        value = processDetailsViewModel.findProcessDetails(
            processPid = processPid
        )

    }
    val processDetails = processDetailsState.value

    // 操作 3：详情已识别为 Android 应用后，再加载该应用的图标及启动入口。
    val applicationPackageName = (processDetails as? AndroidProcessDetails)?.packageName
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

    if (!processDetailsUiState.isLoading && processDetails != null) {

        // 操作 4：在本次查询的运行时长基础上按秒更新展示，避免反复读取 /proc。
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

        // 操作 5：使用加载后的详情绘制页面，并处理星标、运行、结束和父进程跳转。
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
                processType = processDetails.processType,
                applicationIcon = applicationDetails?.icon?.asImageBitmap(),
                isPinned = processDetailsUiState.isPinned,
                isRunEnabled = applicationLaunchIntent != null,
                onPin = {

                    coroutineScope.launch {

                        processDetailsViewModel.syncProcessPinned(
                            processDetails = processDetails,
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
                            progressPid = processDetails.pid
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
                onOpenParentProcess = {

                    processDetails.parentPid?.let(onProcessSelected)

                },
                onOpenAppInfo = {

                    applicationPackageName?.let { packageName ->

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

        // 操作 6：查询期间展示加载指示，查询失败时展示不可用状态。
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

    // 操作 7：将进程退出、服务不可用及操作失败等错误交给统一弹窗展示。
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
 * @param context 用于访问 PackageManager 的页面环境。
 * @param packageName 当前进程详情中已识别的应用包名。
 * @return 应用图标和启动入口，无法读取的项保留为 null。
 * @since 2026-12-12
 * @lastModified 2026-12-22
 */
private suspend fun getProcessApplicationDetails(
    context: Context,
    packageName: String
): ProcessApplicationDetails =
    withContext(context = Dispatchers.IO) {

        // 操作 1：读取当前应用图标，应用不可访问时保留为空。
        val packageManager = context.packageManager
        val applicationIcon = runCatching {

            packageManager.getApplicationIcon(packageName).toBitmap()

        }.getOrNull()
        // 操作 2：查询应用启动入口，没有入口时让页面禁用运行按钮。
        val applicationLaunchIntent = runCatching {

            packageManager.getLaunchIntentForPackage(packageName)

        }.getOrNull()

        // 操作 3：返回应用展示和运行所需的信息。
        ProcessApplicationDetails(
            icon = applicationIcon,
            launchIntent = applicationLaunchIntent
        )

    }
