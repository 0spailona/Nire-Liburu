# agents.md

Guidance for AI agents (and humans) working in this repository.

## About

**Nire-Liburu** ("my note book") is an Android book reader (txt, fb2,
fb2.zip, pdf) with optional Google Drive progress sync. See [README.md](README.md).

## Current state

The repository contains a working Android skeleton (Phase 0, tasks T0.1–T0.2
of the roadmap): a Compose app under `app/` with Hilt and WorkManager wired
(Room and the rest of the ADR-005 stack ride on the classpath until their
phases land; the Drive REST client is the exception — added in Phase 5 per
ADR-012) and unit tests passing, plus the design-stage spec tree under `specs/`.
Read [specs/INDEX.md](specs/INDEX.md) first — it holds the dependency graph
and the reading order. The specs are authoritative: when code and spec
disagree, fix the code (specs/roadmap.md, Execution rules).

## Project layout

- `app/` — the Android application module (namespace `com.nireliburu`):
  Compose/Material 3 UI scaffold, design constants in
  `app/src/main/java/com/nireliburu/core/AppConfig.kt`.
- `specs/` — Markdown specs: architecture overview, domain READMEs
  (`specs/domains/`), contracts (`specs/contracts/`), decision records
  (`specs/decisions/`), roadmap. Format and update protocol: `specs/META.md`.
- `gradle/libs.versions.toml` — the dependency catalog (ADR-005 stack;
  version-pinned, no floating ranges).
- `README.md`, `agents.md` — project overview and this guidance.

## Build / test commands

Run from the repository root:

- `./gradlew assembleDebug` — build the debug APK.
- `./gradlew testDebugUnitTest` — unit tests (JUnit Jupiter 6.x — the
  Jupiter-platform continuation of ADR-005's "JUnit 5" row — + Robolectric).
- `./gradlew lintDebug` — Android lint.

Java 17 compile target (`app/build.gradle.kts` compileOptions); Android SDK
35 compile/target, minSdk 26. No ktlint/detekt/.editorconfig formatter is
configured yet — match the existing style by eye and keep the Kotlin/Gradle
files consistent with the surrounding code.

Known lint findings deferred by design: MissingApplicationIcon (launcher
branding lands with the Phase 7 beta-APK work), LockedOrientationActivity /
DiscouragedApi (portrait lock is mandated by ADR-009 p.1; the ADR-014 SDK
raise re-opens it — re-validated at T7.2), OldTargetApi
(the SDK 35 target/compile pin supersedes ADR-005's 'latest stable' row
in part — ADR-014; raised with the Phase 7 beta-APK work) and
NotShrinkingResources (resource shrinking lands with the T7.2 release
work, together with real keep rules). Informational version-drift
warnings (NewerVersionAvailable, GradleDependency,
AndroidGradlePluginVersion) are inherent to the pinned-version policy —
do not chase them.

## Rules for agents

- Do not fabricate structure, commands, or conventions that are not present in
  the repository. Verify against the actual files first.
- Content is Markdown (`*.md`), written in English or Russian; code and
  commit messages in English.
- Specs are the source of truth. Never edit an accepted ADR to fit code —
  write a new ADR and mark the old one superseded (specs/WORKFLOW.md;
  roadmap Execution rules p.2).
- Unverified spec claims carry `<!-- TODO: verify -->` markers
  (specs/META.md); close a marker when the deciding artifact lands, citing
  it. Markers inside accepted ADRs are immutable (WORKFLOW rule) — record
  the resolution in the updatable spec or the code artifact instead.
- Do not commit secrets, personal data, or large binary files.

## Git workflow

- One task per branch; the task's acceptance criteria are the definition
  of done (specs/roadmap.md, Execution rules p.1).
- Commit messages: English, imperative mood (e.g. `Add agents.md`).
