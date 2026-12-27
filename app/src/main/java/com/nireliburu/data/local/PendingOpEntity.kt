package com.nireliburu.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Sync queue row for the WorkManager progress push (roadmap T1.2;
 * consumed by Phase 5 `sync/` — T5.3).
 *
 * Sync-domain invariants this schema encodes:
 * - "At most one pending-op row (`PendingOpEntity`) per `bookId`; a newer
 *   close replaces an older unpushed payload for the same book" — [bookId]
 *   is the primary key and the DAO upserts with REPLACE, so a second enqueue
 *   for the same book overwrites the first (specs/domains/sync/README.md);
 * - "A successful push always clears the pending queue row in the same
 *   transaction that confirms success" — the delete-on-success call lives
 *   in the worker (T5.3); the row is intentionally tiny.
 *
 * [payload] snapshots the serialized progress JSON (ADR-002 schema v1) at
 * enqueue time so the row is self-contained for the worker's retry loop.
 */
@Entity(tableName = "pending_ops")
data class PendingOpEntity(
    @PrimaryKey val bookId: String,
    /** Epoch millis of the enqueue moment (a newer close replaces older). */
    val enqueuedAt: Long,
    /** Progress JSON (schema v1) snapshot taken when the book was closed. */
    val payload: String,
)
