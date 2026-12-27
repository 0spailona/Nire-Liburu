package com.nireliburu.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Single-row table holding this installation's `deviceId` — the LWW
 * tie-break identity of ADR-002 (owner's Phase 1 decision: a random UUID
 * generated at first launch and persisted in Room, the only sanctioned
 * local store per ADR-005; see [com.nireliburu.core.identity.DeviceId]).
 *
 * The row is written once, on first access, and never updated afterwards:
 * "lexicographically greater deviceId wins" requires the id to stay stable
 * across every push this device makes.
 */
@Entity(tableName = "device")
data class DeviceEntity(
    /** Always [SINGLE_ROW_ID] — the table holds exactly one row. */
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    /** Canonical dashed lowercase UUID string. */
    val deviceId: String,
) {
    companion object {
        const val SINGLE_ROW_ID: Int = 0
    }
}
