package com.baidaidai.rootless_store.ui.navigation.model

import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.ui.navigation.`interface`.RootlessNavigationKey
import kotlinx.serialization.Serializable

/**
 * 携带所选进程信息的详情页导航键。
 *
 * @since 2026-12-12
 * @lastModified 2026-12-12
 */
@Serializable
data class ProcessDetailsScreenKey(
    val processInfo: ProcessInfo
) : RootlessNavigationKey
