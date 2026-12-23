package com.baidaidai.rootless_store.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

enum class ExpressiveListItemPosition {
    FIRST,
    MIDDLE,
    LAST,
    SINGLE
}

@Composable
fun getExpressiveListItemContainerShape(): RoundedCornerShape {
    return RoundedCornerShape(4.dp)
}

/**
 * 用于获取：非外包裹任意 Container 的 ListItem 列表 Shape 信息
 *
 * 也就是自组性 ListItems，会基于数组长度和目前 Index 返回四种 Shape 信息
 *
 * @since 2026-10-6
 */
@Composable
fun getExpressiveListItemShape(
    index: Int,
    list: List<*>
): RoundedCornerShape {
    val position = when {
        list.size == 1 -> ExpressiveListItemPosition.SINGLE
        index == 0 -> ExpressiveListItemPosition.FIRST
        index == list.lastIndex -> ExpressiveListItemPosition.LAST
        else -> ExpressiveListItemPosition.MIDDLE
    }

    return getExpressiveListItemShape(
        position = position
    )
}

/** 无列表数据时，根据组件在组合中的位置获取圆角。 */
@Composable
fun getExpressiveListItemShape(
    position: ExpressiveListItemPosition
): RoundedCornerShape {
    return when (position) {
        ExpressiveListItemPosition.SINGLE -> RoundedCornerShape(16.dp)

        ExpressiveListItemPosition.FIRST -> RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp
        )

        ExpressiveListItemPosition.LAST -> RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 4.dp,
            bottomStart = 16.dp,
            bottomEnd = 16.dp
        )

        ExpressiveListItemPosition.MIDDLE -> RoundedCornerShape(4.dp)
    }
}