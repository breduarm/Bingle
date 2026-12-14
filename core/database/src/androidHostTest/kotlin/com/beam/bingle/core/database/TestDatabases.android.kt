package com.beam.bingle.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// Robolectric's emulated framework SQLite is used here: the bundled driver ships Android
// native libraries only, which can't load on the JVM host. iOS tests use the bundled driver.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
actual abstract class DatabaseTest actual constructor()

actual fun inMemoryDatabaseBuilder(): RoomDatabase.Builder<BingleDatabase> =
    Room.inMemoryDatabaseBuilder<BingleDatabase>(RuntimeEnvironment.getApplication())

actual fun fileDatabaseBuilder(name: String, deleteFirst: Boolean): RoomDatabase.Builder<BingleDatabase> {
    val context = RuntimeEnvironment.getApplication()
    if (deleteFirst) context.deleteDatabase(name)
    return Room.databaseBuilder<BingleDatabase>(context, context.getDatabasePath(name).absolutePath)
}

actual fun writeDatabase(name: String, statements: List<String>) {
    val context = RuntimeEnvironment.getApplication()
    context.deleteDatabase(name)
    val db = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null)
    try {
        statements.forEach { db.execSQL(it) }
    } finally {
        db.close()
    }
}
