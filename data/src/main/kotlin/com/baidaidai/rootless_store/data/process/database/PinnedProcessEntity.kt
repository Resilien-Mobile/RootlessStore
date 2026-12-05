package com.baidaidai.rootless_store.data.process.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class PinnedProcessEntity(
    @PrimaryKey
    val processIdentity: String
)
