@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.baidaidai.rootless_store.ui.components.common

import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * 展示由组件维护选中状态的单选菜单。
 *
 * 调用方负责创建菜单入口和共同的锚点，持有展开状态，并处理关闭请求。
 * 菜单默认选中列表中的第一项；点击选项时更新内部选中状态并调用 [onItemSelected]，
 * 是否关闭菜单由调用方决定。列表内容变化时，内部选中状态重置为第一项。
 *
 * 菜单按 [itemList] 的顺序显示选项，通过 [itemText] 生成文字。
 * 默认使用选项的 `toString()`，需要自定义文案时可传入 [itemText]。
 * 每个选项根据位置使用对应的菜单形状，相邻选项之间保留间距。
 *
 * 例如，调用方可在同一个 Box 中组合入口与菜单：
 *
 * ```kotlin
 * var isMenuExpanded by remember { mutableStateOf(false) }
 * var selectedFilter by remember { mutableStateOf("All") }
 *
 * Box {
 *     IconButton(
 *         onClick = { isMenuExpanded = true }
 *     ) {
 *         Icon(
 *             painter = painterResource(id = R.drawable.material_symbols_filter_list),
 *             contentDescription = "Filter"
 *         )
 *     }
 *
 *     SelectionMenu(
 *         expanded = isMenuExpanded,
 *         onDismissRequest = { isMenuExpanded = false },
 *         itemList = listOf("All", "Apps"),
 *         onItemSelected = { item ->
 *             selectedFilter = item
 *             isMenuExpanded = false
 *         }
 *     )
 * }
 * ```
 *
 * @param T 选项的数据类型。
 * @param expanded 是否显示菜单。
 * @param onDismissRequest 点击菜单外部或请求关闭时调用。
 * @param itemList 按显示顺序排列的可选项列表。
 * @param onItemSelected 用户点击选项时调用；实际业务状态和关闭行为由调用方处理。
 * @param offset 菜单相对于入口锚点的偏移，默认不偏移。
 * @param itemText 将选项转换为显示文字，默认使用选项的 `toString()`。
 * @param anchorPosition 菜单的定位方式，默认优先显示在锚点下方；自定义定位需自行处理偏移。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-05
 */
@Composable
fun <T> SelectionMenu(
    expanded: Boolean,
    itemList: List<T>,
    onDismissRequest: () -> Unit = {},
    onItemSelected: (T) -> Unit = {},
    offset: DpOffset = DpOffset.Zero,
    itemText: (T) -> String = { it.toString() },
    anchorPosition: MenuAnchorPosition = MenuAnchorPosition.Below
) {

    var selectedItemIndex by rememberSaveable(itemList) { mutableIntStateOf(0) }

    SelectionMenuContent(
        expanded = expanded,
        itemList = itemList,
        onDismissRequest = onDismissRequest,
        isItemSelected = { index, _ ->

            index == selectedItemIndex

        },
        onItemSelected = { index, item ->

            selectedItemIndex = index
            onItemSelected(item)

        },
        offset = offset,
        itemText = itemText,
        anchorPosition = anchorPosition
    )

}

/**
 * 展示由调用方控制选中状态的单选菜单。
 *
 * 组件根据 [selectedItem] 标记选项，点击时只调用 [onItemSelected]，不会自行更新
 * 选中状态或关闭菜单。调用方负责保存当前选项，并通过回调更新它。
 *
 * @param T 选项的数据类型，应支持通过相等判断识别当前选项。
 * @param expanded 是否显示菜单。
 * @param itemList 按显示顺序排列的可选项列表。
 * @param selectedItem 调用方持有的当前选项。
 * @param onDismissRequest 点击菜单外部或请求关闭时调用。
 * @param onItemSelected 用户点击选项时调用，由调用方处理状态和关闭行为。
 * @param offset 菜单相对于入口锚点的偏移，默认不偏移。
 * @param itemText 将选项转换为显示文字，默认使用选项的 `toString()`。
 * @param anchorPosition 菜单的定位方式，默认优先显示在锚点下方；自定义定位需自行处理偏移。
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
@Composable
fun <T> SelectionMenu(
    expanded: Boolean,
    itemList: List<T>,
    selectedItem: T,
    onDismissRequest: () -> Unit = {},
    onItemSelected: (T) -> Unit = {},
    offset: DpOffset = DpOffset.Zero,
    itemText: (T) -> String = { it.toString() },
    anchorPosition: MenuAnchorPosition = MenuAnchorPosition.Below
) {

    SelectionMenuContent(
        expanded = expanded,
        itemList = itemList,
        onDismissRequest = onDismissRequest,
        isItemSelected = { _, item ->

            item == selectedItem

        },
        onItemSelected = { _, item ->

            onItemSelected(item)

        },
        offset = offset,
        itemText = itemText,
        anchorPosition = anchorPosition
    )

}

/**
 * 渲染两个单选菜单重载共用的菜单与选项。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
@Composable
private fun <T> SelectionMenuContent(
    expanded: Boolean,
    itemList: List<T>,
    onDismissRequest: () -> Unit,
    isItemSelected: (Int, T) -> Boolean,
    onItemSelected: (Int, T) -> Unit,
    offset: DpOffset,
    itemText: (T) -> String,
    anchorPosition: MenuAnchorPosition
) {

    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
            dropdownMenuAnchorPosition = anchorPosition,
            offset = offset
        )
    ) {

        DropdownMenuGroup(
            shapes = MenuDefaults.groupShapes()
        ) {

            itemList.forEachIndexed { index, item ->

                DropdownMenuItem(
                    selected = isItemSelected(index, item),
                    shapes = MenuDefaults.itemShape(
                        index = index,
                        count = itemList.size
                    ),
                    text = {

                        Text(
                            text = itemText(item)
                        )

                    },
                    onClick = {

                        onItemSelected(index, item)

                    }
                )

                if (index != itemList.lastIndex) {

                    VerticalSpacer(height = 2.dp)

                }

            }

        }

    }

}
