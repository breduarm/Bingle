package com.beam.bingle.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

actual abstract class DatabaseTest actual constructor()

actual fun inMemoryDatabaseBuilder(): RoomDatabase.Builder<BingleDatabase> =
    Room.inMemoryDatabaseBuilder<BingleDatabase>().setDriver(BundledSQLiteDriver())

@OptIn(ExperimentalForeignApi::class)
actual fun fileDatabaseBuilder(name: String, deleteFirst: Boolean): RoomDatabase.Builder<BingleDatabase> {
    val path = NSTemporaryDirectory() + name
    if (deleteFirst) {
        // Also remove the write-ahead log files, so a crashed earlier run can't leak rows into this one.
        listOf(path, "$path-wal", "$path-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(it, error = null) }
    }
    return Room.databaseBuilder<BingleDatabase>(name = path).setDriver(BundledSQLiteDriver())
}

@OptIn(ExperimentalForeignApi::class)
actual fun writeDatabase(name: String, statements: List<String>) {
    val path = NSTemporaryDirectory() + name
    listOf(path, "$path-wal", "$path-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(it, error = null) }
    val connection = BundledSQLiteDriver().open(path)
    try {
        statements.forEach { connection.execSQL(it) }
    } finally {
        connection.close()
    }
}
