package com.baidaidai.rootless_store.data.di

import android.content.Context
import androidx.room.Room
import com.baidaidai.rootless_store.data.assistant.database.AssistantProviderDatabaseCallback
import com.baidaidai.rootless_store.data.database.RootlessStoreDatabase
import com.baidaidai.rootless_store.data.database.migration.MIGRATION_1_2
import com.baidaidai.rootless_store.data.database.migration.MIGRATION_2_3
import com.baidaidai.rootless_store.data.database.migration.MIGRATION_3_4
import com.baidaidai.rootless_store.data.database.migration.MIGRATION_4_5
import com.baidaidai.rootless_store.data.database.migration.MIGRATION_5_6
import com.baidaidai.rootless_store.data.database.migration.MIGRATION_6_7
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseHiltModule {
    @Provides
    @Singleton
    fun provideRootlessStoreDatabase(
        @ApplicationContext
        context: Context
    ): RootlessStoreDatabase{
        return Room.databaseBuilder(
            context = context,
            klass = RootlessStoreDatabase::class.java,
            name = "RootlessStoreDataBase"
        )
            .addCallback(AssistantProviderDatabaseCallback)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            .build()
    }

}
