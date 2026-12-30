package com.wateera.app.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit, non-destructive Room schema migrations for Wateera ("wateera.db").
 * Destructive fallback is strictly forbidden so user data is never lost across upgrades.
 */
object WateeraMigrations {

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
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

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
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

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
}
