package com.nireliburu.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nireliburu.core.model.BookFormat

/**
 * Library book row — Room persistence of the library-domain `Book` model
 * (specs/domains/library/README.md Core Types), roadmap T1.2.
 *
 * Field set = the owner's Phase 1 decision (hybrid): the full domain README
 * model with the roadmap's column names —
 *
 * - README `title` → [displayName];
 * - README `filePath` → [localUri] (SAF document uri of the local copy;
 *   `null` for metadata-only cloud-restore rows);
 * - README `coverPath` (fb2 thumbnails, `CoverImageCap` in AppConfig) and
 *   `fileSizeBytes` are kept; `fileSizeBytes` is nullable because a
 *   metadata-only row has no local file yet;
 * - plus the roadmap columns [needsDownload], [driveFileId].
 *
 * ADR-002: `bookId` (SHA-256 of the content, first 16 lowercase hex chars)
 * is the primary key — the same content on any device resolves to the same
 * row. Timestamps are epoch millis (`Long`): the ADR-011 grid query orders
 * by them directly.
 */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val bookId: String,
    val displayName: String,
    val author: String?,
    val format: BookFormat,
    /** Epoch millis of the import moment (README: `addedAt: Instant`). */
    val addedAt: Long,
    /** Epoch millis of the last open; null = never read (ADR-011 sort). */
    val lastReadAt: Long?,
    /** Cloud-restore row: metadata present, local file absent (ADR-003). */
    val needsDownload: Boolean = false,
    /** Drive fileId once uploaded/linked; null in local mode (ADR-002 p.2). */
    val driveFileId: String?,
    /** SAF uri of the local copy; null for metadata-only rows. */
    val localUri: String?,
    /** App-internal path of the decoded fb2 cover thumbnail; null otherwise. */
    val coverPath: String?,
    /** Local file size in bytes; null for metadata-only rows. */
    val fileSizeBytes: Long?,
)
