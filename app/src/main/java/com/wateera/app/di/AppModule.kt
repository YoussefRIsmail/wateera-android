package com.wateera.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wateera.app.core.database.AnnouncementDao
import com.wateera.app.core.database.CountdownDao
import com.wateera.app.core.database.HabitDao
import com.wateera.app.core.database.LearningResourceDao
import com.wateera.app.core.database.NoteDao
import com.wateera.app.core.database.PomodoroDao
import com.wateera.app.core.database.RoadmapDao
import com.wateera.app.core.database.SearchDao
import com.wateera.app.core.database.TaskDao
import com.wateera.app.core.database.WateeraDatabase
import com.wateera.app.core.database.WorshipDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.wateeraDataStore: DataStore<Preferences> by preferencesDataStore(name = "wateera_preferences")

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `announcements` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `body` TEXT NOT NULL,
                `actionLabel` TEXT NOT NULL,
                `actionUrl` TEXT NOT NULL,
                `createdAt` TEXT NOT NULL,
                `receivedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_deletedAt` ON `tasks` (`deletedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_scheduledEpochDay` ON `tasks` (`scheduledEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_deletedAt` ON `notes` (`deletedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_dailyEpochDay` ON `notes` (`dailyEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_deletedAt` ON `habits` (`deletedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_roadmaps_deletedAt` ON `roadmaps` (`deletedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_resources_deletedAt` ON `learning_resources` (`deletedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_countdowns_deletedAt` ON `countdowns` (`deletedAt`)")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.wateeraDataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WateeraDatabase =
        Room.databaseBuilder(context, WateeraDatabase::class.java, "wateera.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()

    @Provides fun provideTaskDao(db: WateeraDatabase): TaskDao = db.taskDao()
    @Provides fun provideHabitDao(db: WateeraDatabase): HabitDao = db.habitDao()
    @Provides fun provideRoadmapDao(db: WateeraDatabase): RoadmapDao = db.roadmapDao()
    @Provides fun provideResourceDao(db: WateeraDatabase): LearningResourceDao = db.learningResourceDao()
    @Provides fun provideNoteDao(db: WateeraDatabase): NoteDao = db.noteDao()
    @Provides fun provideSearchDao(db: WateeraDatabase): SearchDao = db.searchDao()
    @Provides fun provideWorshipDao(db: WateeraDatabase): WorshipDao = db.worshipDao()
    @Provides fun providePomodoroDao(db: WateeraDatabase): PomodoroDao = db.pomodoroDao()
    @Provides fun provideCountdownDao(db: WateeraDatabase): CountdownDao = db.countdownDao()
    @Provides fun provideAnnouncementDao(db: WateeraDatabase): AnnouncementDao = db.announcementDao()
}
