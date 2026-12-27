package com.nireliburu.core.model

import java.time.OffsetDateTime

/**
 * Last-write-wins resolution between two progress documents — a pure
 * function (roadmap T1.1; ADR-002 Decision p.4):
 *
 * > "last-write-wins (LWW) by comparing an RFC 3339 UTC `updatedAt`
 * > timestamp (device clock) plus a monotonically increasing `revision`
 * > counter per book [...]; on equal timestamps the higher `revision` wins,
 * > on full tie the lexicically greater `deviceId` wins, making resolution
 * > deterministic and total."
 *
 * The sync-domain invariant phrases the same order as
 * `updatedAt` desc → `revision` desc → `deviceId` desc.
 *
 * Timestamps are compared as instants: inputs are parsed with
 * [OffsetDateTime.parse] (RFC 3339 accepts both `Z` and numeric UTC
 * offsets), so clock representations in different timezones but equal
 * instants compare equal — the resolution depends on the moment, not the
 * rendering. This is the branch the roadmap's "timezone/clock-skew inputs"
 * tests cover.
 *
 * Full tie (equal instant, equal revision, equal deviceId — e.g. the same
 * device pushed twice with an unchanged clock): [winner] returns the first
 * argument. The keys are equal, so either argument is a valid LWW outcome;
 * fixing "first argument wins" makes the function total and stable for a
 * given argument order (a swap merely swaps the result, never flips on the
 * same inputs).
 */
object Lww {

    /**
     * Returns the progress document that wins under LWW.
     *
     * @param local the record held locally (first argument; also the winner
     *   on a full tie).
     * @param remote the record fetched from Drive (second argument).
     */
    fun winner(local: ProgressRecord, remote: ProgressRecord): ProgressRecord {
        val localTime = instant(local.updatedAt)
        val remoteTime = instant(remote.updatedAt)
        if (localTime != remoteTime) {
            return if (localTime > remoteTime) local else remote
        }
        if (local.revision != remote.revision) {
            return if (local.revision > remote.revision) local else remote
        }
        if (local.deviceId != remote.deviceId) {
            return if (local.deviceId > remote.deviceId) local else remote
        }
        return local
    }

    private fun instant(updatedAt: String): java.time.Instant =
        OffsetDateTime.parse(updatedAt).toInstant()
}
