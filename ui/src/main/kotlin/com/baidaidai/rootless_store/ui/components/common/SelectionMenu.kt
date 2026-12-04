@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * 展示一个由调用方提供的入口打开的单选菜单。
 *
 * 组件内部只维护菜单的展开状态：入口调用打开菜单的回调后显示菜单，点击外部关闭菜单。
 * 点击选项时先调用 [onOptionSelected]，再关闭菜单；选择状态由调用方持有并通过
 * [selectedOption] 传入，组件不会自行修改该状态。
 *
 * 菜单按照 [options] 的顺序显示选项，通过 [optionLabel] 生成文字，并使用相等判断
 * 确定选中项。每个选项根据其位置使用对应的菜单形状，相邻选项之间保留间距。
 *
 * 使用时，调用方提供选项列表、当前值、文案转换、选择回调和入口按钮，例如：
 *
 * ```kotlin
 * var selectedOption by remember { mutableStateOf("All") }
 *
 * SelectionMenu(
 *     options = listOf("All", "Apps"),
 *     selectedOption = selectedOption,
 *     optionLabel = { option -> option },
 *     onOptionSelected = { option -> selectedOption = option },
 *     button = { onOpenMenu ->
 *         FilledTonalIconButton(onClick = onOpenMenu) {
 *             Icon(
 *                 painter = painterResource(id = R.drawable.material_symbols_filter_list),
 *                 contentDescription = "Filter"
 *             )
 *         }
 *     }
 * )
 * ```
 *
 * @param T 选项的数据类型，应支持通过相等判断识别当前选项。
 * @param options 按显示顺序排列的可选项列表。
 * @param selectedOption 调用方持有的当前选项。
 * @param optionLabel 将选项转换为菜单显示文字。
 * @param onOptionSelected 用户点击选项时调用，由调用方更新当前选项。
 * @param button 菜单入口组件；调用传入的回调可打开菜单。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
@Composable
fun <T> SelectionMenu(
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    button: @Composable (onOpenMenu: () -> Unit) -> Unit
) {

    var isMenuExpanded by remember { mutableStateOf(false) }

    Box {

        button {

            isMenuExpanded = true

        }

        DropdownMenuPopup(
            expanded = isMenuExpanded,
            onDismissRequest = {

                isMenuExpanded = false

            },
            offset = DpOffset(
                x = 0.dp,
                y = 8.dp
            )
        ) {

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShapes()
            ) {

                options.forEachIndexed { index, option ->

                    DropdownMenuItem(
                        selected = option == selectedOption,
                        shapes = MenuDefaults.itemShape(
                            index = index,
                            count = options.size
                        ),
                        text = {

                            Text(
                                text = optionLabel(option)
                            )

                        },
                        onClick = {

                            onOptionSelected(option)
                            isMenuExpanded = false

                        }
                    )

                    if (index != options.lastIndex) {

                        VerticalSpacer(height = 2.dp)

                    }

                }

            }

        }

    }

}
