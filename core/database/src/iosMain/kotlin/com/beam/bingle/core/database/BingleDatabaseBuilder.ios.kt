package com.beam.bingle.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * Stored in Application Support: private to the app (never shown in Files), kept across restarts
 * (spec 001 AC-6) and in device backups.
 */
@OptIn(ExperimentalForeignApi::class)
public fun bingleDatabaseBuilder(): RoomDatabase.Builder<BingleDatabase> {
    val supportDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val path = requireNotNull(supportDirectory?.path) { "No Application Support directory" } + "/" + BingleDatabase.FILE_NAME
    return Room.databaseBuilder<BingleDatabase>(name = path).setDriver(BundledSQLiteDriver())
}
