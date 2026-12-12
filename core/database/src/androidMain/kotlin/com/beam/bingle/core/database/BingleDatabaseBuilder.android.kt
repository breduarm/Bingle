package com.beam.bingle.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

public fun bingleDatabaseBuilder(context: Context): RoomDatabase.Builder<BingleDatabase> {
    val appContext = context.applicationContext
    return Room.databaseBuilder<BingleDatabase>(
        context = appContext,
        name = appContext.getDatabasePath(BingleDatabase.FILE_NAME).absolutePath,
    ).setDriver(BundledSQLiteDriver())
}
