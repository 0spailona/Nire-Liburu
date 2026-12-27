package com.nireliburu.data.repo

import com.nireliburu.data.local.PendingOpEntity

/**
 * Pending progress-push queue (roadmap T1.2; the WorkManager consumer is
 * Phase 5). Enqueue semantics: REPLACE — a newer close for the same book
 * replaces any older unpushed payload (sync-domain invariant).
 */
interface SyncQueueRepository {

    suspend fun enqueue(op: PendingOpEntity)

    suspend fun pendingFor(bookId: String): PendingOpEntity?

    /** All pending rows, oldest enqueue first (worker drain order). */
    suspend fun allPending(): List<PendingOpEntity>

    /** Called by the worker in the same transaction as push success (T5.3). */
    suspend fun clear(bookId: String)
}
