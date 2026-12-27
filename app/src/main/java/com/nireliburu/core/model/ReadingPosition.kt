package com.nireliburu.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Reading position — one of exactly two kinds, selected by the book format
 * (roadmap T1.1; ADR-002; reading-domain invariant "ReadingPosition is fully
 * determined by book format"):
 *
 * - [CharOffset] for txt/fb2 — a character offset into the flat text;
 * - [Page] for pdf — a page number.
 *
 * The sealed hierarchy makes a third position kind unrepresentable at the
 * type level (roadmap invariant "never a third position kind"). The JSON
 * wire shape follows the progress schema v1 (ADR-002):
 *
 * ```json
 * "position": { "kind": "charOffset", "charOffset": 104857 }
 * "position": { "kind": "page", "page": 12 }
 * ```
 *
 * `kind` is the polymorphic discriminator ([Json.classDiscriminator] is
 * configured as `"kind"` in [ProgressJson]); the discriminator values match
 * the schema strings exactly (`"charOffset"` / `"page"`).
 */
@Serializable
sealed interface ReadingPosition {

    /**
     * txt/fb2 position: character offset into the flattened book text.
     * `Int` per the sync-domain Core Types (`charOffset: Int?`); v1 books
     * are far below the ~2^31 character bound.
     *
     * A negative offset is a broken document: it fails at construction —
     * and therefore at decode (contracts/drive-storage.md: unparsable
     * progress is a NoProgress fallback) — never later inside the reader.
     */
    @Serializable
    @SerialName("charOffset")
    data class CharOffset(val charOffset: Int) : ReadingPosition {
        init {
            require(charOffset >= 0) { "charOffset must be >= 0, was: $charOffset" }
        }
    }

    /**
     * pdf position: 1-based page number (per ADR-002, `page: 12`).
     *
     * `page <= 0` is a broken document: it fails at construction — and
     * therefore at decode — never later inside the reader.
     */
    @Serializable
    @SerialName("page")
    data class Page(val page: Int) : ReadingPosition {
        init {
            require(page >= 1) { "page must be 1-based (>= 1), was: $page" }
        }
    }
}
