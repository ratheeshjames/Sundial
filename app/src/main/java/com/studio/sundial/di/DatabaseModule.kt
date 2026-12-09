package com.studio.sundial.di

import android.content.Context
import androidx.room.Room
import com.studio.sundial.data.local.BotanicalDao
import com.studio.sundial.data.local.FolderDao
import com.studio.sundial.data.local.GroupDao
import com.studio.sundial.data.local.ProjectDao
import com.studio.sundial.data.local.ScheduleDao
import com.studio.sundial.data.local.SessionDao
import com.studio.sundial.data.local.SubtaskDao
import com.studio.sundial.data.local.SundialDatabase
import com.studio.sundial.data.local.TagDao
import com.studio.sundial.data.local.TaskDao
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
    fun provideSundialDatabase(
        @ApplicationContext context: Context
    ): SundialDatabase = Room.databaseBuilder(
        context,
        SundialDatabase::class.java,
        "sundial_offline_studio.db"
    )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    @Provides
    fun provideFolderDao(database: SundialDatabase): FolderDao = database.folderDao()

    @Provides
    fun provideProjectDao(database: SundialDatabase): ProjectDao = database.projectDao()

    @Provides
    fun provideTagDao(database: SundialDatabase): TagDao = database.tagDao()

    @Provides
    fun provideTaskDao(database: SundialDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideSubtaskDao(database: SundialDatabase): SubtaskDao = database.subtaskDao()

    @Provides
    fun provideSessionDao(database: SundialDatabase): SessionDao = database.sessionDao()

    @Provides
    fun provideScheduleDao(database: SundialDatabase): ScheduleDao = database.scheduleDao()

    @Provides
    fun provideBotanicalDao(database: SundialDatabase): BotanicalDao = database.botanicalDao()

    @Provides
    fun provideGroupDao(database: SundialDatabase): GroupDao = database.groupDao()
}
