package com.wateera.app.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class PrayerAnchor(val labelArEg: String, val labelEn: String) {
    NONE("بدون ربط بصلاة", "No prayer anchor"),
    FAJR("الفجر", "Fajr"),
    SUNRISE("الشروق", "Sunrise"),
    DHUHR("الظهر", "Dhuhr"),
    ASR("العصر", "Asr"),
    MAGHRIB("المغرب", "Maghrib"),
    ISHA("العشاء", "Isha")
}

@Serializable
enum class EnergyLevel(val labelArEg: String, val labelEn: String) {
    HIGH("طاقة عالية", "High"),
    MEDIUM("طاقة متوسطة", "Medium"),
    LOW("طاقة هادية", "Low")
}

@Serializable
enum class HabitType { BOOLEAN, QUANTITATIVE }

@Serializable
enum class HabitLogStatus { DONE, PARTIAL, FROZEN, EXCUSED, REST }

@Serializable
enum class RoadmapStatus(val labelArEg: String, val labelEn: String) {
    PLANNED("مخطط", "Planned"),
    IN_PROGRESS("شغال عليه", "In Progress"),
    DEFERRED("مؤجل", "Deferred"),
    DONE("تم بحمد الله", "Done")
}

@Serializable
enum class ResourceType(val labelArEg: String, val labelEn: String) {
    BOOK("كتاب", "Book"),
    COURSE("كورس", "Course"),
    ARTICLE("مقال", "Article"),
    VIDEO("فيديو", "Video"),
    PODCAST("بودكاست", "Podcast")
}

@Serializable
enum class BlockDirection { AUTO, RTL, LTR }

@Serializable
enum class NoteBlockType { HEADING_1, HEADING_2, HEADING_3, PARAGRAPH, CHECKLIST, BULLET, CALLOUT, CODE, TABLE }

@Serializable
data class NoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: NoteBlockType = NoteBlockType.PARAGRAPH,
    val content: String = "",
    val checked: Boolean = false,
    val direction: BlockDirection = BlockDirection.AUTO
)

@Serializable
@Entity(
    tableName = "tasks",
    indices = [Index("deletedAt"), Index("scheduledEpochDay")]
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val scheduledEpochDay: Long? = null,
    val deadlineEpochDay: Long? = null,
    val startTimeMinutes: Int? = null, // 0..1439
    val durationMinutes: Int = 30,
    val prayerAnchor: String = PrayerAnchor.NONE.name,
    val prayerOffsetMinutes: Int = 0, // negative = before, positive = after
    val recurrenceRule: String = "", // e.g., "DAILY", "WEEKLY:1,3,5", "MONTHLY:15", ""
    val priority: Int = 2, // 1 = highest, 4 = lowest
    val energyLevel: String = EnergyLevel.MEDIUM.name,
    val projectName: String = "",
    val tagsCsv: String = "",
    val niyyah: String = "",
    val roadmapMilestoneId: String? = null,
    val isTopThree: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isTimeSlotBatch: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
@Entity(
    tableName = "habits",
    indices = [Index("deletedAt")]
)
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val icon: String = "check_circle",
    val colorHex: String = "#0F4C5C",
    val type: String = HabitType.BOOLEAN.name,
    val targetValue: Int = 1,
    val unit: String = "",
    val restWeekdaysMask: Int = 0, // bit 0 = Mon .. bit 6 = Sun
    val prayerAnchor: String = PrayerAnchor.NONE.name,
    val freezeBalance: Int = 2,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index("epochDay")]
)
data class HabitLogEntity(
    val habitId: String,
    val epochDay: Long,
    val value: Int = 1,
    val status: String = HabitLogStatus.DONE.name
)

@Serializable
@Entity(
    tableName = "roadmaps",
    indices = [Index("deletedAt")]
)
data class RoadmapEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val colorHex: String = "#2A9D8F",
    val status: String = RoadmapStatus.IN_PROGRESS.name,
    val targetEpochDay: Long? = null,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = RoadmapEntity::class,
            parentColumns = ["id"],
            childColumns = ["roadmapId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roadmapId")]
)
data class MilestoneEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val roadmapId: String,
    val title: String,
    val isCompleted: Boolean = false,
    val orderIndex: Int = 0,
    val targetEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
@Entity(
    tableName = "learning_resources",
    indices = [Index("deletedAt")]
)
data class LearningResourceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String = "",
    val type: String = ResourceType.ARTICLE.name,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 10,
    val status: String = RoadmapStatus.IN_PROGRESS.name,
    val milestoneId: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
@Entity(
    tableName = "notes",
    indices = [Index("deletedAt"), Index("dailyEpochDay"), Index("updatedAt")]
)
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val blocksJson: String = "[]",
    val plainPreview: String = "",
    val category: String = "عام",
    val tagsCsv: String = "",
    val dailyEpochDay: Long? = null,
    val isPinned: Boolean = false,
    val voiceNotePath: String? = null,
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
@Entity(
    tableName = "note_links",
    primaryKeys = ["sourceNoteId", "targetTitle"]
)
data class NoteLinkEntity(
    val sourceNoteId: String,
    val targetTitle: String,
    val targetId: String? = null,
    val targetType: String = "NOTE"
)

@Entity(tableName = "global_search_fts")
@Fts4
data class GlobalSearchFtsEntity(
    val entityId: String,
    val entityType: String, // TASK, HABIT, NOTE, ROADMAP, RESOURCE
    val title: String,
    val body: String
)

@Serializable
@Entity(tableName = "worship_logs")
data class WorshipLogEntity(
    @PrimaryKey val epochDay: Long,
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false,
    val sunnahMask: Int = 0, // bit0=fajrSunnah, bit1=duha, bit2=witr, bit3=qiyam
    val isExcusedDay: Boolean = false,
    val khatmahPagesRead: Int = 0,
    val athkarMorningDone: Boolean = false,
    val athkarEveningDone: Boolean = false,
    val muhasabahNote: String = "",
    val qadaFastingRepaid: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "pomodoro_sessions")
data class PomodoroSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val taskId: String? = null,
    val taskTitle: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 1500,
    val completed: Boolean = true,
    val ambientTrack: String = "NONE"
)

@Serializable
@Entity(
    tableName = "countdowns",
    indices = [Index("deletedAt")]
)
data class CountdownEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val targetEpochDay: Long,
    val icon: String = "event",
    val colorHex: String = "#E9C46A",
    val isPinnedToWidget: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Serializable
data class WateeraBackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val roadmaps: List<RoadmapEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val resources: List<LearningResourceEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val worshipLogs: List<WorshipLogEntity> = emptyList(),
    val countdowns: List<CountdownEntity> = emptyList()
)

@Serializable
@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val actionLabel: String = "",
    val actionUrl: String = "",
    val createdAt: String = "",
    val receivedAt: Long = System.currentTimeMillis()
)

