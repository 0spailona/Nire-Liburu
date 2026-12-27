package com.nireliburu.core.model

import kotlinx.serialization.json.Json

/**
 * The single JSON configuration for progress documents (roadmap T1.1;
 * kotlinx.serialization per ADR-005).
 *
 * - `classDiscriminator = "kind"` — the position discriminator string of
 *   schema v1 (ADR-002: `"kind": "charOffset" | "page"`);
 * - `encodeDefaults = true` — `schema` is written even though it defaults
 *   to 1, so the emitted JSON always carries the schema field;
 * - `ignoreUnknownKeys = true` — v1 readers stay tolerant to unknown fields
 *   (contract's breaking-change checklist: "keep v1 readers tolerant").
 *
 * No pretty printing: the golden-file test pins the exact wire bytes, and
 * Drive stores compact JSON (`application/json` per the contract).
 */
val ProgressJson: Json = Json {
    classDiscriminator = "kind"
    encodeDefaults = true
    ignoreUnknownKeys = true
    prettyPrint = false
}
