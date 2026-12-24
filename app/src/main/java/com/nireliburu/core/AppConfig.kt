package com.nireliburu.core

/**
 * Design-stage decision constants closed by roadmap T0.2 ("Resolve
 * design-stage decision points for this phase").
 *
 * Every constant below closes one decision point with a written value, a
 * rationale, and a citation of the ADR / contract / domain spec it
 * implements. Per roadmap T0.2 these decisions are recorded as code docs —
 * never by editing the accepted (possibly superseding) ADRs; in particular
 * the never-read tie-break below documents itself against ADR-011 without
 * modifying that ADR.
 *
 * None of these constants touches the Drive boundary guarantees of
 * ADR-007 / contracts/drive-storage.md (single scope `drive.file`, progress
 * JSON in the visible `Nire-Liburu/progress/` folder): the sync retry
 * config only parameterizes the WorkManager backoff the contract already
 * mandates, and no constant introduces a second storage location or scope.
 */

/**
 * Retry parameters for the progress-push queue (WorkManager exponential
 * backoff) — the "retry/backoff parameter values for the sync queue"
 * decision point of T0.2.
 *
 * Rationale — the values were already pinned by the specs; this object only
 * turns them into code:
 *
 * > "Backoff: exponential, initial 30 s, factor 2, max attempt count 10,
 * > network type UNMETERED = false (any network)"
 * > — specs/domains/sync/README.md, Configuration.
 *
 * > "Retry policy for failed pushes: WorkManager exponential backoff
 * > (network-constrained), attempt limit 10; the local database remains the
 * > source of truth until the push succeeds."
 * > — ADR-003, Decision.
 *
 * Drop semantics for permanent failures come from the contract:
 *
 * > "416/other 4xx → `PermanentSyncError` — surface to user, drop pending
 * > row after N attempts"
 * > — specs/contracts/drive-storage.md, Error Propagation.
 *
 * Here N = [MAX_ATTEMPTS] = 10: a pending row is dropped once the attempt
 * limit is exhausted, matching "≤10 attempts" in the sync-domain flow.
 */
object SyncRetryConfig {

    /**
     * Initial delay before the first retry, in seconds.
     * Spec pin: "initial 30 s" (specs/domains/sync/README.md, Configuration).
     */
    const val INITIAL_BACKOFF_SECONDS: Long = 30L

    /**
     * Exponential backoff multiplier applied per retry.
     * Spec pin: "factor 2" (specs/domains/sync/README.md, Configuration).
     */
    const val BACKOFF_MULTIPLIER: Double = 2.0

    /**
     * Maximum number of push attempts for one pending row before it is
     * dropped (retryable failures exhausted → `PermanentSyncError` surface;
     * 4xx → drop per the contract error table).
     *
     * Spec pins: "attempt limit 10" (ADR-003, Decision);
     * "max attempt count 10" (specs/domains/sync/README.md);
     * "drop pending row after N attempts" (contracts/drive-storage.md,
     * Error Propagation — this constant is that N).
     */
    const val MAX_ATTEMPTS: Int = 10

    /**
     * Network constraint for the push worker: `false` means the WorkManager
     * NetworkType requirement is ANY (not UNMETERED) — pushes retry over
     * metered networks too, because progress payloads are tiny JSON
     * documents. The 20 MB-class guard for large downloads lives in
     * [MobileDataGuardBytes] and does not apply here.
     *
     * Spec pin: "network type UNMETERED = false (any network)"
     * (specs/domains/sync/README.md, Configuration);
     * "(network-constrained)" (ADR-003).
     */
    const val REQUIRE_UNMETERED_NETWORK: Boolean = false

    /**
     * Silent re-auth retries allowed for a 401 before the sign-out prompt.
     *
     * Contract pin: "401 / invalid token → `AuthError` — silent re-auth via
     * `TokenProvider`, one retry, then sign-out prompt"
     * (specs/contracts/drive-storage.md, Error Propagation).
     */
    const val AUTH_401_SILENT_RETRIES: Int = 1
}

