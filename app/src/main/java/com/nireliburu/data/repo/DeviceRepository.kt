package com.nireliburu.data.repo

/**
 * This installation's LWW device identity (ADR-002 `deviceId`; owner's
 * Phase 1 decision — a random UUID persisted in Room from first launch,
 * see [com.nireliburu.core.identity.DeviceId]).
 */
interface DeviceRepository {

    /**
     * Returns the stable device id, generating and persisting it on the
     * very first call. Consecutive calls return the same value.
     */
    suspend fun getOrCreate(): String
}
