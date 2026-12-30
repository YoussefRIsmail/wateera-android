package com.wateera.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY isCompleted ASC, isTopThree DESC, priority ASC, COALESCE(startTimeMinutes, 9999) ASC, createdAt DESC")
    fun observeActive(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL AND (scheduledEpochDay = :epochDay OR (scheduledEpochDay IS NULL AND isCompleted = 0)) ORDER BY isCompleted ASC, isTopThree DESC, priority ASC, COALESCE(startTimeMinutes, 9999) ASC")
    fun observeForDay(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL")
    suspend fun getAllActive(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET deletedAt = :timestamp, updatedAt = :timestamp WHERE id = :id")
    suspend fun softDelete(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET deletedAt = NULL, updatedAt = :timestamp WHERE id = :id")
    suspend fun restore(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeOlderThan(cutoff: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun hardDelete(id: String)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE deletedAt IS NULL")
    suspend fun getAllActive(): List<HabitEntity>

    @Query("SELECT * FROM habit_logs WHERE epochDay >= :sinceEpochDay")
    fun observeLogsSince(sinceEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogs(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY epochDay DESC")
    suspend fun getLogsForHabit(habitId: String): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: String, epochDay: Long)

    @Query("UPDATE habits SET deletedAt = :ts WHERE id = :id")
    suspend fun softDelete(id: String, ts: Long = System.currentTimeMillis())
}

@Dao
interface RoadmapDao {
    @Query("SELECT * FROM roadmaps WHERE deletedAt IS NULL ORDER BY orderIndex ASC, createdAt DESC")
    fun observeActive(): Flow<List<RoadmapEntity>>

    @Query("SELECT * FROM roadmaps WHERE deletedAt IS NULL")
    suspend fun getAllActive(): List<RoadmapEntity>

    @Query("SELECT * FROM milestones WHERE deletedAt IS NULL ORDER BY orderIndex ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE deletedAt IS NULL")
    suspend fun getAllMilestones(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoadmap(roadmap: RoadmapEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoadmaps(roadmaps: List<RoadmapEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: MilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestones(milestones: List<MilestoneEntity>)

    @Query("UPDATE roadmaps SET deletedAt = :ts WHERE id = :id")
    suspend fun softDeleteRoadmap(id: String, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestone(id: String)
}

@Dao
interface LearningResourceDao {
    @Query("SELECT * FROM learning_resources WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<LearningResourceEntity>>

    @Query("SELECT * FROM learning_resources WHERE deletedAt IS NULL")
    suspend fun getAllActive(): List<LearningResourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(resource: LearningResourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(resources: List<LearningResourceEntity>)

    @Query("UPDATE learning_resources SET deletedAt = :ts WHERE id = :id")
    suspend fun softDelete(id: String, ts: Long = System.currentTimeMillis())
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL")
    suspend fun getAllActive(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE dailyEpochDay = :epochDay AND deletedAt IS NULL LIMIT 1")
    suspend fun getDailyNote(epochDay: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Query("UPDATE notes SET deletedAt = :ts WHERE id = :id")
    suspend fun softDelete(id: String, ts: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET deletedAt = NULL, updatedAt = :ts WHERE id = :id")
    suspend fun restore(id: String, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeOlderThan(cutoff: Long)

    @Query("DELETE FROM note_links WHERE sourceNoteId = :sourceId")
    suspend fun clearLinksFrom(sourceId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<NoteLinkEntity>)

    @Query("SELECT * FROM note_links WHERE targetTitle = :title OR targetId = :noteId")
    fun observeBacklinks(title: String, noteId: String): Flow<List<NoteLinkEntity>>
}

@Dao
interface SearchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun indexItem(entry: GlobalSearchFtsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun indexAll(entries: List<GlobalSearchFtsEntity>)

    @Query("DELETE FROM global_search_fts WHERE entityId = :entityId")
    suspend fun removeByEntityId(entityId: String)

    @Query("DELETE FROM global_search_fts")
    suspend fun clearAll()

    @Query(
        """
        SELECT entityId, entityType, title, body
        FROM global_search_fts
        WHERE global_search_fts MATCH :query
        LIMIT 60
        """
    )
    suspend fun search(query: String): List<GlobalSearchFtsEntity>
}

@Dao
interface WorshipDao {
    @Query("SELECT * FROM worship_logs WHERE epochDay = :epochDay LIMIT 1")
    fun observeDay(epochDay: Long): Flow<WorshipLogEntity?>

    @Query("SELECT * FROM worship_logs ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<WorshipLogEntity>>

    @Query("SELECT * FROM worship_logs")
    suspend fun getAll(): List<WorshipLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: WorshipLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<WorshipLogEntity>)
}

@Dao
interface PomodoroDao {
    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<PomodoroSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PomodoroSessionEntity)
}

@Dao
interface CountdownDao {
    @Query("SELECT * FROM countdowns WHERE deletedAt IS NULL ORDER BY targetEpochDay ASC")
    fun observeActive(): Flow<List<CountdownEntity>>

    @Query("SELECT * FROM countdowns WHERE deletedAt IS NULL")
    suspend fun getAllActive(): List<CountdownEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(countdown: CountdownEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(countdowns: List<CountdownEntity>)

    @Query("UPDATE countdowns SET deletedAt = :ts WHERE id = :id")
    suspend fun softDelete(id: String, ts: Long = System.currentTimeMillis())
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY receivedAt DESC LIMIT 50")
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AnnouncementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(announcement: AnnouncementEntity)
}