/**
 * Memory budget for the PDF page bitmap LRU cache — the "PDF page cache
 * budget" decision point of T0.2.
 *
 * Page-count pin:
 *
 * > "PDF rendering recycles the previous page bitmap before rendering the
 * > next; at most 3 pages stay cached (~current ±1)"
 * > — specs/domains/reading/README.md, Invariants.
 *
 * Byte-budget calculation from fit-width (ADR-009 p.3 keeps pages rendered
 * at fit-width, zoom being presentation-only):
 * pages are rendered at bitmap width = viewport width, so the worst-case
 * page bitmap is `viewportWidthPx × (viewportWidthPx × pageAspect) × 4`
 * bytes ([BYTES_PER_PIXEL] for ARGB_8888, the default `Bitmap` config), and
 * the budget is that times [MAX_CACHED_PAGES]. [WORST_CASE_PAGE_ASPECT] =
 * 2.0 is the sizing bound: it sits above every common print page (A4
 * portrait √2 ≈ 1.41; digest/pocket/magazine ratios ≤ ~1.75), so those
 * pages render shorter and stay under the budget. A strip-shaped page
 * taller than 2× its width is outside the bound — the budget sizes the
 * LRU for realistic book pages; it is not a per-turn allocation limit.
 * Example: a 1080 px viewport → ~9.3 MB per page → ~28 MB for the full
 * 3-page window.
 *
 * Roadmap tie-in: "LRU bitmap cache bounded by the T0.2 budget"
 * (specs/roadmap.md, T2.3 PDF rendering path, "How" bullet; the task's
 * acceptance criterion reads "Cache never exceeds the documented budget").
 */
object PdfCacheBudget {

    /**
     * Maximum number of page bitmaps kept in the LRU cache: the current
     * page plus one neighbor on each side ("~current ±1").
     * Spec pin: "at most 3 pages stay cached" (specs/domains/reading/
     * README.md, Invariants).
     */
    const val MAX_CACHED_PAGES: Int = 3

    /**
     * Cached-page neighborhood around the current page (±1): used by the
     * renderer to decide which neighbors to keep while paging.
     * Spec pin: "(~current ±1)" (specs/domains/reading/README.md).
     */
    const val CACHE_NEIGHBORHOOD: Int = 1

    /**
     * Bytes per pixel of the cached bitmaps (ARGB_8888, the platform
     * default `Bitmap` configuration used by `PdfRenderer` consumers).
     */
    const val BYTES_PER_PIXEL: Int = 4

    /**
     * Worst-case page height/width ratio assumed for budgeting: 2.0 —
     * above every common print format (A4 portrait √2 ≈ 1.41; digest,
     * pocket and magazine ratios ≤ ~1.75). Real pages with a smaller
     * ratio produce smaller bitmaps and stay under the budget computed
     * by [maxCacheBytes]; a strip-shaped page taller than 2× its width
     * is outside the bound (see the object KDoc).
     */
    const val WORST_CASE_PAGE_ASPECT: Double = 2.0

    /**
     * Upper bound of the page-cache size in bytes for a given viewport
     * width, derived from fit-width rendering (see the object KDoc).
     *
     * @param viewportWidthPx reader viewport width in pixels; must be > 0.
     */
    fun maxCacheBytes(viewportWidthPx: Int): Long {
        require(viewportWidthPx > 0) { "viewportWidthPx must be positive" }
        val pageWidthPx = viewportWidthPx.toLong() // fit-width: bitmap width == viewport width
        val pageHeightPx = (viewportWidthPx * WORST_CASE_PAGE_ASPECT).toLong()
        return pageWidthPx * pageHeightPx * BYTES_PER_PIXEL * MAX_CACHED_PAGES
    }
}

/**
 * Maximum cover image dimension at import — the "cover image size cap"
 * decision point of T0.2.
 *
 * Spec pin:
 *
 * > "Cover thumbnail size: 256 px longest side"
 * > — specs/domains/library/README.md, Configuration.
 *
 * Rationale: fb2 covers are decoded at import and stored as thumbnails
 * (`Book.coverPath`); the library grid is adaptive 2–3 columns, so a
 * longest side of 256 px is already above the rendered cell size on any
 * phone while keeping thumbnails (~256 KB ARGB_8888) cheap in storage and
 * Coil memory. The cap applies to the longest side so portrait and
 * landscape covers scale identically.
 */
object CoverImageCap {

    /**
     * Longest allowed side of a stored cover bitmap, in pixels.
     * Spec pin: "256 px longest side" (specs/domains/library/README.md,
     * Configuration).
     */
    const val MAX_DIMENSION_PX: Int = 256
}

