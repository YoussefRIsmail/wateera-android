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
import com.wateera.app.core.database.WateeraMigrations
import com.wateera.app.core.database.WorshipDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.wateeraDataStore: DataStore<Preferences> by preferencesDataStore(name = "wateera_preferences")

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
            .addMigrations(*WateeraMigrations.ALL)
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
