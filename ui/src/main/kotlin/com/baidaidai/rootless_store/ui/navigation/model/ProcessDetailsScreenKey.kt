package com.baidaidai.rootless_store.ui.navigation.model

import com.baidaidai.rootless_store.ui.navigation.`interface`.RootlessNavigationKey
import kotlinx.serialization.Serializable

/**
 * 只携带 PID 的详情页导航键，进程信息在进入目标页面后按需查询。
 *
 * @property pid 要查看详情的进程 PID。
 * @since 2026-12-12
 * @lastModified 2026-12-22
 */
@Serializable
data class ProcessDetailsScreenKey(
    val pid: Int
) : RootlessNavigationKey
