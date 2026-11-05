package com.taskcall.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTaskCallDatabase(
        @ApplicationContext context: Context
    ): TaskCallDatabase {
        return Room.databaseBuilder(
            context,
            TaskCallDatabase::class.java,
            "taskcall_database.db"
        ).fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideTaskDao(database: TaskCallDatabase): TaskDao {
        return database.taskDao()
    }
}

