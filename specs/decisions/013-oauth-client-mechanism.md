# ADR-013: OAuth client mechanism — Credential Manager for sign-in, AuthorizationClient for the Drive access token, per-build-type GCP OAuth clients keyed by SHA-1

## Status

Accepted

## Context

ADR-005 chose Credential Manager + GoogleIdToken for sign-in but flagged
that "OAuth token refresh for Drive must be handled manually". The auth
domain spec routes all Drive calls through `TokenProvider.token(): String`
("valid access token, silent refresh") and leaves the client-id mechanism
open (`<!-- TODO: verify mechanism during setup -->` in
[Authentication Domain](../domains/auth/README.md)). The Drive Storage
Contract requires the token to carry **only** the `drive.file` scope
(ADR-007; "No other scope is requested").

Current documentation (all fetched 2026-09) fixes the shape of the problem:

- Credential Manager is an **authentication** product: `GetGoogleIdOption`
  produces `GoogleIdTokenCredential`, i.e. an **ID token** — proof of who
  the user is. It does not yield a Drive-capable access token.
- Authorization for Google APIs is a separate mechanism: Play services
  `AuthorizationClient.authorize(AuthorizationRequest)` "requests
  authorization to access the Google data associated with a signed-in
  account" and "returns tokens in the result" when the scopes were granted
  before (silent), otherwise returns a `PendingIntent` for the interactive
  grant — plus `clearToken` and `revokeAccess`
  (developers.google.com/android/reference/…/AuthorizationClient).
  `AuthorizationRequest.setRequestedScopes` carries the scope list (here:
  the single `drive.file` URI).
- Android OAuth clients are bound to the app's signing identity:
  "Certain Google Play services (such as Google Sign-in) require you to
  provide the SHA-1 of your signing certificate so we can create an OAuth2
  client" (developers.google.com/android/guides/client-auth). The debug
  keystore and the release key therefore need **separate OAuth clients**
  under one GCP project.
- The `drive.file` grant is per file, for files "you open with an app or
  that the user shares with an app" (developers.google.com/workspace/drive/
  api/guides/api-specific-auth). Whether a grant covers the sibling OAuth
  clients of the same GCP project is not stated by Google's documentation
  <!-- TODO: verify whether debug and release clients see the same
  drive.file-created files, or whether each client re-grants from scratch
  -->.

## Decision

1. **One GCP project, two OAuth clients — "Nire-Liburu (debug)" and
   "Nire-Liburu (release)"** — Android type, package name
   `com.nireliburu`, distinguished by SHA-1 (debug keystore vs release
   key; `keytool`/`gradlew signingReport` per Google's client-auth guide;
   Play App Signing SHA-1 from Play Console **App Integrity** when Play
   distribution starts).
2. **Sign-in (authentication)** — Credential Manager `GetGoogleIdOption`
   with `setServerClientId(<web client id>)`, exactly as Google's Sign
   with Google guide prescribes: "you must pass your 'server' client ID to
   the `setServerClientId` method" — a **Web application** OAuth client in
   the same project (third client, no SHA-1). The resulting
   `GoogleIdTokenCredential` supplies email/displayName for
   `AccountState` (auth domain spec) and is the account anchor.
3. **Drive authorization** — `AuthorizationClient.authorize()` with
   `setRequestedScopes(drive.file)`; silent-token path preferred, the
   returned `PendingIntent` launched only when the user's grant is missing
   or was revoked. `revokeAccess()` is called on sign-out.
4. **Access-token supply** — `TokenProvider` implementation:
   - hold the last `(token, expiresAt)` pair in memory;
   - return the cached token while it is fresh;
   - otherwise call `authorize()` again (silent when a grant exists) and
     update the cache;
   - on `GetCredentialException`/`AuthorizationException` resolvable only
     interactively, surface the pending intent through the auth domain;
     the WorkManager retry path of the contract (401 → silent re-auth,
     one retry, then sign-out prompt) treats it as `AuthError`.
   Access/refresh-token persistence beyond the in-memory pair is not
   added: re-calling `authorize()` re-mints a short-lived access token
   from the Play-services grant without us storing any long-lived secret
   — matching Google's installed-app threat model ("installed apps …
   cannot keep secrets", developers.google.com/identity/protocols/oauth2/
   native-app). This covers the open ADR-005 refresh TODO for our
   serverless case: silent re-authorization replaces manual refresh-token
   handling.
