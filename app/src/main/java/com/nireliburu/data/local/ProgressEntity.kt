package com.nireliburu.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nireliburu.core.model.BookFormat
import com.nireliburu.core.model.ReadingPosition

/**
 * Local progress cache — the Room mirror of the last known reading
 * position per book (ADR-005: Room holds "progress cache"; reading domain:
 * "close book: Room UPDATE progress", a position is persisted on page
 * turn, on close and on `onStop`).
 *
 * This is the local-only store: it is written on every persisted position
 * change and read on reopen. The sync copy of the same information travels
 * as a [com.nireliburu.core.model.ProgressRecord] JSON document (ADR-002),
 * carried through the pending queue ([PendingOpEntity.payload]) and the
 * Drive progress folder (ADR-007).
 *
 * One row per book ([bookId] primary key; REPLACE on save), never a third
 * position kind: the kind is one of the two discriminator strings of
 * [ReadingPosition] ("charOffset" for txt/fb2, "page" for pdf).
 */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val bookId: String,
    val format: BookFormat,
    /** `"charOffset"` or `"page"` — the ADR-002 position kind string. */
    val positionKind: String,
    /** txt/fb2 position; null when the kind is "page". */
    val charOffset: Int?,
    /** pdf position; null when the kind is "charOffset". */
    val page: Int?,
    /** Reading progress in `0f..1f` (reader menu "percent · page x of N"). */
    val percent: Float,
    /** Monotonic per-book per-device counter for LWW (ADR-002). */
    val revision: Long,
    /** Epoch millis of the persisted position (pushes render RFC 3339). */
    val updatedAt: Long,
)
