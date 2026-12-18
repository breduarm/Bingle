package com.beam.bingle.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 4 → 5 (spec 014). Adds the kind columns, then removes every Card the old rule made lucky numbers ([LegacyLuckyRule]),
 * with its wins, in every Game, finished ones included (AC-34, approved by the owner on 2026-12-17). Wins are deleted
 * first and explicitly, not left to the foreign-key cascade, which a migration may run without. Nothing else changes.
 */
internal val MIGRATION_4_5: Migration = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `cards` ADD COLUMN `isLucky` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE `custom_patterns` ADD COLUMN `isLucky` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE `finished_game_patterns` ADD COLUMN `isLucky` INTEGER NOT NULL DEFAULT 0")

        val oldLucky = mutableListOf<String>()
        connection.prepare("SELECT id, cells FROM cards").use { statement ->
            while (statement.step()) {
                if (LegacyLuckyRule.wasLucky(statement.getText(1))) oldLucky += statement.getText(0)
            }
        }
        for (id in oldLucky) {
            connection.deleteWhereId("DELETE FROM wins WHERE cardId = ?", id)
            connection.deleteWhereId("DELETE FROM cards WHERE id = ?", id)
        }
    }
}

/** Every manual migration, in order. Auto-migrations are declared on [BingleDatabase]. */
internal val MANUAL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_4_5)

private fun SQLiteConnection.deleteWhereId(sql: String, id: String) {
    prepare(sql).use { statement ->
        statement.bindText(1, id)
        statement.step()
    }
}
