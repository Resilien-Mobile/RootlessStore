package com.baidaidai.rootless_store.data.process.repository

import com.baidaidai.rootless_store.data.database.RootlessStoreDatabase
import com.baidaidai.rootless_store.data.process.database.PinnedProcessEntity
import com.baidaidai.rootless_store.domain.process.repository.ProcessPinRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * 使用 Room 保存按置顶顺序排列的进程标识。
 *
 * @since 2026-12-05
 * @lastModified 2026-12-05
 */
class ProcessPinRepositoryImpl @Inject constructor(
    rootlessStoreDatabase: RootlessStoreDatabase
) : ProcessPinRepository {

    private val pinnedProcessDao = rootlessStoreDatabase.pinnedProcessDao()

    // Create
    override suspend fun addPinnedProcess(
        processIdentity: String
    ) {

        pinnedProcessDao.insertPinnedProcess(
            pinnedProcessEntity = PinnedProcessEntity(
                processIdentity = processIdentity
            )
        )

    }

    // Update

    // Read
    override fun observePinnedProcessIdentities(): Flow<List<String>> =
        pinnedProcessDao.observePinnedProcessIdentities()

    // Delete
    override suspend fun deletePinnedProcess(
        processIdentity: String
    ) {

        pinnedProcessDao.deletePinnedProcess(
            processIdentity = processIdentity
        )

    }

}
