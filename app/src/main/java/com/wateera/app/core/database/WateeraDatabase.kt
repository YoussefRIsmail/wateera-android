package com.wateera.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        RoadmapEntity::class,
        MilestoneEntity::class,
        LearningResourceEntity::class,
        NoteEntity::class,
        NoteLinkEntity::class,
        GlobalSearchFtsEntity::class,
        WorshipLogEntity::class,
        PomodoroSessionEntity::class,
        CountdownEntity::class,
        AnnouncementEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WateeraDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun roadmapDao(): RoadmapDao
    abstract fun learningResourceDao(): LearningResourceDao
    abstract fun noteDao(): NoteDao
    abstract fun searchDao(): SearchDao
    abstract fun worshipDao(): WorshipDao
    abstract fun pomodoroDao(): PomodoroDao
    abstract fun countdownDao(): CountdownDao
    abstract fun announcementDao(): AnnouncementDao
}
