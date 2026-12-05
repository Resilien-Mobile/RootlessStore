package com.baidaidai.rootless_store.ui.layout.assistantSetup

import androidx.compose.ui.res.stringResource
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.core.i18n.icuString

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.baidaidai.rootless_store.ui.components.assistantSetup.AssistantSetupBottomBar
import com.baidaidai.rootless_store.ui.components.assistantSetup.AssistantSetupErrorDialog
import com.baidaidai.rootless_store.ui.components.assistantSetup.AssistantSetupModelPage
import com.baidaidai.rootless_store.ui.components.assistantSetup.AssistantSetupTopBar
import com.baidaidai.rootless_store.ui.components.assistantSetup.AssistantSetupSummaryPage
import com.baidaidai.rootless_store.ui.components.assistantSetup.AssistantSetupWelcomePage
import com.baidaidai.rootless_store.ui.model.AssistantSetupViewModel
import kotlinx.serialization.Serializable
import kotlinx.coroutines.delay

/**
 * Assistant 引导欢迎页的导航键。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Serializable
private data object AssistantSetupWelcomeKey : NavKey

/**
 * Assistant 引导模型选择页的导航键。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Serializable
private data object AssistantSetupModelKey : NavKey

/**
 * Assistant 引导能力说明页的导航键。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Serializable
private data object AssistantSetupSummaryKey : NavKey

/**
 * 编排 Assistant 引导导航、模型选择、倒计时和完成后的退出流程。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
@Composable
fun AssistantSetupActivityLayout(
    onFinish: () -> Unit,
    assistantSetupViewModel: AssistantSetupViewModel = hiltViewModel()
) {

    // State
    val assistantSetupUiState by assistantSetupViewModel.uiState.collectAsState()
    var modelSelectionCountdownSeconds by remember { mutableIntStateOf(3) }
    var assistantSetupError by remember { mutableStateOf<AssistantError?>(null) }

    // Navigation
    val assistantSetupBackStack = rememberNavBackStack(AssistantSetupWelcomeKey)
    val currentAssistantSetupPage = assistantSetupBackStack.last()

    // Model File Picker
    val assistantModelFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { modelUri ->

        modelUri?.let(assistantSetupViewModel::importModel)

    }

    // Navigate Back
    /**
     * 返回上一个引导页面；处于首页时关闭引导。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    fun navigateBack() {

        if (assistantSetupBackStack.size > 1) {
            assistantSetupBackStack.removeLastOrNull()
        } else {
            onFinish()
        }

    }

    // Top Bar State
    val assistantSetupStepText = when (currentAssistantSetupPage) {
        AssistantSetupWelcomeKey -> "1 / 3"
        AssistantSetupModelKey -> "2 / 3"
        else -> "3 / 3"
    }

    // Bottom Bar State
    val assistantSetupButtonText = when {
        currentAssistantSetupPage == AssistantSetupSummaryKey -> stringResource(R.string.assistant_setup_bottom_bar_finish)
        currentAssistantSetupPage != AssistantSetupModelKey -> stringResource(R.string.assistant_setup_bottom_bar_continue)
        modelSelectionCountdownSeconds > 0 -> icuString(R.string.assistant_setup_bottom_bar_countdown, mapOf("seconds" to modelSelectionCountdownSeconds))
        assistantSetupUiState.isImportingModel -> stringResource(R.string.assistant_setup_bottom_bar_importing)
        assistantSetupUiState.isModelReady -> stringResource(R.string.assistant_setup_bottom_bar_continue)
        assistantSetupUiState.isModelImportFailed -> stringResource(R.string.assistant_setup_bottom_bar_reselect)
        else -> stringResource(R.string.assistant_setup_bottom_bar_select)
    }
    val isAssistantSetupButtonEnabled =
        !assistantSetupUiState.isImportingModel &&
            !assistantSetupUiState.isSaving &&
            (currentAssistantSetupPage != AssistantSetupModelKey || modelSelectionCountdownSeconds == 0)

    // Bottom Bar Action
    /**
     * 根据当前页面继续引导、选择模型或保存完成状态。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    fun continueAssistantSetup() {

        when (currentAssistantSetupPage) {
            AssistantSetupWelcomeKey -> assistantSetupBackStack.add(
                element = AssistantSetupModelKey
            )

            AssistantSetupModelKey -> {
                if (assistantSetupUiState.isModelReady) {
                    assistantSetupBackStack.add(
                        element = AssistantSetupSummaryKey
                    )
                } else {
                    assistantModelFilePicker.launch(arrayOf("*/*"))
                }
            }

            AssistantSetupSummaryKey -> assistantSetupViewModel.completeSetup()
        }

    }

    // Launched
    LaunchedEffect(key1 = assistantSetupViewModel) {

        assistantSetupViewModel.assistantSetupError.collect { assistantError ->

            assistantSetupError = assistantError

        }

    }

    LaunchedEffect(key1 = currentAssistantSetupPage) {

        if (currentAssistantSetupPage == AssistantSetupModelKey) {
            modelSelectionCountdownSeconds = 3
            while (modelSelectionCountdownSeconds > 0) {
                delay(timeMillis = 1000L)
                modelSelectionCountdownSeconds -= 1
            }
        }

    }

    // 保存引导完成状态后才关闭 Activity。
    LaunchedEffect(
        key1 = assistantSetupUiState.isCompleted
    ) {

        if (assistantSetupUiState.isCompleted) {
            onFinish()
        }

    }

    Scaffold(
        contentWindowInsets = WindowInsets(
            left = 0,
            top = 0,
            right = 0,
            bottom = 0
        ),
        topBar = {

            AssistantSetupTopBar(
                stepText = assistantSetupStepText,
                onBack = ::navigateBack
            )

        },
        bottomBar = {

            AssistantSetupBottomBar(
                buttonText = assistantSetupButtonText,
                isButtonEnabled = isAssistantSetupButtonEnabled,
                isSaving = assistantSetupUiState.isSaving,
                onClick = ::continueAssistantSetup
            )

        }
    ) { contentPadding ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = contentPadding)
        ) {
            NavDisplay(
                backStack = assistantSetupBackStack,
                onBack = ::navigateBack,
                modifier = Modifier
                    .widthIn(max = 608.dp)
                    .fillMaxSize(),
                transitionSpec = {

                    assistantSetupForwardTransition()

                },
                popTransitionSpec = {

                    assistantSetupBackTransition()

                },
                entryProvider = entryProvider {
                    entry<AssistantSetupWelcomeKey> {
                        AssistantSetupWelcomePage()
                    }
                    entry<AssistantSetupModelKey> {
                        AssistantSetupModelPage(
                            isImportingModel = assistantSetupUiState.isImportingModel,
                            isModelReady = assistantSetupUiState.isModelReady,
                            isModelImportFailed = assistantSetupUiState.isModelImportFailed
                        )
                    }
                    entry<AssistantSetupSummaryKey> {
                        AssistantSetupSummaryPage()
                    }
                }
            )
        }
    }

    // Error Dialog
    assistantSetupError?.let { assistantError ->

        AssistantSetupErrorDialog(
            assistantError = assistantError,
            onDismiss = {

                assistantSetupError = null

            }
        )

    }

}

/**
 * 构造引导页面前进时的滑动与淡入淡出过渡。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
private fun assistantSetupForwardTransition(): ContentTransform {

    return (
        slideInHorizontally(
            animationSpec = tween(durationMillis = 300)
        ) { fullWidth ->

            fullWidth / 5

        } + fadeIn(
            animationSpec = tween(durationMillis = 300)
        )
    ) togetherWith (
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 300)
        ) { fullWidth ->

            -fullWidth / 8

        } + fadeOut(
            animationSpec = tween(durationMillis = 220)
        )
    )

}

/**
 * 构造引导页面返回时的滑动与淡入淡出过渡。
 *
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
private fun assistantSetupBackTransition(): ContentTransform {

    return (
        slideInHorizontally(
            animationSpec = tween(durationMillis = 300)
        ) { fullWidth ->

            -fullWidth / 5

        } + fadeIn(
            animationSpec = tween(durationMillis = 300)
        )
    ) togetherWith (
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 300)
        ) { fullWidth ->

            fullWidth / 8

        } + fadeOut(
            animationSpec = tween(durationMillis = 220)
        )
    )

}
