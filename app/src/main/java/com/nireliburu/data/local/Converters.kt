package com.nireliburu.data.local

import androidx.room.TypeConverter
import com.nireliburu.core.model.BookFormat

/**
 * Room type converters (roadmap T1.2).
 *
 * Only the enum needs one: timestamps are stored as `Long` epoch millis
 * directly by the entities (SQLite integers sort correctly, which the
 * ADR-011 grid query relies on), and booleans/optionals are native.
 */
class Converters {

    @TypeConverter
    fun fromBookFormat(format: BookFormat): String = format.name

    @TypeConverter
    fun toBookFormat(name: String): BookFormat =
        BookFormat.valueOf(name)
}
