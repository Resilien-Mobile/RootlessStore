package com.baidaidai.rootless_store.data.process.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PinnedProcessDao {

    // Create
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPinnedProcess(
        pinnedProcessEntity: PinnedProcessEntity
    )

    // Read
    @Query("SELECT processIdentity FROM PinnedProcessEntity ORDER BY rowid DESC")
    fun observePinnedProcessIdentities(): Flow<List<String>>

    // Delete
    @Query("DELETE FROM PinnedProcessEntity WHERE processIdentity = :processIdentity")
    suspend fun deletePinnedProcess(
        processIdentity: String
    )

}
