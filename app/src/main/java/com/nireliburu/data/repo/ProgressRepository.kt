package com.nireliburu.data.repo

import com.nireliburu.data.local.ProgressEntity
import kotlinx.coroutines.flow.Flow

/**
 * Local reading-position cache (roadmap T1.2; ADR-005 "progress cache").
 * The reader (T4.1) persists here on page turn, close and `onStop`.
 */
interface ProgressRepository {

    suspend fun save(progress: ProgressEntity)

    suspend fun cachedFor(bookId: String): ProgressEntity?

    fun observe(bookId: String): Flow<ProgressEntity?>

    suspend fun delete(bookId: String)
}
