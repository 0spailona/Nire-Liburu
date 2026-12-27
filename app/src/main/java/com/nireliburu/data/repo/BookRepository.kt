package com.nireliburu.data.repo

import com.nireliburu.data.local.BookEntity
import kotlinx.coroutines.flow.Flow

/**
 * Book rows persistence (roadmap T1.2).
 *
 * Boundary rule (architecture overview anti-patterns; roadmap AC): this
 * interface — and everything behind it — must stay free of Drive/network
 * dependencies; Drive linkage reaches the data layer only through the
 * plain [BookEntity.driveFileId] string column owned by `data/drive`
 * (Phase 5).
 */
interface BookRepository {

    /** The library grid order (ADR-011 sort, deterministic per T0.2). */
    fun observeLibrary(): Flow<List<BookEntity>>

    suspend fun byId(bookId: String): BookEntity?

    /** Books whose local file is missing (cloud restore candidates). */
    suspend fun needingDownload(): List<BookEntity>

    /** Insert or replace by bookId (content-hash identity, ADR-002). */
    suspend fun upsert(book: BookEntity)

    suspend fun setDriveFileId(bookId: String, driveFileId: String?)

    suspend fun setLastReadAt(bookId: String, lastReadAt: Long)

    suspend fun delete(bookId: String)
}
