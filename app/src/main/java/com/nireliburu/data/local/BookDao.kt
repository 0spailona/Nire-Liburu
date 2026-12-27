package com.nireliburu.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Book rows CRUD (roadmap T1.2).
 *
 * The library-grid query pins the ADR-011 sort exactly as decided in T0.2:
 * read books first by `lastReadAt` DESC, then the never-read group by
 * import recency, then by unique id.
 *
 * NOTE: the ORDER BY fragment is spelled out literally because KSP does
 * not evaluate constant concatenation inside annotation arguments. The
 * contract test (`BookDaoQueryContractTest`) reflects on this annotation
 * and fails the build if it ever drifts from
 * `NeverReadOrderingRule.ORDER_BY_SQL` (top-level object in
 * `core/AppConfig.kt`) — the single source of truth for that ordering.
 */
@Dao
interface BookDao {

    /**
     * The library grid order (ADR-011 + T0.2 rule); Room re-emits on any
     * books-table change.
     */
    @Query(
        "SELECT * FROM books ORDER BY " +
            "(lastReadAt IS NULL) ASC, lastReadAt DESC, addedAt DESC, bookId ASC",
    )
    fun observeLibrary(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE bookId = :bookId")
    suspend fun byId(bookId: String): BookEntity?

    /** Books whose local file is missing (cloud restore on first open). */
    @Query("SELECT * FROM books WHERE needsDownload = 1")
    suspend fun needingDownload(): List<BookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Query("UPDATE books SET driveFileId = :driveFileId WHERE bookId = :bookId")
    suspend fun setDriveFileId(bookId: String, driveFileId: String?)

    @Query("UPDATE books SET lastReadAt = :lastReadAt WHERE bookId = :bookId")
    suspend fun setLastReadAt(bookId: String, lastReadAt: Long)

    @Query("DELETE FROM books WHERE bookId = :bookId")
    suspend fun delete(bookId: String)

    /** Test/inspection helper: total row count. */
    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int
}
