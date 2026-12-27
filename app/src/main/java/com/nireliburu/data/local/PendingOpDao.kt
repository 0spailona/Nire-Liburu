package com.nireliburu.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Pending progress-push queue (roadmap T1.2; worker lands in T5.3).
 *
 * REPLACE-on-insert is the "newer close replaces an older unpushed
 * payload" invariant: one row per bookId, always.
 */
@Dao
interface PendingOpDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(op: PendingOpEntity)

    @Query("SELECT * FROM pending_ops WHERE bookId = :bookId")
    suspend fun byBookId(bookId: String): PendingOpEntity?

    @Query("SELECT * FROM pending_ops ORDER BY enqueuedAt ASC")
    suspend fun all(): List<PendingOpEntity>

    @Query("DELETE FROM pending_ops WHERE bookId = :bookId")
    suspend fun clear(bookId: String)

    @Query("SELECT COUNT(*) FROM pending_ops")
    suspend fun count(): Int
}