5. **Client id delivery** — client ids are not secrets, but they are
   per-build-type configuration: `resValue`/manifest placeholder per
   build type injected at build time from `local.properties` /
   environment variables in CI (never hardcoded in git); the web client
   id for `setServerClientId` ships the same way. This closes the
   mechanism TODO in the auth domain spec's Configuration section.
6. **Single scope invariant** — no scope other than `drive.file` is
   requested anywhere: the `AuthorizationRequest` carries exactly this
   scope (`https://www.googleapis.com/auth/drive.file`), and the
   Credential Manager ID-token flow requests no OAuth scopes at all;
   `drive.appdata` stays dropped (ADR-007), and no `requestOfflineAccess`
   is used (that path returns a server auth code for a *server*
   refresh-token exchange — nothing in this architecture consumes it,
   ADR-001).

Rationale: Google's current guidance separates authentication (Credential
Manager, ID token) from authorization (AuthorizationClient, access token)
on Android; faking authorization with the deprecated
`GoogleAuthUtil.getToken`/`GoogleSignInAccount.serverAuthCode` tricks would
build on deprecated surfaces. Debug/release client separation via SHA-1 is
Google's own keying mechanism, so it costs nothing extra and keeps debug
signing (any machine's debug keystore) working without touching the
release client.

Supports: [ADR-005](./005-technology-stack.md) ("Credential Manager +
GoogleIdToken / Google Identity API" row and its manual-refresh negative
consequence); [ADR-007](./007-progress-in-visible-drive-folder.md)
("The app requests a single OAuth scope: `drive.file`"); the
`TokenProvider` interface and 401 handling of
[Drive Storage Contract](../contracts/drive-storage.md).

## Consequences

Positive:

- Both token surfaces are current, Play-services-maintained APIs; no
  deprecated `GoogleAuthUtil`/`GoogleSignIn` code paths.
- No long-lived secret is stored by the app; sign-out (`clearToken` +
  `revokeAccess` + local wipe) leaves nothing usable behind (auth domain
  invariant: sign-out never deletes books/progress).
- Debug and release cannot pollute each other's consent audit trail;
  consent for the release client is granted only by release-build users.
- A debug build on a fresh machine just works: only the debug SHA-1
  client is involved.

Negative:

- Two new Google-side artifacts to create and keep aligned with CI
  (debug/release client ids), plus the web client for
  `setServerClientId` — three client ids for one app.
- The interaction between per-file `drive.file` grants and sibling OAuth
  clients of one project is undocumented
  <!-- TODO: verify with a debug/release device experiment during
  implementation; if each client must re-grant, the first Drive operation
  in a release build re-prompts once and caches its own grant -->.
- `AuthorizationClient` requires Google Play services on the device;
  a device without it cannot enter CLOUD mode (LOCAL mode, ADR-003, is
  unaffected). Failure surfaces as `AuthError` per the contract.
- Token lifetime management (proactive refresh margin, clock skew) is our
  code, not a library's.

## Alternatives Considered

- **App-auth code + refresh-token flow implemented by hand (PKCE custom
  scheme per Google's installed-app OAuth guide)** — the raw protocol
  under everything above; rejected: re-implements what AuthorizationClient
  already does (grant storage, silent minting, revocation) with more
  moving parts and more room for security mistakes in a single-developer
  project. Remains the fallback if AuthorizationClient proves unable to
  serve `drive.file` on some device class.
- **Firebase Auth (`GoogleAuthProvider.getCredential(idToken, …)`)**
  rejected: introduces the Firebase SDK family for one `getIdToken()`
  call; ADR-001 explicitly rejected the Firebase ecosystem, and its
  credential is again an ID token — the access-token problem would remain.
- **Single OAuth client for debug and release** — rejected: Google's
  client-auth model provisions an OAuth2 client per signing
  certificate's SHA-1, and keeping one client per build type keeps each
  build type's client id stable and its consent trail separate.
  Collapsing both build types into one client couples them to a single
  id, which breaks when the release key is rotated (the debug client id
  would then be wrong in production configs).
- **Separate GCP projects for debug and release** — rejected: the Drive
  files live in the *user's* Drive, not a project; but two projects would
  split consent screens, quotas, and (likely, per the per-file grant
  model) file visibility between build types for no offsetting benefit.
- **Deprecated `GoogleAuthUtil`/`GoogleSignInAccount.getServerAuthCode`
  tricks** — rejected outright: deprecated APIs, and the same
  server-oriented auth-code detour `requestOfflineAccess` traps.
