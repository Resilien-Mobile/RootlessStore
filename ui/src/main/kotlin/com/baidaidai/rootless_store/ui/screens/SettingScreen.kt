package com.baidaidai.rootless_store.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.settingScreen.AssistantSettingsGroup
import com.baidaidai.rootless_store.ui.components.settingScreen.SettingScreenAboutAlertDialogContent
import com.baidaidai.rootless_store.ui.components.settingScreen.SettingScreenListItemDefault
import com.baidaidai.rootless_store.ui.components.settingScreen.SettingScreenListItemPermission
import com.baidaidai.rootless_store.ui.model.RootlessStoreSettingScreenViewModel
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    contentPaddingValues: PaddingValues,
    settingScreenViewModel: RootlessStoreSettingScreenViewModel = hiltViewModel(),
    snackBarHostState: SnackbarHostState,
    onThirdPartyNotificationSettingClick: ()-> Unit
){

    val settingScreenPreferences by settingScreenViewModel.settingScreenPreferences.collectAsState()
    val settingScreenUiState by settingScreenViewModel.settingScreenUiState.collectAsState()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .background(color = MaterialTheme.colorScheme.background)
            .padding(
                top = contentPaddingValues.calculateTopPadding(),
                start = 16.dp,
                end = 16.dp
            ),
        contentPadding = PaddingValues(
            bottom = contentPaddingValues.calculateBottomPadding()
        )
    ) {
        // 智能设置
        item {
            Text(
                modifier = Modifier
                    .padding(6.dp),
                text = stringResource(R.string.setting_screen_intelligent_section_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        item {
            // 配置项滚出 LazyColumn 后会被回收，重新显示时从提供商仓库读取已提交的配置。
            val assistantSelection by settingScreenViewModel.assistantProviderConfig.collectAsState()
            val currentAssistantSelection = assistantSelection
            if (currentAssistantSelection != null) {
                AssistantSettingsGroup(
                    assistantProvider = currentAssistantSelection.assistantProvider,
                    savedApiKey = currentAssistantSelection.apiKey,
                    savedAssistantEndpoint = currentAssistantSelection.endpoint,
                    savedAssistantModelName = currentAssistantSelection.modelName,
                    settingScreenUiState = settingScreenUiState,
                    onAssistantProviderSelected = { selectedAssistantProvider ->
                        settingScreenViewModel.syncAssistantProvider(
                            provider = selectedAssistantProvider
                        )
                    },
                    onAssistantConfigSubmit = { apiKey, endpoint, modelName, onComplete ->
                        settingScreenViewModel.syncAssistantProviderConfig(
                            assistantProvider = currentAssistantSelection.assistantProvider,
                            apiKey = apiKey,
                            endpoint = endpoint,
                            modelName = modelName,
                            onComplete = onComplete
                        )
                    },
                    onMenuExpandedChange = { isExpanded ->
                        settingScreenViewModel.syncMenuExpanded(
                            isExpanded = isExpanded
                        )
                    },
                    onApiKeyFocusedChange = { isFocused ->
                        settingScreenViewModel.syncApiKeyFocused(
                            isFocused = isFocused
                        )
                    },
                    onApiKeyVisibleChange = { isVisible ->
                        settingScreenViewModel.syncApiKeyVisible(
                            isVisible = isVisible
                        )
                    }
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
        item {
            Text(
                modifier = Modifier
                    .padding(6.dp),
                text = stringResource(R.string.setting_screen_section_general_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        item {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
            ) {
                SettingScreenListItemDefault(
                    headlineText = stringResource(R.string.setting_screen_general_check_latest_version_headline),
                    supportingText = stringResource(R.string.setting_screen_general_check_latest_version_supporting),
                    isChecked = settingScreenPreferences.isAutoUpdateEnabled,
                    onCheckedChange = settingScreenViewModel::setAutoUpdateEnabled,
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_upgrade),
                            contentDescription = stringResource(R.string.setting_screen_general_check_latest_version_icon_content_description)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                SettingScreenListItemDefault(
                    headlineText = stringResource(R.string.setting_screen_general_notify_plugin_status_headline),
                    supportingText = stringResource(R.string.setting_screen_general_notify_plugin_status_supporting),
                    isChecked = settingScreenPreferences.isPluginStatusNotificationEnabled,
                    onCheckedChange = settingScreenViewModel::setPluginStatusNotificationEnabled,
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_notification),
                            contentDescription = stringResource(R.string.setting_screen_general_notify_plugin_status_icon_content_description)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                SettingScreenListItemDefault(
                    headlineText = stringResource(R.string.setting_screen_general_third_party_push_headline),
                    supportingText = stringResource(R.string.setting_screen_general_third_party_push_supporting),
                    isChecked = settingScreenPreferences.isThirdPartyNotificationPushEnabled,
                    onCheckedChange = settingScreenViewModel::setThirdPartyNotificationPushEnabled,
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_notification_add),
                            contentDescription = stringResource(R.string.setting_screen_general_third_party_push_icon_content_description)
                        )
                    },
                    trailingContent = {
                        IconButton(
                            onClick = onThirdPartyNotificationSettingClick
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.material_symbols_settings),
                                contentDescription = stringResource(R.string.setting_screen_third_party_notification_setting_content_description)
                            )
                        }
                    }
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(12.dp))
        }

        item {
            Text(
                modifier = Modifier
                    .padding(6.dp),
                text = stringResource(R.string.setting_screen_section_source_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        item {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
            ) {
                SettingScreenListItemDefault(
                    headlineText = stringResource(R.string.setting_screen_source_allow_insecure_connection_headline),
                    supportingText = stringResource(R.string.setting_screen_source_allow_insecure_connection_supporting),
                    isChecked = settingScreenPreferences.isInsecureConnectionAllowed,
                    onCheckedChange = settingScreenViewModel::setInsecureConnectionAllowed,
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_safety_check),
                            contentDescription = stringResource(R.string.setting_screen_source_allow_insecure_connection_icon_content_description)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                SettingScreenListItemDefault(
                    headlineText = stringResource(R.string.setting_screen_source_use_dot_protected_connection_headline),
                    supportingText = stringResource(R.string.setting_screen_source_use_dot_protected_connection_supporting),
                    isChecked = settingScreenPreferences.isDotProtectedConnectionEnabled,
                    onCheckedChange = settingScreenViewModel::setDotProtectedConnectionEnabled,
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_cloud_lock),
                            contentDescription = stringResource(R.string.setting_screen_source_use_dot_protected_connection_icon_content_description)
                        )
                    }
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            Text(
                modifier = Modifier
                    .padding(6.dp),
                text = stringResource(R.string.setting_screen_section_permission_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        item {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
            ) {
                SettingScreenListItemPermission(
                    headlineText = stringResource(R.string.setting_screen_permission_all_files_access_headline),
                    supportingText = stringResource(R.string.setting_screen_permission_all_files_access_supporting),
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_folder_managed),
                            contentDescription = stringResource(R.string.setting_screen_permission_all_files_access_icon_content_description)
                        )
                    },
                    onOpenSettings = { SystemSettingsActions.openAllFilesAccessSettings(context) }
                )
                Spacer(modifier = Modifier.height(2.dp))
                SettingScreenListItemPermission(
                    headlineText = stringResource(R.string.setting_screen_permission_stop_restrict_child_process_headline),
                    supportingText = stringResource(R.string.setting_screen_permission_stop_restrict_child_process_supporting),
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_do_not_touch),
                            contentDescription = stringResource(R.string.setting_screen_permission_stop_restrict_child_process_icon_content_description)
                        )
                    },
                    onOpenSettings = { SystemSettingsActions.openDeveloperOptions(context) }
                )
                Spacer(modifier = Modifier.height(2.dp))
                SettingScreenListItemPermission(
                    headlineText = stringResource(R.string.setting_screen_permission_notification_headline),
                    supportingText = stringResource(R.string.setting_screen_permission_notification_supporting),
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_notification_settings),
                            contentDescription = stringResource(R.string.setting_screen_permission_notification_icon_content_description)
                        )
                    },
                    onOpenSettings = { SystemSettingsActions.openAppNotificationSettings(context) }
                )
                Spacer(modifier = Modifier.height(2.dp))
                SettingScreenListItemPermission(
                    headlineText = stringResource(R.string.setting_screen_permission_battery_headline),
                    supportingText = stringResource(R.string.setting_screen_permission_battery_supporting),
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_battery_profile),
                            contentDescription = stringResource(R.string.setting_screen_permission_battery_icon_content_description)
                        )
                    },
                    onOpenSettings = { SystemSettingsActions.requestBatteryOptimizationExemption(context) }
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            Text(
                text = stringResource(R.string.setting_screen_section_about_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(6.dp),
            )
        }
        item {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
            ){
                SettingScreenListItemPermission(
                    headlineText = stringResource(R.string.setting_screen_about_rootless_store_headline),
                    supportingText = stringResource(R.string.setting_screen_about_rootless_store_supporting),
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.material_symbols_info_i),
                            contentDescription = null
                        )
                    },
                    onOpenSettings = settingScreenViewModel::showAboutDialog
                )
            }
        }
    }

    if (settingScreenUiState.isAboutDialogVisible) {
        val snackbarScope = rememberCoroutineScope()

        BasicAlertDialog(
            onDismissRequest = settingScreenViewModel::dismissAboutDialog
        ) {
            Surface(
                shape = AlertDialogDefaults.shape,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation
            ) {
                SettingScreenAboutAlertDialogContent(
                    onVersionClick = {
                        val remainingTaps = settingScreenViewModel.onAboutVersionClicked()
                        snackbarScope.launch {
                            snackBarHostState.currentSnackbarData?.dismiss()
                            snackBarHostState.showSnackbar(
                                message = if (remainingTaps > 0) {
                                    context.getString(
                                        R.string.setting_screen_developer_options_remaining_taps,
                                        remainingTaps
                                    )
                                } else {
                                    context.getString(R.string.setting_screen_developer_options_enabled)
                                },
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                )
            }
        }
    }
}

private object SystemSettingsActions {
    fun openAllFilesAccessSettings(context: Context){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openDeveloperOptions(context: Context){
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAppNotificationSettings(context: Context){
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun requestBatteryOptimizationExemption(context: Context){
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
