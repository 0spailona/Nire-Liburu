# ADR-014: Target/compile SDK pinned at 35 for Phase 0 — raised with the Phase 7 beta-APK work

## Status

Accepted

## Context

ADR-005's stack table pins the Target SDK row as "latest stable at build
time" (required for beta APK distribution), and roadmap T0.1 requires
"target/compile per ADR-005". The Phase 0 skeleton was brought up with
`compileSdk = targetSdk = 35`, and the dependency catalog was selected
to fit that pin: Coil 3.4.0 is the newest line whose `aar-metadata`
minCompileSdk is ≤ 35 (3.5.0+ requires 36/37 — verified from the AARs;
see the catalog's Coil comment), and Compose BOM 2026.06.01 pins
ui 1.11.4 with minCompileSdk 35. Lint (`OldTargetApi`) reports the
current stable compileSdk as 37, so the pin sits two API levels below
"latest stable" — and no spec, comment, or ADR recorded a decision to
hold back, leaving a standing spec/code divergence.

## Decision

`compileSdk` and `targetSdk` stay pinned at **35** through Phase 0.
This supersedes in part the ADR-005 Target SDK row. The pin is
revisited as part of the Phase 7 beta-APK work (T7.2), where Google
Play's target-API requirements actually bind: the SDK is raised to the
then-current stable level that Play requires, together with any stack
bumps that raise `minCompileSdk` (e.g. the Coil line), re-running the
AAR-metadata checks recorded in the catalog.

Supersedes in part:

- [ADR-005](./005-technology-stack.md) — replaces the "Target SDK:
  latest stable at build time" row with an explicit Phase 0 pin; the
  Min SDK (26) row and every other stack row are unaffected.

## Consequences

Positive:

- The hold-back is an explicit, dated decision instead of silent
  divergence between an accepted ADR and the build files.
- The toolchain state verified green at 35 (clean build, 2/2 unit
  tests, lint 0 errors; AAR-metadata compatibility checks recorded in
  the catalog) stays the checked baseline; no speculative churn.

Negative:

- Android 16/17 behavior surfaces (API 36/37) remain untested until the
  raise; the raise at T7.2 is mandatory (Play's target-API floor), not
  optional, and may drag dependency bumps along with it.
- The raise re-opens ADR-009 p.1: starting with Android 16, fixed screen
  orientations are ignored in most cases on large screens (lint
  `DiscouragedApi` warns on the manifest lock today), so the portrait
  lock stops being guaranteed once targetSdk passes 35. The lock must be
  re-validated — or re-decided in a new ADR — at T7.2.
- Until the raise, ADR-005's Target SDK row is only partially honored —
  reviewers must consult this ADR, not just ADR-005.

## Alternatives Considered

- **Raise compile/target to 37 now** (literal ADR-005 conformance) —
  rejected: it contradicts the recorded stack selection (Coil 3.4.0 and
  Compose BOM 2026.06.01 are verified against 35), forces a
  re-verification pass over every AndroidX line's minCompileSdk, and
  enforces two generations of platform behavior changes on a skeleton
  with no UI to exercise them. The raise is unavoidable exactly once —
  at beta distribution (T7.2) — and belongs there, next to the
  requirement that motivates it.
- **Leave the hold-back implicit** — rejected: it is precisely the
  unrecorded-decision state this ADR closes; the divergence would keep
  resurfacing in review after review.
