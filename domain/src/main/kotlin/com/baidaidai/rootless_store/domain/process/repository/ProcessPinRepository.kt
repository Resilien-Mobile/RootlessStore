package com.baidaidai.rootless_store.domain.process.repository

import kotlinx.coroutines.flow.Flow

/**
 * 保存并观察用户置顶的进程标识。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
interface ProcessPinRepository {

    /**
     * 按置顶顺序持续观察已保存的进程标识。
     *
     * @since 2026-12-05
     * @lastModified 2026-12-05
     */
    fun observePinnedProcessIdentities(): Flow<List<String>>

    /**
     * 添加指定进程标识的置顶记录。
     *
     * @since 2026-12-05
     * @lastModified 2026-12-05
     */
    suspend fun addPinnedProcess(
        processIdentity: String
    )

    /**
     * 删除指定进程标识的置顶记录。
     *
     * @since 2026-12-05
     * @lastModified 2026-12-05
     */
    suspend fun deletePinnedProcess(
        processIdentity: String
    )

}
