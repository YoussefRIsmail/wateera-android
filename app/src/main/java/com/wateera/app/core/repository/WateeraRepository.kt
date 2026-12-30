package com.wateera.app.core.repository

import androidx.room.withTransaction
import com.wateera.app.core.database.CountdownDao
import com.wateera.app.core.database.CountdownEntity
import com.wateera.app.core.database.GlobalSearchFtsEntity
import com.wateera.app.core.database.HabitDao
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.HabitLogEntity
import com.wateera.app.core.database.HabitLogStatus
import com.wateera.app.core.database.LearningResourceDao
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteBlockType
import com.wateera.app.core.database.NoteDao
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.NoteLinkEntity
import com.wateera.app.core.database.PomodoroDao
import com.wateera.app.core.database.PomodoroSessionEntity
import com.wateera.app.core.database.PrayerAnchor
import com.wateera.app.core.database.RoadmapDao
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.SearchDao
import com.wateera.app.core.database.TaskDao
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.database.WateeraBackupPayload
import com.wateera.app.core.database.WateeraDatabase
import com.wateera.app.core.database.WorshipDao
import com.wateera.app.core.database.WorshipLogEntity
import com.wateera.app.core.prayer.DailyPrayerTimes
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WateeraRepository @Inject constructor(
    private val database: WateeraDatabase,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val roadmapDao: RoadmapDao,
    private val resourceDao: LearningResourceDao,
    private val noteDao: NoteDao,
    private val searchDao: SearchDao,
    private val worshipDao: WorshipDao,
    private val pomodoroDao: PomodoroDao,
    private val countdownDao: CountdownDao
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val backlinkRegex = Regex("""\[\[([^\[\]]+)]]""")
    private val ftsReserved = setOf("AND", "OR", "NOT", "NEAR")
    private val ftsSpecialRegex = Regex("""["'*:()\-^+]""")

    // Flows
    val tasks: Flow<List<TaskEntity>> = taskDao.observeActive()
    val trashedTasks: Flow<List<TaskEntity>> = taskDao.observeTrash()
    val habits: Flow<List<HabitEntity>> = habitDao.observeActive()
    fun observeHabitLogs(sinceEpochDay: Long): Flow<List<HabitLogEntity>> = habitDao.observeLogsSince(sinceEpochDay)
    val roadmaps: Flow<List<RoadmapEntity>> = roadmapDao.observeActive()
    val milestones: Flow<List<MilestoneEntity>> = roadmapDao.observeAllMilestones()
    val resources: Flow<List<LearningResourceEntity>> = resourceDao.observeActive()
    val notes: Flow<List<NoteEntity>> = noteDao.observeActive()
    val trashedNotes: Flow<List<NoteEntity>> = noteDao.observeTrash()
    fun observeWorshipDay(epochDay: Long): Flow<WorshipLogEntity?> = worshipDao.observeDay(epochDay)
    val allWorshipLogs: Flow<List<WorshipLogEntity>> = worshipDao.observeAll()
    val pomodoroSessions: Flow<List<PomodoroSessionEntity>> = pomodoroDao.observeRecent()
    val countdowns: Flow<List<CountdownEntity>> = countdownDao.observeActive()
    fun observeBacklinks(title: String, noteId: String): Flow<List<NoteLinkEntity>> = noteDao.observeBacklinks(title, noteId)

    // Tasks
    suspend fun saveTask(task: TaskEntity) {
        val updated = task.copy(updatedAt = System.currentTimeMillis())
        database.withTransaction {
            taskDao.upsert(updated)
            searchDao.removeByEntityId(updated.id)
            searchDao.indexItem(GlobalSearchFtsEntity(updated.id, "TASK", updated.title, "${updated.notes} ${updated.projectName} ${updated.tagsCsv}"))
        }
    }

    suspend fun toggleTaskComplete(task: TaskEntity): Boolean {
        val next = !task.isCompleted
        val now = System.currentTimeMillis()
        database.withTransaction {
            val updated = task.copy(
                isCompleted = next,
                completedAt = if (next) now else null,
                updatedAt = now
            )
            taskDao.upsert(updated)
            searchDao.removeByEntityId(updated.id)
            searchDao.indexItem(GlobalSearchFtsEntity(updated.id, "TASK", updated.title, "${updated.notes} ${updated.projectName} ${updated.tagsCsv}"))

            if (next && task.recurrenceRule.isNotBlank()) {
                val baseDay = task.scheduledEpochDay ?: LocalDate.now().toEpochDay()
                val nextDay = computeNextRecurrenceEpochDay(baseDay, task.recurrenceRule)
                if (nextDay != null && nextDay > baseDay) {
                    val alreadyExists = taskDao.getAllActive().any {
                        !it.isCompleted &&
                            it.scheduledEpochDay == nextDay &&
                            it.title.trim().equals(task.title.trim(), ignoreCase = true)
                    }
                    if (!alreadyExists) {
                        val spawned = task.copy(
                            id = UUID.randomUUID().toString(),
                            scheduledEpochDay = nextDay,
                            isCompleted = false,
                            completedAt = null,
                            createdAt = now,
                            updatedAt = now,
                            deletedAt = null
                        )
                        taskDao.upsert(spawned)
                        searchDao.indexItem(
                            GlobalSearchFtsEntity(
                                spawned.id,
                                "TASK",
                                spawned.title,
                                "${spawned.notes} ${spawned.projectName} ${spawned.tagsCsv}"
                            )
                        )
                    }
                }
            }
        }
        return next
    }

    private fun computeNextRecurrenceEpochDay(baseEpochDay: Long, rawRule: String): Long? {
        val rule = rawRule.trim().uppercase()
        val baseDate = LocalDate.ofEpochDay(baseEpochDay)
        return when {
            rule == "DAILY" -> baseDate.plusDays(1).toEpochDay()
            rule.startsWith("WEEKLY:") -> {
                val days = rule.removePrefix("WEEKLY:")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 1..7 }
                    .toSet()
                if (days.isEmpty()) baseDate.plusWeeks(1).toEpochDay()
                else {
                    var candidate = baseDate.plusDays(1)
                    repeat(7) {
                        if (candidate.dayOfWeek.value in days) return candidate.toEpochDay()
                        candidate = candidate.plusDays(1)
                    }
                    baseDate.plusWeeks(1).toEpochDay()
                }
            }
            rule == "WEEKLY" -> baseDate.plusWeeks(1).toEpochDay()
            rule.startsWith("MONTHLY:") -> {
                val dayOfMonth = rule.removePrefix("MONTHLY:").trim().toIntOrNull() ?: baseDate.dayOfMonth
                val nextMonth = baseDate.plusMonths(1)
                nextMonth.withDayOfMonth(dayOfMonth.coerceIn(1, nextMonth.lengthOfMonth())).toEpochDay()
            }
            rule == "MONTHLY" -> baseDate.plusMonths(1).toEpochDay()
            else -> null
        }
    }

    suspend fun snoozeTaskToTomorrow(task: TaskEntity) {
        val base = maxOf(task.scheduledEpochDay ?: LocalDate.now().toEpochDay(), LocalDate.now().toEpochDay())
        saveTask(task.copy(scheduledEpochDay = base + 1))
    }

    suspend fun deleteTask(id: String) {
        taskDao.softDelete(id)
        searchDao.removeByEntityId(id)
    }

    suspend fun restoreTask(id: String) {
        taskDao.restore(id)
        taskDao.getById(id)?.let { saveTask(it) }
    }

    suspend fun hardDeleteTask(id: String) = taskDao.hardDelete(id)

    /**
     * One-Tap Replan ("رتّب اللي فاضل"): shifts overdue/missed timeline blocks into upcoming free gaps today
     * while continuously updating occupiedIntervals so rescheduled tasks never overlap.
     */
    suspend fun replanRemaining(epochDay: Long, nowMinutes: Int): Int {
        val all = taskDao.getAllActive().filter {
            !it.isCompleted && it.scheduledEpochDay == epochDay
        }
        val occupiedIntervals = all
            .filter { it.startTimeMinutes != null && (it.startTimeMinutes + it.durationMinutes) >= nowMinutes }
            .map { val s = it.startTimeMinutes!!; s to (s + it.durationMinutes) }
            .sortedBy { it.first }
            .toMutableList()

        val missed = all
            .filter { it.startTimeMinutes != null && (it.startTimeMinutes + it.durationMinutes) < nowMinutes }
            .sortedBy { it.startTimeMinutes }
        if (missed.isEmpty()) return 0

        val baseCursor = ((nowMinutes + 14) / 15) * 15
        var moved = 0
        for (task in missed) {
            var cursor = baseCursor
            var foundOverlap = true
            while (foundOverlap) {
                foundOverlap = false
                for ((bStart, bEnd) in occupiedIntervals) {
                    if (cursor < bEnd && cursor + task.durationMinutes > bStart) {
                        cursor = ((bEnd + 14) / 15) * 15
                        foundOverlap = true
                        break
                    }
                }
            }
            if (cursor + task.durationMinutes <= 1410) {
                saveTask(task.copy(startTimeMinutes = cursor))
                occupiedIntervals.add(cursor to (cursor + task.durationMinutes + 10))
                occupiedIntervals.sortBy { it.first }
            } else {
                saveTask(task.copy(scheduledEpochDay = epochDay + 1))
            }
            moved++
        }
        return moved
    }

    suspend fun rollIncompleteToTomorrow(epochDay: Long): Int {
        val pending = taskDao.getAllActive().filter { !it.isCompleted && it.scheduledEpochDay == epochDay }
        pending.forEach { saveTask(it.copy(scheduledEpochDay = epochDay + 1)) }
        return pending.size
    }

    suspend fun resolvePrayerAnchoredTasks(prayerTimes: DailyPrayerTimes) {
        val tasks = taskDao.getAllActive()
        tasks.forEach { t ->
            if (t.prayerAnchor != PrayerAnchor.NONE.name && t.prayerAnchor.isNotBlank()) {
                val base = prayerTimes.minutesFor(t.prayerAnchor)
                val target = (base + t.prayerOffsetMinutes).coerceIn(0, 1439)
                if (t.startTimeMinutes != target) {
                    taskDao.upsert(t.copy(startTimeMinutes = target, updatedAt = System.currentTimeMillis()))
                }
            }
        }
    }

    // Habits
    suspend fun saveHabit(habit: HabitEntity) {
        habitDao.upsertHabit(habit.copy(updatedAt = System.currentTimeMillis()))
        searchDao.removeByEntityId(habit.id)
        searchDao.indexItem(GlobalSearchFtsEntity(habit.id, "HABIT", habit.title, habit.unit))
    }

    suspend fun deleteHabit(id: String) {
        habitDao.softDelete(id)
        searchDao.removeByEntityId(id)
    }

    /**
     * Toggles or increments a habit log.
     * Returns true ONLY when the habit newly reaches DONE status (never on uncheck or decrement).
     */
    suspend fun toggleHabitLog(habit: HabitEntity, epochDay: Long, increment: Int = 1): Boolean {
        return database.withTransaction {
            val logs = habitDao.getLogsForHabit(habit.id)
            val existing = logs.firstOrNull { it.epochDay == epochDay }
            val wasDone = existing?.status == HabitLogStatus.DONE.name
            var newlyCompleted = false
            if (habit.type == "QUANTITATIVE") {
                val nextValue = (existing?.value ?: 0) + increment
                if (nextValue <= 0) {
                    habitDao.deleteLog(habit.id, epochDay)
                } else {
                    val status = if (nextValue >= habit.targetValue) HabitLogStatus.DONE.name else HabitLogStatus.PARTIAL.name
                    habitDao.upsertLog(HabitLogEntity(habit.id, epochDay, nextValue, status))
                    newlyCompleted = !wasDone && status == HabitLogStatus.DONE.name
                }
            } else {
                if (wasDone) {
                    habitDao.deleteLog(habit.id, epochDay)
                } else {
                    habitDao.upsertLog(HabitLogEntity(habit.id, epochDay, habit.targetValue, HabitLogStatus.DONE.name))
                    newlyCompleted = true
                }
            }
            recomputeHabitStreak(habit.id)
            newlyCompleted
        }
    }

    suspend fun freezeHabitDay(habit: HabitEntity, epochDay: Long) {
        habitDao.upsertLog(HabitLogEntity(habit.id, epochDay, 0, HabitLogStatus.FROZEN.name))
        habitDao.upsertHabit(habit.copy(freezeBalance = (habit.freezeBalance - 1).coerceAtLeast(0)))
        recomputeHabitStreak(habit.id)
    }

    private suspend fun recomputeHabitStreak(habitId: String) {
        val habit = habitDao.getAllActive().firstOrNull { it.id == habitId } ?: return
        val logsByDay = habitDao.getLogsForHabit(habitId).associateBy { it.epochDay }
        val today = LocalDate.now().toEpochDay()
        var streak = 0
        var cursor = today
        for (i in 0..365) {
            val log = logsByDay[cursor]
            val weekdayBit = 1 shl (LocalDate.ofEpochDay(cursor).dayOfWeek.value - 1)
            val isRestDay = (habit.restWeekdaysMask and weekdayBit) != 0
            val countsAsDone = log != null && (
                log.status in listOf(HabitLogStatus.FROZEN.name, HabitLogStatus.EXCUSED.name, HabitLogStatus.REST.name) ||
                    (log.status == HabitLogStatus.DONE.name && log.value >= habit.targetValue)
                )
            if (countsAsDone || isRestDay) {
                streak++
            } else if (i > 0) {
                break
            }
            cursor--
        }
        val best = maxOf(habit.bestStreak, streak)
        habitDao.upsertHabit(habit.copy(currentStreak = streak, bestStreak = best, updatedAt = System.currentTimeMillis()))
    }

    // Roadmaps & Milestones
    suspend fun saveRoadmap(roadmap: RoadmapEntity) {
        roadmapDao.upsertRoadmap(roadmap.copy(updatedAt = System.currentTimeMillis()))
        searchDao.removeByEntityId(roadmap.id)
        searchDao.indexItem(GlobalSearchFtsEntity(roadmap.id, "ROADMAP", roadmap.title, roadmap.description))
    }

    suspend fun deleteRoadmap(id: String) {
        roadmapDao.softDeleteRoadmap(id)
        searchDao.removeByEntityId(id)
    }

    suspend fun saveMilestone(milestone: MilestoneEntity) = roadmapDao.upsertMilestone(milestone.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteMilestone(id: String) = roadmapDao.deleteMilestone(id)

    // Learning Resources
    suspend fun saveResource(resource: LearningResourceEntity) {
        resourceDao.upsert(resource.copy(updatedAt = System.currentTimeMillis()))
        searchDao.removeByEntityId(resource.id)
        searchDao.indexItem(GlobalSearchFtsEntity(resource.id, "RESOURCE", resource.title, "${resource.url} ${resource.notes}"))
    }

    suspend fun deleteResource(id: String) {
        resourceDao.softDelete(id)
        searchDao.removeByEntityId(id)
    }

    // Notes & Backlinks
    fun parseBlocks(blocksJson: String): List<NoteBlock> = runCatching {
        json.decodeFromString<List<NoteBlock>>(blocksJson)
    }.getOrDefault(emptyList())

    fun encodeBlocks(blocks: List<NoteBlock>): String = json.encodeToString(blocks)

    suspend fun saveNote(note: NoteEntity, blocks: List<NoteBlock>) {
        val fullText = blocks.joinToString("\n") { it.content }
        val preview = blocks.joinToString(" ") { it.content }.take(240)
        val encoded = encodeBlocks(blocks)
        val updated = note.copy(
            blocksJson = encoded,
            plainPreview = preview,
            updatedAt = System.currentTimeMillis()
        )
        database.withTransaction {
            noteDao.upsert(updated)
            searchDao.removeByEntityId(updated.id)
            searchDao.indexItem(GlobalSearchFtsEntity(updated.id, "NOTE", updated.title, "$preview ${updated.category} ${updated.tagsCsv}"))

            // Extract [[backlinks]] from full note content, not truncated preview
            noteDao.clearLinksFrom(updated.id)
            val found = backlinkRegex.findAll(fullText).map { it.groupValues[1].trim() }.distinct().toList()
            if (found.isNotEmpty()) {
                val existingNotes = noteDao.getAllActive().associateBy { it.title.lowercase() }
                noteDao.insertLinks(found.map { title ->
                    NoteLinkEntity(
                        sourceNoteId = updated.id,
                        targetTitle = title,
                        targetId = existingNotes[title.lowercase()]?.id,
                        targetType = "NOTE"
                    )
                })
            }
        }
    }

    suspend fun getOrCreateDailyNote(epochDay: Long): NoteEntity {
        val existing = noteDao.getDailyNote(epochDay)
        if (existing != null) return existing
        val date = LocalDate.ofEpochDay(epochDay)
        val completed = taskDao.getAllActive().filter { it.isCompleted && it.scheduledEpochDay == epochDay }
        val blocks = buildList {
            add(NoteBlock(type = NoteBlockType.HEADING_2, content = "ملاحظة يوم $date"))
            if (completed.isNotEmpty()) {
                add(NoteBlock(type = NoteBlockType.CALLOUT, content = "إنجازات النهاردة: ${completed.joinToString(" • ") { it.title }}"))
            }
            add(NoteBlock(type = NoteBlockType.PARAGRAPH, content = ""))
        }
        val note = NoteEntity(
            id = "daily_$epochDay",
            title = "يومية $date",
            category = "يومي",
            dailyEpochDay = epochDay
        )
        saveNote(note, blocks)
        return noteDao.getById(note.id) ?: note
    }

    suspend fun deleteNote(id: String) {
        noteDao.softDelete(id)
        searchDao.removeByEntityId(id)
    }

    suspend fun restoreNote(id: String) {
        noteDao.restore(id)
        noteDao.getById(id)?.let { n ->
            saveNote(n, parseBlocks(n.blocksJson))
        }
    }

    // Worship
    suspend fun saveWorshipLog(log: WorshipLogEntity) = worshipDao.upsert(log.copy(updatedAt = System.currentTimeMillis()))

    // Pomodoro
    suspend fun recordPomodoro(session: PomodoroSessionEntity) = pomodoroDao.insert(session)

    // Countdowns
    suspend fun saveCountdown(countdown: CountdownEntity) = countdownDao.upsert(countdown.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteCountdown(id: String) = countdownDao.softDelete(id)

    // Instant FTS4 search with full special-character & reserved-keyword sanitization
    suspend fun searchGlobal(rawQuery: String): List<GlobalSearchFtsEntity> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()
        val sanitized = trimmed
            .replace(ftsSpecialRegex, " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() && it.uppercase() !in ftsReserved }
            .joinToString(" ") { "$it*" }
        if (sanitized.isBlank()) return emptyList()
        return runCatching { searchDao.search(sanitized) }.getOrDefault(emptyList())
    }

    suspend fun purgeExpiredTrash(retentionDays: Int) {
        val cutoff = System.currentTimeMillis() - retentionDays.toLong() * 24L * 60L * 60L * 1000L
        taskDao.purgeOlderThan(cutoff)
        noteDao.purgeOlderThan(cutoff)
    }

    // Encrypted Backup Serialization
    suspend fun buildBackupPayload(): WateeraBackupPayload = WateeraBackupPayload(
        tasks = taskDao.getAllActive(),
        habits = habitDao.getAllActive(),
        habitLogs = habitDao.getAllLogs(),
        roadmaps = roadmapDao.getAllActive(),
        milestones = roadmapDao.getAllMilestones(),
        resources = resourceDao.getAllActive(),
        notes = noteDao.getAllActive(),
        worshipLogs = worshipDao.getAll(),
        countdowns = countdownDao.getAllActive()
    )

    suspend fun restoreFromBackupPayload(payload: WateeraBackupPayload) {
        database.withTransaction {
            taskDao.upsertAll(payload.tasks)
            habitDao.upsertHabits(payload.habits)
            habitDao.upsertLogs(payload.habitLogs)
            roadmapDao.upsertRoadmaps(payload.roadmaps)
            roadmapDao.upsertMilestones(payload.milestones)
            resourceDao.upsertAll(payload.resources)
            noteDao.upsertAll(payload.notes)
            worshipDao.upsertAll(payload.worshipLogs)
            countdownDao.upsertAll(payload.countdowns)
            rebuildSearchIndex()
        }
    }

    private suspend fun rebuildSearchIndex() {
        database.withTransaction {
            searchDao.clearAll()
            val entries = buildList {
                taskDao.getAllActive().forEach {
                    add(GlobalSearchFtsEntity(it.id, "TASK", it.title, "${it.notes} ${it.projectName}"))
                }
                habitDao.getAllActive().forEach {
                    add(GlobalSearchFtsEntity(it.id, "HABIT", it.title, it.unit))
                }
                roadmapDao.getAllActive().forEach {
                    add(GlobalSearchFtsEntity(it.id, "ROADMAP", it.title, it.description))
                }
                resourceDao.getAllActive().forEach {
                    add(GlobalSearchFtsEntity(it.id, "RESOURCE", it.title, "${it.url} ${it.notes}"))
                }
                noteDao.getAllActive().forEach {
                    add(GlobalSearchFtsEntity(it.id, "NOTE", it.title, it.plainPreview))
                }
            }
            if (entries.isNotEmpty()) {
                searchDao.indexAll(entries)
            }
        }
    }

    suspend fun seedStarterDataIfEmpty() {
        if (taskDao.getAllActive().isNotEmpty() || habitDao.getAllActive().isNotEmpty()) return
        val today = LocalDate.now().toEpochDay()
        saveTask(TaskEntity(title = "أذكار الصباح وورد القرآن", scheduledEpochDay = today, prayerAnchor = PrayerAnchor.FAJR.name, prayerOffsetMinutes = 15, durationMinutes = 20, priority = 1, isTopThree = true, projectName = "عبادة"))
        saveTask(TaskEntity(title = "جلسة تركيز عميق على أهم مهمة", scheduledEpochDay = today, startTimeMinutes = 600, durationMinutes = 50, priority = 1, energyLevel = "HIGH", isTopThree = true, projectName = "شغل"))
        saveTask(TaskEntity(title = "مراجعة خطة الأسبوع الجاي", scheduledEpochDay = today, startTimeMinutes = 1080, durationMinutes = 25, priority = 2, energyLevel = "LOW", isTopThree = true))
        saveHabit(HabitEntity(title = "شرب مياه", type = "QUANTITATIVE", targetValue = 8, unit = "كوب", colorHex = "#0EA5E9"))
        saveHabit(HabitEntity(title = "قراءة يومية", type = "QUANTITATIVE", targetValue = 20, unit = "صفحة", colorHex = "#2A9D8F"))
        saveHabit(HabitEntity(title = "مشي أو رياضة", type = "BOOLEAN", targetValue = 1, restWeekdaysMask = 1 shl 4, colorHex = "#E9C46A"))
        val roadmapId = UUID.randomUUID().toString()
        saveRoadmap(RoadmapEntity(id = roadmapId, title = "تطوير مهارة جديدة خلال 90 يوم", description = "خطة عملية مقسمة لمراحل صغيرة وثابتة", colorHex = "#0F4C5C"))
        saveMilestone(MilestoneEntity(roadmapId = roadmapId, title = "الأساسيات والمصادر", isCompleted = true, orderIndex = 0))
        saveMilestone(MilestoneEntity(roadmapId = roadmapId, title = "أول مشروع تطبيقي", isCompleted = false, orderIndex = 1))
        saveCountdown(CountdownEntity(title = "بداية شهر رمضان المبارك", targetEpochDay = today + 60, colorHex = "#10B981"))
        saveNote(
            NoteEntity(id = "welcome_note", title = "أهلاً بيك في وتيرة (وَتيرة)", category = "بداية", isPinned = true),
            listOf(
                NoteBlock(type = NoteBlockType.HEADING_2, content = "خطة هادية.. وإنجاز حقيقي"),
                NoteBlock(type = NoteBlockType.PARAGRAPH, content = "تقدر تكتب عربي وإنجليزي في نفس الملاحظة مع زر RTL / LTR مستقل لكل فقرة، وتربط ملاحظاتك بـ [[مهمة]]."),
                NoteBlock(type = NoteBlockType.CODE, content = "val pace = \"Wateera (وَتيرة) — 100% Offline-First\"", direction = com.wateera.app.core.database.BlockDirection.LTR)
            )
        )
    }
}
