@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.processManager

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.baidaidai.rootless_store.ui.R
import com.baidaidai.rootless_store.ui.theme.RootlessStoreTheme

/**
 * 展示进程名称或 PID 搜索框，输入通过回调上抛。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@Composable
fun ProcessManagerSearchField(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChanged,
        singleLine = true,
        placeholder = {

            Text(
                text = stringResource(R.string.process_manager_search_placeholder)
            )

        },
        leadingIcon = {

            Icon(
                painter = painterResource(id = R.drawable.material_symbols_search),
                contentDescription = null
            )

        },
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = modifier.fillMaxWidth()
    )

}

/**
 * 预览进程搜索框。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@PreviewLightDark
@Composable
private fun ProcessManagerSearchFieldPreview() {

    RootlessStoreTheme {

        ProcessManagerSearchField(
            searchQuery = "",
            onSearchQueryChanged = {}
        )

    }

}
