package com.nireliburu.core.model

import java.time.OffsetDateTime
import kotlinx.serialization.Serializable

/**
 * Progress document — the JSON payload synced per book in
 * `Nire-Liburu/progress/<bookId>.json` (ADR-007), schema v1 exactly as
 * pinned by [ADR-002](specs/decisions/002-book-identity-and-progress-model.md)
 * and [contracts/drive-storage.md]. This type is the wire type: kotlinx
 * serialization must round-trip it byte-exactly (roadmap T1.1 golden-file
 * test).
 *
 * Field order below is the JSON field order (kotlinx.serialization emits
 * properties in declaration order), matching the ADR-002 example:
 * `schema, bookId, format, position, percent, deviceId, revision, updatedAt`.
 *
 * LWW resolution (ADR-002 Decision p.4; sync-domain invariant): order by
 * [updatedAt] desc (RFC 3339, compared as instants), then [revision] desc,
 * then [deviceId] desc — see [Lww].
 *
 * Invariants enforced in `init`:
 * - `schema == 1` (schema v1; a later schema bump is a new wire version per
 *   the contract's breaking-change checklist);
 * - `bookId` is exactly 16 lowercase hex chars (ADR-002: SHA-256 truncated
 *   to 64 bits);
 * - `percent` is within `0f..1f` (the reader menu shows "percent · page x
 *   of N");
 * - `format` is one of `txt`/`fb2`/`pdf` and matches the position kind
 *   (`charOffset` ⇔ txt/fb2, `page` ⇔ pdf — reading-domain invariant
 *   "position fully determined by book format");
 * - `revision >= 0` (monotonically increasing per book per device, ADR-002);
 * - `updatedAt` parses as an RFC 3339 timestamp ([Lww] compares it as an
 *   instant) — an unparsable value fails at decode, so the sync layer can
 *   apply the contract's "unparsable progress → `NoProgress`, not an
 *   error" fallback (contracts/drive-storage.md).
 */
@Serializable
data class ProgressRecord(
    val schema: Int = SCHEMA_V1,
    val bookId: String,
    val format: String,
    val position: ReadingPosition,
    val percent: Float,
    val deviceId: String,
    val revision: Long,
    val updatedAt: String,
) {
    init {
        require(schema == SCHEMA_V1) {
            "Unsupported progress schema: $schema (expected $SCHEMA_V1)"
        }
        require(BOOK_ID_REGEX.matches(bookId)) {
            "bookId must be 16 lowercase hex chars, was: $bookId"
        }
        require(percent in 0f..1f) {
            "percent must be within 0..1, was: $percent"
        }
        require(format in SUPPORTED_FORMATS) {
            "Unsupported book format: $format (expected txt, fb2 or pdf)"
        }
        val positionIsPage = position is ReadingPosition.Page
        require(positionIsPage == (format == FORMAT_PDF)) {
            "position kind must match the book format " +
                "(txt/fb2 -> charOffset, pdf -> page): " +
                "format=$format, position=${position::class.simpleName}"
        }
        require(revision >= 0) {
            "revision must be non-negative, was: $revision"
        }
        require(runCatching { OffsetDateTime.parse(updatedAt) }.isSuccess) {
            "updatedAt must be an RFC 3339 timestamp, was: $updatedAt"
        }
    }

    companion object {
        const val SCHEMA_V1: Int = 1

        /** ADR-002: `bookId` = first 16 hex chars of SHA-256, lowercase. */
        const val BOOK_ID_LENGTH: Int = 16
        val BOOK_ID_REGEX: Regex = Regex("^[0-9a-f]{16}$")

        /** Format strings as stored in the progress JSON (ADR-002 example). */
        const val FORMAT_TXT: String = "txt"
        const val FORMAT_FB2: String = "fb2"
        const val FORMAT_PDF: String = "pdf"
        val SUPPORTED_FORMATS: Set<String> = setOf(FORMAT_TXT, FORMAT_FB2, FORMAT_PDF)
    }
}
