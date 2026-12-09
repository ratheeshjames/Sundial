package com.studio.sundial.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        FolderEntity::class,
        ProjectEntity::class,
        TagEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        TaskTagCrossRef::class,
        PomodoroSessionEntity::class,
        ScheduleBlockEntity::class,
        BotanicalStateEntity::class,
        SunlightOrbEntity::class,
        BotanicalLogEntity::class,
        FocusGroupEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(SundialTypeConverters::class)
abstract class SundialDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun projectDao(): ProjectDao
    abstract fun tagDao(): TagDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun sessionDao(): SessionDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun botanicalDao(): BotanicalDao
    abstract fun groupDao(): GroupDao
}
