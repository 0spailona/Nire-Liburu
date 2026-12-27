package com.nireliburu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * The Room database — the single local source of truth (ADR-005: "books
 * metadata, progress cache, pending sync queue"; plus the single-row
 * device identity table).
 *
 * Schema v1 (roadmap T1.2). The generated schema JSON is exported to
 * `app/schemas` (KSP `room.schemaLocation`) so later versions gain a
 * reviewed migration history instead of destructive fallbacks.
 */
@Database(
    entities = [
        BookEntity::class,
        PendingOpEntity::class,
        ProgressEntity::class,
        DeviceEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class NireLiburuDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao

    abstract fun pendingOpDao(): PendingOpDao

    abstract fun progressDao(): ProgressDao

    abstract fun deviceDao(): DeviceDao

    companion object {
        const val NAME: String = "nire-liburu.db"
    }
}
