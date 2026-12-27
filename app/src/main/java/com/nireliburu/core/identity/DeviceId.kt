package com.nireliburu.core.identity

import java.util.UUID

/**
 * Device identity for the progress model — the "deviceId" decision point
 * of the owner's Phase 1 review (specs do not pin the origin: ADR-002 uses
 * `deviceId` only as an LWW tie-break and a JSON field, without defining
 * how it is produced).
 *
 * Decision (owner-selected): a random [UUID], generated once at first
 * launch and persisted locally. It is:
 *
 * - **stable per installation** — the LWW tie-break "lexicographically
 *   greater `deviceId` wins" (ADR-002) stays consistent across every push
 *   this device makes, and the sync invariant "`revision` strictly
 *   increases per book per device" is per this same identity;
 * - **not derived from the Google account** — sign-in is optional (local
 *   mode, ADR-001/003) and switching accounts must not rewrite history
 *   (the tie-break would change mid-stream); account identity is handled
 *   by the auth domain (Phase 5), never by the progress model;
 * - **not reusing SSAID** — the owner rejected Android ID: it resets on
 *   factory reset and is access-restricted; a random UUID has neither
 *   problem and needs no permissions.
 *
 * Persistence lives in the Room database (a single-row table), because
 * ADR-005 fixes the stack exactly — Room is the only sanctioned local
 * store ("books metadata, progress cache, pending sync queue"); no
 * SharedPreferences/DataStore dependency exists or may be added.
 */
object DeviceId {

    /**
     * Generates a fresh device id: the canonical dashed UUID string
     * (`xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`, lowercase). The format is
     * opaque to the model — LWW compares deviceId strings lexicographically
     * only for tie-breaking, so any stable per-device representation works;
     * the canonical UUID form is self-describing and collision-free.
     */
    fun newDeviceId(): String = UUID.randomUUID().toString()
}