/**
 * Metered-network download guard threshold — the "mobile-data guard
 * constant" decision point of T0.2 (ADR-010 p.5, nominal 20 MB).
 *
 * Spec pins:
 *
 * > "Metered-download guard. Before a first-open download on a metered
 * > network, the app checks the Drive file size: ≤ 20 MB downloads
 * > silently; > 20 MB shows a confirmation dialog ('book is X MB —
 * > download over mobile data?'). Wi-Fi never asks."
 * > — ADR-010, Decision p.5.
 *
 * > "Metered-download threshold: 20 MB (ADR-010)"
 * > — specs/domains/library/README.md, Configuration.
 *
 * UNIT, FIXED EXPLICITLY: decimal megabytes (SI MB, 1 MB = 1,000,000
 * bytes). The value is therefore 20 × 1,000,000 = 20,000,000 bytes.
 * Rationale for MB over MiB: the user-facing dialog copy and every spec
 * sentence express the threshold in "MB" ("book is X MB", ADR-010 p.5), so
 * the byte threshold must use the same decimal unit — then the size shown
 * in the dialog and the size compared against the guard are the same
 * number. (With an MiB threshold the dialog could show "book is 20 MB" for
 * a file the guard treats as over/under the limit; the ~2.4% difference
 * buys nothing but inconsistency.)
 *
 * Drive reports file sizes in bytes (`files.size`), so consumers compare
 * `size <= MAX_BYTES` directly; the dialog shows `size / 1_000_000` MB.
 */
object MobileDataGuardBytes {

    /**
     * Guard threshold in bytes: files at or below this size download
     * silently on a metered network; larger files ask first (ADR-010 p.5).
     * Unit fixed as decimal MB — see the object KDoc.
     */
    const val MAX_BYTES: Long = 20L * 1_000_000L

    /**
     * The same threshold expressed in its fixed unit (decimal MB), for
     * boundary tests and log copy. This is NOT the dialog's "X": per
     * ADR-010 p.5 the dialog always renders the book's own size
     * (`size / BYTES_PER_MB` MB), never this constant — see the object
     * KDoc for why the unit must stay decimal.
     */
    const val MAX_MB: Int = 20

    /**
     * Decimal bytes in one megabyte — the fixed unit divisor (1 MB =
     * 1,000,000 bytes, not 1 Mi = 1,048,576). Kept alongside [MAX_BYTES] so
     * the unit conversion is explicit at every use site.
     */
    const val BYTES_PER_MB: Long = 1_000_000L
}

/**
 * Deterministic ordering rule for the library grid's never-read group —
 * the "ordering rule inside the never-read group of the library sort"
 * decision point of T0.2.
 *
 * Implementation detail per ADR-011, v1-unspecified:
 *
 * > "the grid sorts by `lastReadAt` descending; books with null
 * > `lastReadAt` always come after all read books. [...] The order inside
 * > the never-read group is an implementation detail and stays unspecified
 * > in v1"
 * > — ADR-011, Decision p.1.
 *
 * This object fixes that unspecified detail in code (ADR-011 itself is not
 * edited): read books first by `lastReadAt` DESC, then the never-read
 * group ordered by import recency, then by unique id.
 *
 * Total-order argument (why the ORDER BY is fully deterministic):
 * 1. `(lastReadAt IS NULL) ASC` — read books (0) before never-read (1);
 * 2. `lastReadAt DESC` — most recently read first within read books
 *    (never-null there, so no undefined order);
 * 3. `addedAt DESC` — inside the never-read group (and as a tie-break
 *    among equal `lastReadAt`), newer imports come first;
 * 4. `bookId ASC` — final tie-break on the content-hash id, which is
 *    unique per book (ADR-002: SHA-256, first 16 hex chars), so the last
 *    key can never tie and the resulting order is total, stable across
 *    runs, and independent of SQLite's row-scan order.
 */
object NeverReadOrderingRule {

    /**
     * The full deterministic ORDER BY fragment for the library grid query
     * (Room/SQLite column names per the `Book` model: `lastReadAt`,
     * `addedAt`, `bookId` — see specs/domains/library/README.md, Core
     * Types). Append after `ORDER BY` in the DAO query.
     */
    const val ORDER_BY_SQL: String =
        "(lastReadAt IS NULL) ASC, lastReadAt DESC, addedAt DESC, bookId ASC"
}
