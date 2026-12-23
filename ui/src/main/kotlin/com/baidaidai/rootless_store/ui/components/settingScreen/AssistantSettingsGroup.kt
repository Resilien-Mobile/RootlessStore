package com.baidaidai.rootless_store.ui.components.settingScreen

import androidx.collection.intListOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.baidaidai.rootless_store.domain.assistant.model.AssistantProvider
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.components.common.VerticalSpacer
import com.baidaidai.rootless_store.ui.theme.ExpressiveListItemPosition
import com.baidaidai.rootless_store.ui.theme.getExpressiveListItemShape
import com.baidaidai.rootless_store.ui.theme.getListItemColors
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme
import com.baidaidai.rootless_store.ui.model.RootlessStoreSettingScreenUiState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AssistantSettingsGroup(
    assistantProvider: AssistantProvider,
    savedApiKey: String?,
    savedAssistantEndpoint: String?,
    savedAssistantModelName: String?,
    settingScreenUiState: RootlessStoreSettingScreenUiState,
    onAssistantProviderSelected: (AssistantProvider) -> Unit,
    onAssistantConfigSubmit: (String, String?, String?, () -> Unit) -> Unit,
    onMenuExpandedChange: (Boolean) -> Unit,
    onApiKeyFocusedChange: (Boolean) -> Unit,
    onApiKeyVisibleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {

    // 配置草稿与已提交的值
    var apiKey by remember(assistantProvider) { mutableStateOf(savedApiKey.orEmpty()) }
    var submittedApiKey by remember(assistantProvider) { mutableStateOf(savedApiKey.orEmpty()) }
    var assistantEndpoint by remember(assistantProvider) { mutableStateOf(savedAssistantEndpoint.orEmpty()) }
    var submittedAssistantEndpoint by remember(assistantProvider) { mutableStateOf(savedAssistantEndpoint.orEmpty()) }
    var assistantModelName by remember(assistantProvider) { mutableStateOf(savedAssistantModelName.orEmpty()) }
    var submittedAssistantModelName by remember(assistantProvider) { mutableStateOf(savedAssistantModelName.orEmpty()) }
    val isCustomAssistantProvider = assistantProvider == AssistantProvider.CUSTOM

    /**
     * 判断提交按钮是否可以使用。
     *
     * 密钥变化时允许提交；自定义提供商还会检查端点和模型名称。
     * 所有相关字段均未变化时，不允许重复提交。
     *
     * @return 有未提交的配置变化时返回 `true`，否则返回 `false`。
     */
    fun canSubmitButtonUse(): Boolean {

        // 所有提供商的密钥发生变化时，都允许提交。
        if (apiKey != submittedApiKey) {
            return true
        }

        // 非自定义提供商只需比较密钥，无需检查端点和模型名称。
        if (!isCustomAssistantProvider) {
            return false
        }

        // 自定义提供商的端点发生变化时，允许提交。
        if (assistantEndpoint != submittedAssistantEndpoint) {
            return true
        }

        // 自定义提供商的模型名称发生变化时，允许提交。
        if (assistantModelName != submittedAssistantModelName) {
            return true
        }

        // 相关字段均未变化，无需重复提交。
        return false

    }

    // 测量与菜单定位
    var providerHeight by remember { mutableIntStateOf(0) }
    val providerHeightDp = with(LocalDensity.current) { providerHeight.toDp() }
    val focusManager = LocalFocusManager.current
    val popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
        dropdownMenuAnchorPosition = MenuAnchorPosition.Custom(
            xCandidates = { anchorBounds, _, menuSize ->
                intListOf(
                    anchorBounds.right - menuSize.width
                )
            },
            yCandidates = { anchorBounds, _, _ ->
                intListOf(
                    anchorBounds.bottom
                )
            }
        ),
        offset = DpOffset(
            x = 0.dp,
            y = 4.dp
        )
    )

    // String Resource
    val locallyLabel = stringResource(id = R.string.setting_screen_assistant_locally)
    val apiKeyDescription = stringResource(id = R.string.setting_screen_assistant_api_key_placeholder)
    val assistantProviderNameMap = mapOf(
        AssistantProvider.LOCALLY to locallyLabel,
        AssistantProvider.OPEN_AI to "OpenAI",
        AssistantProvider.DEEP_SEEK to "DeepSeek",
        AssistantProvider.CUSTOM to stringResource(id = R.string.setting_screen_assistant_custom)
    )
    val assistantProviderName = assistantProviderNameMap.getValue(
        key = assistantProvider
    )

    // UI 区域
    Column(modifier = modifier) {
        // 提供商菜单
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    providerHeight = size.height
                }
        ) {
            ListItem(
                headlineContent = {
                    Text(text = stringResource(id = R.string.setting_screen_assistant_provider))
                },
                supportingContent = {
                    Text(text = assistantProviderName)
                },
                leadingContent = {
                    Icon(
                        painter = painterResource(id = R.drawable.material_symbols_neurology),
                        contentDescription = null
                    )
                },
                trailingContent = {
                    Icon(
                        painter = painterResource(id = R.drawable.material_symbols_arrow_drop_down),
                        contentDescription = null
                    )
                },
                colors = getListItemColors(),
                modifier = Modifier
                    .clip(
                        shape = getExpressiveListItemShape(
                            position = if (assistantProvider == AssistantProvider.LOCALLY) {
                                ExpressiveListItemPosition.SINGLE
                            } else {
                                ExpressiveListItemPosition.FIRST
                            }
                        )
                    )
                    .clickable { onMenuExpandedChange(true) }
            )
            DropdownMenuPopup(
                expanded = settingScreenUiState.isMenuExpanded,
                onDismissRequest = { onMenuExpandedChange(false) },
                popupPositionProvider = popupPositionProvider
            ) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShapes()
                ) {
                    AssistantProvider.entries.forEachIndexed { index, option ->
                        DropdownMenuItem(
                            checked = assistantProvider == option,
                            onCheckedChange = {
                                onMenuExpandedChange(false)
                                if (assistantProvider != option) {
                                    onAssistantProviderSelected(option)
                                }
                            },
                            text = {
                                Text(
                                    text = assistantProviderNameMap.getValue(
                                        key = option
                                    )
                                )
                            },
                            shapes = MenuDefaults.itemShape(
                                index = index,
                                count = AssistantProvider.entries.size
                            )
                        )
                    }
                }
            }
        }

        // 密钥输入
        AnimatedVisibility(
            visible = assistantProvider != AssistantProvider.LOCALLY,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                expandFrom = Alignment.Top
            ) + fadeIn(),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                shrinkTowards = Alignment.Top
            ) + fadeOut()
        ) {
            Column {
                VerticalSpacer(height = 2.dp)

                Column(
                    modifier = Modifier
                        .clip(
                            shape = getExpressiveListItemShape(
                                position = ExpressiveListItemPosition.LAST
                            )
                        )
                        .background(color = getListItemColors().containerColor)
                ) {
                    if (isCustomAssistantProvider) {
                        AssistantSettingsInputField(
                            value = assistantEndpoint,
                            onValueChange = { value -> assistantEndpoint = value },
                            placeholder = stringResource(id = R.string.setting_screen_assistant_endpoint_placeholder),
                            keyboardType = KeyboardType.Uri,
                            modifier = Modifier.heightIn(min = providerHeightDp)
                        )
                        HorizontalDivider()
                    }

                    BasicTextField(
                        value = if (settingScreenUiState.isApiKeyFocused || settingScreenUiState.isApiKeyVisible) apiKey else "",
                        onValueChange = { value ->
                            apiKey = value
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = providerHeightDp)
                            .onFocusChanged { focusState ->
                                onApiKeyFocusedChange(focusState.isFocused)
                            }
                            .semantics {
                                contentDescription = apiKeyDescription
                            },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        cursorBrush = SolidColor(value = MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        visualTransformation = if (settingScreenUiState.isApiKeyVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        decorationBox = { innerTextField ->
                            ListItem(
                                headlineContent = {
                                    Box {
                                        if ((!settingScreenUiState.isApiKeyFocused && !settingScreenUiState.isApiKeyVisible) || apiKey.isEmpty()) {
                                            Text(
                                                text = stringResource(
                                                    id = if (assistantProvider == AssistantProvider.DEEP_SEEK) {
                                                        R.string.setting_screen_deepseek_api_key_placeholder
                                                    } else {
                                                        R.string.setting_screen_openai_api_key_placeholder
                                                    }
                                                ),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                colors = getListItemColors()
                            )
                        }
                    )

                    HorizontalDivider()

                    if (isCustomAssistantProvider) {
                        AssistantSettingsInputField(
                            value = assistantModelName,
                            onValueChange = { value -> assistantModelName = value },
                            placeholder = stringResource(id = R.string.setting_screen_assistant_model_placeholder),
                            keyboardType = KeyboardType.Text,
                            modifier = Modifier.heightIn(min = providerHeightDp)
                        )
                        HorizontalDivider()
                    }

                    // 密钥显示和提交
                    ListItem(
                        headlineContent = {
                            Text(
                                text = stringResource(id = R.string.setting_screen_assistant_api_key_show),
                                modifier = Modifier.offset(x = (-27).dp)
                            )
                        },
                        leadingContent = {
                            Checkbox(
                                checked = settingScreenUiState.isApiKeyVisible,
                                onCheckedChange = onApiKeyVisibleChange,
                                modifier = Modifier.offset(x = (-15).dp)
                            )
                        },
                        trailingContent = {
                            Button(
                                onClick = {
                                    // 保存提交时的快照，避免异步保存期间继续编辑导致已提交状态错误。
                                    val submittedKey = apiKey
                                    val submittedEndpoint = assistantEndpoint
                                    val submittedModel = assistantModelName
                                    onAssistantConfigSubmit(
                                        submittedKey,
                                        if (isCustomAssistantProvider) submittedEndpoint else null,
                                        if (isCustomAssistantProvider) submittedModel else null
                                    ) {
                                        submittedApiKey = submittedKey
                                        submittedAssistantEndpoint = submittedEndpoint
                                        submittedAssistantModelName = submittedModel
                                        focusManager.clearFocus()
                                    }
                                },
                                enabled = canSubmitButtonUse()
                            ) {
                                Text(text = stringResource(id = R.string.setting_screen_assistant_api_key_submit_button))
                            }
                        },
                        colors = getListItemColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantSettingsInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier
) {

    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = placeholder
            },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        cursorBrush = SolidColor(value = MaterialTheme.colorScheme.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() }
        ),
        decorationBox = { innerTextField ->
            ListItem(
                headlineContent = {
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                        innerTextField()
                    }
                },
                colors = getListItemColors()
            )
        }
    )

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun AssistantSettingsGroupPreview() {

    RootlessStoreTheme {
        Column {
            AssistantSettingsGroup(
                assistantProvider = AssistantProvider.LOCALLY,
                savedApiKey = null,
                savedAssistantEndpoint = null,
                savedAssistantModelName = null,
                settingScreenUiState = RootlessStoreSettingScreenUiState(),
                onAssistantProviderSelected = {},
                onAssistantConfigSubmit = { _, _, _, _ -> },
                onMenuExpandedChange = {},
                onApiKeyFocusedChange = {},
                onApiKeyVisibleChange = {}
            )
            VerticalSpacer(height = 12.dp)
            AssistantSettingsGroup(
                assistantProvider = AssistantProvider.DEEP_SEEK,
                savedApiKey = "",
                savedAssistantEndpoint = null,
                savedAssistantModelName = null,
                settingScreenUiState = RootlessStoreSettingScreenUiState(),
                onAssistantProviderSelected = {},
                onAssistantConfigSubmit = { _, _, _, _ -> },
                onMenuExpandedChange = {},
                onApiKeyFocusedChange = {},
                onApiKeyVisibleChange = {}
            )
        }
    }

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
private fun CustomAssistantSettingsGroupPreview() {

    RootlessStoreTheme {
        AssistantSettingsGroup(
            assistantProvider = AssistantProvider.CUSTOM,
            savedApiKey = "",
            savedAssistantEndpoint = null,
            savedAssistantModelName = null,
            settingScreenUiState = RootlessStoreSettingScreenUiState(),
            onAssistantProviderSelected = {},
            onAssistantConfigSubmit = { _, _, _, _ -> },
            onMenuExpandedChange = {},
            onApiKeyFocusedChange = {},
            onApiKeyVisibleChange = {}
        )
    }

}
