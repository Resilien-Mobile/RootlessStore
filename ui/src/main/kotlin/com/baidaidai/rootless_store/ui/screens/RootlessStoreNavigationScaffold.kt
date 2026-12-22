package com.baidaidai.rootless_store.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.baidaidai.rootless_store.ui.ShizukuActivity
import com.baidaidai.rootless_store.ui.CertificateActivity
import com.baidaidai.rootless_store.ui.ProcessActivity
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.domain.error.RootlessStoreError
import com.baidaidai.rootless_store.ui.navigation.`interface`.RootlessNavigationKey
import com.baidaidai.rootless_store.ui.navigation.model.CodeBrickScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.ExecuteScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.HomeScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.MarketScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.PluginScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.SettingScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.ShellScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.SourceScreenKey
import com.baidaidai.rootless_store.ui.navigation.model.ThirdPartyNotificationScreenKey
import com.baidaidai.rootless_store.ui.navigation.rootlessStoreBackTransition
import com.baidaidai.rootless_store.ui.navigation.rootlessStoreForwardTransition
import com.baidaidai.rootless_store.ui.adaptive.RootlessStoreWindowSize
import com.baidaidai.rootless_store.ui.components.codeBrickScreen.CodeBrickScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.executeScreen.ExecuteScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.executeScreen.ShizukuPermissionDialog
import com.baidaidai.rootless_store.ui.components.marketScreen.MarketScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.pluginScreen.PluginBottomSheetContent
import com.baidaidai.rootless_store.ui.components.pluginScreen.PluginScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.settingScreen.SettingScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.shellScreen.ShellScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.sourceScreen.SourceScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.startScreen.StartScreenErrorDialog
import com.baidaidai.rootless_store.ui.components.startScreen.StartScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.components.startScreen.StartScreenRepositoryDialog
import com.baidaidai.rootless_store.ui.components.thirdPartyNotificationScreen.ThirdPartyNotificationScreenNecessaryComponents
import com.baidaidai.rootless_store.ui.model.RootlessStoreExecuteScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStoreMarketScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStorePluginScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStoreSettingScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStoreShellScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStoreSourceScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStoreThirdPartyNotificationScreenViewModel
import com.baidaidai.rootless_store.ui.model.RootlessStoreCodeBrickViewModel

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RootlessStoreNavigationScaffold(
    pluginScreenViewModel: RootlessStorePluginScreenViewModel = hiltViewModel(),
    sourceScreenViewModel: RootlessStoreSourceScreenViewModel = hiltViewModel(),
    incomingPackageUri: Uri?,
    onIncomingPackageConsumed: () -> Unit
){
    // VM & VM Data
    val marketScreenViewModel = hiltViewModel<RootlessStoreMarketScreenViewModel>()
    val shellScreenViewModel = hiltViewModel<RootlessStoreShellScreenViewModel>()
    val settingScreenViewModel = hiltViewModel<RootlessStoreSettingScreenViewModel>()
    val thirdPartyNotificationScreenViewModel = hiltViewModel<RootlessStoreThirdPartyNotificationScreenViewModel>()
    val codeBrickViewModel = hiltViewModel<RootlessStoreCodeBrickViewModel>()
    val pluginCount by pluginScreenViewModel.pluginCount.collectAsState()
    val pluginSourceCount by sourceScreenViewModel.pluginSourceCount.collectAsState()
    val pluginScreenUiState by pluginScreenViewModel.pluginScreenUiState.collectAsState()
    val settingScreenPreferences by settingScreenViewModel.settingScreenPreferences.collectAsState()

    // Navigation
    val navigationBackStack = rememberNavBackStack(HomeScreenKey)
    val currentDestination = navigationBackStack.lastOrNull()

    val currentPluginSource by marketScreenViewModel.currentPluginSource.collectAsState()


    // Define the operation ,which after got the file's URI
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            pluginScreenViewModel.prepareLocalPackageInstall(uri)
        }
    }

    val lazyColumnState = rememberLazyListState() /*TODO("Can migration Intro VM")*/
    val shellOutputCount = shellScreenViewModel.shellOutputs.collectAsState().value.size

    // Local Data
    var isSourceDialogVisible by rememberSaveable{ mutableStateOf(false) }
    var sourceRemoteEndpoint by rememberSaveable{ mutableStateOf("") }
    var currentError by rememberSaveable { mutableStateOf<RootlessStoreError?>(null) }
    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }
    val viewModelStoreOwner = LocalViewModelStoreOwner.current!!
    val scrollBehavior = when(currentDestination){
        PluginScreenKey, CodeBrickScreenKey, MarketScreenKey, SettingScreenKey -> TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        else -> TopAppBarDefaults.pinnedScrollBehavior()
    }

    // Reactive Style
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isExpandedWidth = windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
    )
    val isExpandedHeight = windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_EXPANDED_LOWER_BOUND
    )
    val isMediumWidth = windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
    )
    val isMediumHeight = windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND
    )
    val rootlessStoreWidthWindowSize = when {
        isExpandedWidth -> RootlessStoreWindowSize.Expanded
        isMediumWidth -> RootlessStoreWindowSize.Medium
        else -> RootlessStoreWindowSize.Compact
    }
    val rootlessStoreHeightWindowSize = when {
        isExpandedHeight -> RootlessStoreWindowSize.Expanded
        isMediumHeight -> RootlessStoreWindowSize.Medium
        else -> RootlessStoreWindowSize.Compact
    }

    // Effects
    LaunchedEffect(0) {
        sourceScreenViewModel.sourceError.collect { error ->
            currentError = error
        }
    }
    LaunchedEffect(1) {
        pluginScreenViewModel.pluginError.collect{ error ->
            currentError = error
        }
    }
    LaunchedEffect(2) {
        marketScreenViewModel.marketError.collect{ error ->
            currentError = error
        }
    }
    LaunchedEffect(3) {
        codeBrickViewModel.codeBrickError.collect { error ->
            currentError = error
        }
    }
    LaunchedEffect(incomingPackageUri) {
        val uri = incomingPackageUri ?: return@LaunchedEffect

        navigationBackStack.add(PluginScreenKey)
        pluginScreenViewModel.prepareLocalPackageInstall(uri)
        onIncomingPackageConsumed()
    }


    @Composable
    fun resolveExecuteScreenViewModel(pluginId: String): RootlessStoreExecuteScreenViewModel {
        val viewModel = hiltViewModel<RootlessStoreExecuteScreenViewModel>(viewModelStoreOwner = viewModelStoreOwner, key = pluginId)
        return viewModel
    }

    val currentExecuteViewModel =
        if (currentDestination is ExecuteScreenKey) {
            resolveExecuteScreenViewModel(currentDestination.pluginId)
        }else{
            resolveExecuteScreenViewModel("abc")
        }
    val executionError by currentExecuteViewModel.executionError.collectAsState()

    Row(modifier = Modifier.fillMaxSize()) {
        if(rootlessStoreWidthWindowSize == RootlessStoreWindowSize.Expanded){
            StartScreenNecessaryComponents.StartScreenExpressiveNavigationRail(
                currentDestination = navigationBackStack.last() as RootlessNavigationKey,
            ) { rootlessNavigationKey ->
                navigationBackStack.add(rootlessNavigationKey)
            }
        }else if(rootlessStoreWidthWindowSize == RootlessStoreWindowSize.Medium){
            StartScreenNecessaryComponents.StartScreenNavigationRail(
                currentDestination = navigationBackStack.last() as RootlessNavigationKey,
            ) { rootlessNavigationKey ->
                navigationBackStack.add(rootlessNavigationKey)
            }
        }

        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackBarHostState)
            },
            topBar = {
                when(currentDestination){
                    PluginScreenKey -> PluginScreenNecessaryComponents.PluginScreenTopAppBar(
                        pluginCount = pluginCount,
                        isCertificateEnabled = settingScreenPreferences.isDeveloperOptionsEnabled,
                        onCertificateClick = {
                            context.startActivity(
                                Intent(context, CertificateActivity::class.java)
                            )
                        },
                        scrollBehavior = scrollBehavior
                    )
                    CodeBrickScreenKey -> CodeBrickScreenNecessaryComponents.CodeBrickScreenTopAppBar(
                        scrollBehavior = scrollBehavior
                    )
                    SourceScreenKey -> SourceScreenNecessaryComponents.SourceScreenTopAppBar(
                        onAddClick = {
                            isSourceDialogVisible = !isSourceDialogVisible
                        },
                        onEditClick = {
                            sourceScreenViewModel.toggleDeleteActionVisibility()
                        },
                        pluginSourceCount = pluginSourceCount
                    )
                    is ExecuteScreenKey -> {
                        ExecuteScreenNecessaryComponents.ExecuteScreenTopAppBar(
                            scrollBehavior = scrollBehavior,
                            onAbortClick = {
                                currentExecuteViewModel.abortPluginProcess(currentDestination.pluginId)
                            },
                            onBackClick = {
                                navigationBackStack.removeLastOrNull()
                            },
                            onShareClick = {
                                val executionLog = currentExecuteViewModel?.exportExecutionLog()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, executionLog)

                                }
                                context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_chooser_title)))
                            }
                        )
                    }
                    MarketScreenKey -> MarketScreenNecessaryComponents.MarketScreenTopAppBar(
                        sourceName = currentPluginSource!!.sourceName,
                        scrollBehavior = scrollBehavior
                    )
                    ShellScreenKey -> ShellScreenNecessaryComponents.ShellScreenTopAppBar(
                        onScrollToTop = {
                            lazyColumnState.scrollToItem(0)
                        },
                        onScrollToBottom = {

                            lazyColumnState.scrollToItem(shellOutputCount)
                        },
                        onClearOutput = {
                            shellScreenViewModel.resetShellOutput()
                        }
                    )
                    SettingScreenKey -> SettingScreenNecessaryComponents.SettingScreenTopAppBar(
                        scrollBehavior = scrollBehavior,
                        onNavigationIconClick = {
                            navigationBackStack.removeLastOrNull()
                        }
                    )
                    ThirdPartyNotificationScreenKey -> ThirdPartyNotificationScreenNecessaryComponents.ThirdPartyNotificationScreenTopAppBar(
                        scrollBehavior = scrollBehavior,
                        onNavigationIconClick = {
                            navigationBackStack.removeLastOrNull()
                        },
                        onSaveClick = {
                            thirdPartyNotificationScreenViewModel.ensureNotificationPreference()
                        }
                    )
                    else -> StartScreenNecessaryComponents.StartScreenTopAppBar(
                        scrollBehavior = scrollBehavior,
                        onSettingClick = {
                            navigationBackStack.add(SettingScreenKey)
                        }
                    )
                }
            },
            bottomBar = {
                if (rootlessStoreWidthWindowSize == RootlessStoreWindowSize.Compact){
                    if (currentDestination != SettingScreenKey && currentDestination != ThirdPartyNotificationScreenKey){
                        StartScreenNecessaryComponents.StartScreenNavigationBar(
                            currentDestination = navigationBackStack.last() as RootlessNavigationKey
                        ){ rootlessNavigationKey ->
                            navigationBackStack.add(rootlessNavigationKey)
                        }
                    }
                }
            },
            floatingActionButton = {
                when(currentDestination){

                    PluginScreenKey -> {
                        PluginScreenNecessaryComponents.PluginScreenFloatingButton{
                            openDocumentLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                )
                            )
                        }
                    }

                    HomeScreenKey -> {
                        StartScreenNecessaryComponents.StartScreenFloatingButton {
                            navigationBackStack.add(ShellScreenKey)
                        }
                    }

                    CodeBrickScreenKey -> {
                        val codeBrickScreenUiState by codeBrickViewModel.codeBrickScreenUiState.collectAsState()
                        CodeBrickScreenNecessaryComponents.CodeBrickScreenFloatingButton(
                            isMenuExpanded = codeBrickScreenUiState.isCreationMenuExpanded,
                            onCreateClick = {
                                codeBrickViewModel.setCodeBrickEditorVisible(true)
                                codeBrickViewModel.setCreationMenuExpanded()
                            },
                            onImportJsonClick = {
                                codeBrickViewModel.addCodeBrickFromClipboard()
                                codeBrickViewModel.setCreationMenuExpanded()
                            },
                            onExpandedChange = {
                                codeBrickViewModel.setCreationMenuExpanded(it)
                            }
                        )
                    }

                    else -> {}

                }
            },
            modifier = Modifier
                .nestedScroll(
                    connection = scrollBehavior.nestedScrollConnection
                )
                .weight(1f)
        ) { contentPadding->

            if (pluginScreenUiState.isLocalPackageConfirmationSheetVisible) {
                ModalBottomSheet(
                    onDismissRequest = {
                        pluginScreenViewModel.dismissLocalPackageInstallConfirmation()
                    }
                ) {
                    PluginBottomSheetContent(
                        packageSignatureInfo = pluginScreenUiState.packageSignatureInfo!!,
                        onDismiss = {
                            pluginScreenViewModel.dismissLocalPackageInstallConfirmation()
                        },
                        onConfirm = {
                            pluginScreenViewModel.confirmLocalPackageInstall()
                        }
                    )
                }
            }

            // Source Adding Dialog
            if (isSourceDialogVisible){
                StartScreenRepositoryDialog(
                    sourceRemoteEndpoint,
                    onDismissRequest =  {
                        isSourceDialogVisible = !isSourceDialogVisible
                    },
                    onAddPluginSource = {
                        sourceScreenViewModel.addPluginSource(sourceRemoteEndpoint = sourceRemoteEndpoint)
                        isSourceDialogVisible = !isSourceDialogVisible
                    },
                    onCancel = {
                        isSourceDialogVisible = !isSourceDialogVisible
                    },
                    onSourceRemoteEndpointChange = { newValue -> sourceRemoteEndpoint = newValue }
                )
            }

            // Application Error Dialog
            if (currentError is RootlessStoreError){
                StartScreenErrorDialog(sourceScreenViewModel, currentError)
            }

            if (executionError != null) {
                ShizukuPermissionDialog(
                    errorCompanion = executionError?.errorCompanion.orEmpty(),
                    onGo = {
                        currentExecuteViewModel.clearExecutionError()
                        navigationBackStack.removeLastOrNull()
                        context.startActivity(
                            Intent(context, ShizukuActivity::class.java)
                        )
                    },
                    onDismiss = {
                        currentExecuteViewModel.clearExecutionError()
                        navigationBackStack.removeLastOrNull()
                    }
                )
            }

            NavDisplay(
                backStack = navigationBackStack,
                transitionSpec = {

                    rootlessStoreForwardTransition()

                },
                popTransitionSpec = {

                    rootlessStoreBackTransition()

                },
                predictivePopTransitionSpec = {

                    rootlessStoreBackTransition()

                },
                entryProvider = entryProvider {
                    entry<HomeScreenKey>{
                        HomeScreen(
                            contentPadding = contentPadding,
                            rootlessStoreHeightWindowSize = rootlessStoreHeightWindowSize,
                            rootlessStoreWidthWindowSize = rootlessStoreWidthWindowSize,
                            onOpenShizukuSetup = {
                                context.startActivity(Intent(context, ShizukuActivity::class.java))
                            },
                            onOpenProcessManager = {
                                context.startActivity(
                                    Intent(context, ProcessActivity::class.java)
                                )
                            }
                        )
                    }
                    entry<PluginScreenKey> {
                        PluginScreen(
                            contentPadding = contentPadding,
                            rootlessStoreWidthWindowSize = rootlessStoreWidthWindowSize,
                            pluginScreenViewModel = pluginScreenViewModel,
                            viewModelStoreOwner = viewModelStoreOwner,
                            onNavigateToExecuteScreen = { pluginId, shouldExecuteImmediately ->
                                navigationBackStack
                                    .add(ExecuteScreenKey(pluginId,shouldExecuteImmediately))
                            },
                            onAbortPluginProcess = { pluginId ->
                                currentExecuteViewModel.abortPluginProcess(pluginId)
                            },
                            onExecuteOneTimePlugin = { pluginId ->
                                currentExecuteViewModel.executePlugin(pluginId)
                            }
                        )
                    }
                    entry<CodeBrickScreenKey>{
                        CodeBrickScreen(
                            contentPaddingValues = contentPadding,
                            codeBrickViewModel = codeBrickViewModel,
                            onDismissCreationMenu = {
                                codeBrickViewModel.setCreationMenuExpanded()
                            }
                        )
                    }
                    entry<SourceScreenKey> {
                        SourceScreen(
                            contentPadding = contentPadding,
                            sourceScreenViewModel = sourceScreenViewModel
                        ){ pluginSource ->
                            marketScreenViewModel.setPluginSourceEndpoint(pluginSource.sourceRemoteEndpoint)
                            marketScreenViewModel.selectPluginSource(pluginSource)
                            navigationBackStack.add(MarketScreenKey)
                        }
                    }
                    entry<MarketScreenKey> {
                        MarketScreen(
                            contentPadding = contentPadding,
                            marketScreenViewModel = marketScreenViewModel,
                            onNavigateToPluginScreen = {
                                navigationBackStack.add(PluginScreenKey)
                            }
                        )
                    }
                    entry<ShellScreenKey> {
                        ShellScreen(
                            contentPaddingValues = contentPadding,
                            shellScreenViewModel = shellScreenViewModel,
                            lazyColumnState = lazyColumnState
                        )
                    }
                    entry<ExecuteScreenKey> { executeScreenKey ->

                        // The overall constructor of ExecuteScreenViewModel
                        val executeScreenViewModel = hiltViewModel<RootlessStoreExecuteScreenViewModel>(key = executeScreenKey.pluginId, viewModelStoreOwner = viewModelStoreOwner)

                        val pluginId = executeScreenKey.pluginId
                        val shouldExecuteImmediately = executeScreenKey.shouldExecuteImmediately

                        Log.d("ExecuteScreenKey.pluginId",pluginId)
                        Log.d("ExecuteScreenKey.shouldExecuteImmediately",shouldExecuteImmediately.toString())

                        // Function debouncing
                        LaunchedEffect(pluginId, shouldExecuteImmediately) {
                            if (shouldExecuteImmediately) {
                                executeScreenViewModel.executePlugin(pluginId)
                            }
                        }

                        ExecuteScreen(
                            contentPaddingValues = contentPadding,
                            executeScreenViewModel = executeScreenViewModel
                        )
                    }
                    entry<SettingScreenKey> {
                        SettingScreen(
                            contentPaddingValues = contentPadding,
                            settingScreenViewModel = settingScreenViewModel,
                            snackBarHostState = snackBarHostState,
                            onThirdPartyNotificationSettingClick = {
                                navigationBackStack.add(ThirdPartyNotificationScreenKey)
                            }
                        )
                    }
                    entry<ThirdPartyNotificationScreenKey> {
                        ThirdPartyNotificationScreen(
                            contentPaddingValues = contentPadding,
                            thirdPartyNotificationScreenViewModel = thirdPartyNotificationScreenViewModel
                        )
                    }
                }
            )

        }
    }
}
