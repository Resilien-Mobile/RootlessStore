package com.baidaidai.rootless_store.data.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_6_7 = object : Migration(6, 7) {

    override fun migrate(db: SupportSQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `PinnedProcessEntity` (" +
                "`processIdentity` TEXT NOT NULL, " +
                "PRIMARY KEY(`processIdentity`))"
        )

    }

}
