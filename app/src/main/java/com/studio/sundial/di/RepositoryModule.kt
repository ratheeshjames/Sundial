package com.studio.sundial.di

import android.content.Context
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
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.BotanicalRepository
import com.studio.sundial.data.repository.ScheduleRepository
import com.studio.sundial.data.repository.SessionTelemetryRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.domain.audio.ProceduralAmbientAudioEngine
import com.studio.sundial.domain.parser.NaturalLanguageTaskParser
import com.studio.sundial.domain.portability.DataPortabilityManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        @ApplicationContext context: Context,
        json: Json
    ): UserPreferencesRepository = UserPreferencesRepository(context, json)

    @Provides
    @Singleton
    fun provideNaturalLanguageTaskParser(): NaturalLanguageTaskParser = NaturalLanguageTaskParser()

    @Provides
    @Singleton
    fun provideProceduralAmbientAudioEngine(): ProceduralAmbientAudioEngine =
        ProceduralAmbientAudioEngine()

    @Provides
    @Singleton
    fun provideBotanicalRepository(
        database: SundialDatabase,
        botanicalDao: BotanicalDao,
        groupDao: GroupDao
    ): BotanicalRepository = BotanicalRepository(database, botanicalDao, groupDao)

    @Provides
    @Singleton
    fun provideTaskRepository(
        database: SundialDatabase,
        folderDao: FolderDao,
        projectDao: ProjectDao,
        tagDao: TagDao,
        taskDao: TaskDao,
        subtaskDao: SubtaskDao,
        parser: NaturalLanguageTaskParser,
        botanicalRepository: BotanicalRepository
    ): TaskRepository = TaskRepository(
        database = database,
        folderDao = folderDao,
        projectDao = projectDao,
        tagDao = tagDao,
        taskDao = taskDao,
        subtaskDao = subtaskDao,
        parser = parser,
        botanicalRepository = botanicalRepository
    )

    @Provides
    @Singleton
    fun provideSessionTelemetryRepository(
        database: SundialDatabase,
        sessionDao: SessionDao,
        projectDao: ProjectDao,
        taskDao: TaskDao,
        botanicalRepository: BotanicalRepository
    ): SessionTelemetryRepository = SessionTelemetryRepository(
        database = database,
        sessionDao = sessionDao,
        projectDao = projectDao,
        taskDao = taskDao,
        botanicalRepository = botanicalRepository
    )

    @Provides
    @Singleton
    fun provideScheduleRepository(
        scheduleDao: ScheduleDao,
        sessionDao: SessionDao
    ): ScheduleRepository = ScheduleRepository(scheduleDao, sessionDao)

    @Provides
    @Singleton
    fun provideDataPortabilityManager(
        database: SundialDatabase,
        json: Json
    ): DataPortabilityManager = DataPortabilityManager(database, json)
}
