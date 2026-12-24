# ADR-012: Drive API client — Retrofit/OkHttp against Drive REST v3

## Status

Accepted

## Context

ADR-005 left the exact Drive client open ("Google Drive API v3 (REST, via
generated client or OkHttp/Retrofit wrapper)") with a `<!-- TODO: verify
exact client choice during implementation -->` marker, and its negative
consequences note that "Drive API v3 has no first-class Kotlin coroutine
client". The stack is Kotlin + coroutines/Flow (ADR-005); all Drive access
is funneled through the thin wrapper mandated by the boundary rule in
[Drive Storage Contract](../contracts/drive-storage.md), which prescribes:

- exact REST shapes: `files.list` with `q`/`spaces`, `files.create`,
  `files.get(alt=media)`, `files.update` (PATCH semantics);
- resumable upload (`files.create` resumable) **for files > 5 MB** — the
  contract's books clause; ADR-010's metered-download guard threshold is
  20 MB (a confirmation gate, not a size cap — larger books still download
  after user confirmation);
- error mapping by HTTP status (401 → silent re-auth + one retry, 403 rate
  limit / 5xx → WorkManager backoff, 404 → domain-valued outcomes);
- `TokenProvider.token(): String` supplying a valid access token (mechanism
  decided separately in [ADR-013](./013-oauth-client-mechanism.md)).

Google's current documentation (fetched 2026-09) positions the REST surface
as first-class: "The Google Drive API is built on HTTP and JSON, so any
standard HTTP client can send requests to it and parse the responses"
(developers.google.com/workspace/drive/api/guides/downloads). The
manage-uploads guide documents the resumable upload as three plain HTTP
steps — initiate with `uploadType=resumable`, receive a `Location` session
URI ("expires after one week"), then `PUT` the bytes — i.e., nothing in the
required feature set needs Google's Java client stack
(developers.google.com/workspace/drive/api/guides/manage-uploads).

## Decision

Use **Retrofit + OkHttp with kotlinx.serialization against the Drive API v3
REST endpoints**, hand-wrapping only the resumable upload, behind the
contract interfaces (`data.drive` package). No Google API client library.

1. One Retrofit service per contract interface group: `DriveBooksApi`,
   `DriveProgressApi`. Every endpoint mirrors 1:1 the REST calls listed in
   the contract; request/response DTOs use kotlinx.serialization (already
   the stack's JSON layer per ADR-005).
2. The access token is attached by an OkHttp interceptor reading
   `TokenProvider`; 401/403/5xx/404 responses surface as typed errors at the
   wrapper boundary exactly per the contract's error-propagation table —
   raw `retrofit2.Response`/`HttpException` never leaks past `data.drive`.
3. Uploads: simple/multipart for files ≤ 5 MB; resumable for larger files,
   implemented directly with OkHttp (initiate `POST
   …/upload/drive/v3/files?uploadType=resumable` → session URI from
   `Location` → `PUT` with streamed body). The session URI is persisted so
   an interrupted upload resumes instead of restarting (WorkManager retry
   from ADR-003/ADR-001).
4. All wrapper methods are `suspend` functions; no callback adapters, no
   blocking calls on `Dispatchers.IO` inside the wrapper.

Rationale:

- The coroutine story: Retrofit's `suspend` support is native; the
  alternative Java client is synchronous and would need executor wrapping.
- The contract's boundary rule wants a *thin* wrapper with contract-shaped
  errors; a hand-written service maps to the contract verbatim, while a
  generated client inserts its own model/error layer to be re-mapped.
- The resumable protocol is documented as plain HTTP and fits our book
  sizes: a single-chunk `PUT` with `Content-Length` known is sufficient
  for the 20 MB-class books the ADR-010 guard streams silently; chunked
  resumption stays available via the session URI for anything larger.
- Dependency footprint: Retrofit + OkHttp are two explicit additions when
  Phase 5 lands the client (the stack catalog defers them there — no
  network engine is on the classpath before that); kotlinx.serialization
  is already the stack's JSON layer (ADR-005). `google-api-services-drive`
  would add the legacy `google-http-client` dependency tree (Apache/Java
  transports, its own JSON factory) on top.

Supports: [ADR-005](./005-technology-stack.md) (resolves the Drive-row
alternative "OkHttp/Retrofit wrapper" and its verification TODO; async row
"Coroutines + Flow, incl. Drive API calls"); the boundary rule and upload
clause of [Drive Storage Contract](../contracts/drive-storage.md);
[ADR-007](./007-progress-in-visible-drive-folder.md) (the wrapper's calls
carry only the `drive.file` scope token).

## Consequences

Positive:

- Coroutine-native client; no executor bridging, no blocking I/O behind a
  `Flow` facade.
- The contract and the HTTP layer stay visually identical: auditing sync
  behavior means reading one small service file per interface group.
- Error mapping is centralized in the interceptor/`Response` handling; the
  404-means-`NoProgress`-not-an-error rule lives in one place.
- No legacy Google HTTP stack in the dependency graph; smaller APK, no
  transitive JSON-factory conflicts with kotlinx.serialization.
- Resumable session URIs (valid up to one week per Google's upload guide)
  give WorkManager retries a real resume point for large books.

Negative:

- The resumable upload is our code: initiation, `Location` capture, `PUT`
  and resume logic must be written and unit-tested (Robolectric-friendly:
  pure OkHttp). This is the price of skipping the Java client's uploader.
- DTOs must track the Drive REST API by hand; a field the app needs that is
  not in a DTO is a code change, not a library upgrade. Surface area is
  small (files resource only), so drift risk is low.
- No typed models for API parts we never call — fine for v1, a rewrite
  trigger only if the app grows beyond the `files` resource.

## Alternatives Considered

- **`google-api-services-drive` (Java client library)** — the strongest
  alternative: typed models and a built-in resumable uploader
  (`MediaHttpUploader`). Rejected: it belongs to the older Google API
  Client Libraries generation ("the older Google API Client Libraries" per
  Google's client-library guidance), exposes a synchronous Java API that
  must be wrapped for coroutines anyway, pulls the `google-http-client`
  dependency tree with its own JSON layer, and hides the upload
  session-URI semantics the WorkManager retry policy wants to control.
  ADR-005's coroutine note ("with coroutine adapters") acknowledged this
  friction; this ADR resolves it toward REST.
- **Raw OkHttp without Retrofit** — fewest dependencies, but re-implements
  request building/response parsing Retrofit provides for free; rejected
  as needless minimalism given Retrofit is already named in ADR-005.
- **Play-services Drive client (`com.google.android.gms.drive`)** —
  rejected: current Google guidance for Android (AuthorizationClient pages,
  Drive REST guides, fetched 2026-09) routes apps through Credential
  Manager + AuthorizationClient + REST calls and does not feature this
  client; building on it would couple storage to a legacy surface outside
  the documented path.
- **GraphQL or batch-only designs** — rejected: GraphQL is not offered by
  Drive API v3 at all, and batch — although the API supports it
  (developers.google.com/drive/v3/web/batch, fetched 2026-12) — gains
  nothing under the open/close sync model (a handful of requests per
  session, ADR-003).
