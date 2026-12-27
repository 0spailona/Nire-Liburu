package com.nireliburu.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Single-row device identity DAO (the `deviceId` LWW tie-break, ADR-002;
 * owner's Phase 1 decision — see [com.nireliburu.core.identity.DeviceId]).
 */
@Dao
interface DeviceDao {

    @Query("SELECT * FROM device WHERE id = 0")
    suspend fun get(): DeviceEntity?

    /**
     * IGNORE makes concurrent first-run inserts pick a single winner row;
     * callers must read back via [get] after inserting (see
     * [RoomDeviceRepository.getOrCreate]).
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: DeviceEntity)
}
