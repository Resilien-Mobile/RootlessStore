package com.baidaidai.rootless_store.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

/**
 * 构造页面前进时的滑动与淡入淡出过渡。
 *
 * @since 2026-12-12
 * @lastModified 2026-12-12
 */
internal fun rootlessStoreForwardTransition(): ContentTransform {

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
 * 构造页面返回时的滑动与淡入淡出过渡，供普通返回和预测性返回使用。
 *
 * @since 2026-12-12
 * @lastModified 2026-12-12
 */
internal fun rootlessStoreBackTransition(): ContentTransform {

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
