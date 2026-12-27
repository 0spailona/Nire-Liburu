package com.nireliburu.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Local progress cache DAO (roadmap T1.2; the reading domain persists a
 * position at minimum on page turn, on close and on `onStop`).
 */
@Dao
interface ProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(progress: ProgressEntity)

    @Query("SELECT * FROM progress WHERE bookId = :bookId")
    suspend fun byBookId(bookId: String): ProgressEntity?

    @Query("SELECT * FROM progress WHERE bookId = :bookId")
    fun observe(bookId: String): Flow<ProgressEntity?>

    @Query("DELETE FROM progress WHERE bookId = :bookId")
    suspend fun delete(bookId: String)

    @Query("SELECT COUNT(*) FROM progress")
    suspend fun count(): Int
}
