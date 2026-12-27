package com.nireliburu.di

import android.content.Context
import androidx.room.Room
import com.nireliburu.core.identity.DeviceId
import com.nireliburu.data.local.BookDao
import com.nireliburu.data.local.DeviceDao
import com.nireliburu.data.local.NireLiburuDatabase
import com.nireliburu.data.local.PendingOpDao
import com.nireliburu.data.local.ProgressDao
import com.nireliburu.data.local.RoomBookRepository
import com.nireliburu.data.local.RoomDeviceRepository
import com.nireliburu.data.local.RoomProgressRepository
import com.nireliburu.data.local.RoomSyncQueueRepository
import com.nireliburu.data.repo.BookRepository
import com.nireliburu.data.repo.DeviceRepository
import com.nireliburu.data.repo.ProgressRepository
import com.nireliburu.data.repo.SyncQueueRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Wiring for the data layer (roadmap T1.2): the Room database + DAOs are
 * provided here, and the repository interfaces are bound to their Room
 * implementations. Nothing outside `data/local` ever sees a concrete DAO.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): NireLiburuDatabase =
        Room.databaseBuilder(context, NireLiburuDatabase::class.java, NireLiburuDatabase.NAME)
            .build()

    @Provides
    fun bookDao(db: NireLiburuDatabase): BookDao = db.bookDao()

    @Provides
    fun pendingOpDao(db: NireLiburuDatabase): PendingOpDao = db.pendingOpDao()

    @Provides
    fun progressDao(db: NireLiburuDatabase): ProgressDao = db.progressDao()

    @Provides
    fun deviceDao(db: NireLiburuDatabase): DeviceDao = db.deviceDao()

    /** Supplier of fresh device ids (the UUID generator, ADR-002 LWW). */
    @Provides
    fun newDeviceId(): () -> String = DeviceId::newDeviceId
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bookRepository(impl: RoomBookRepository): BookRepository

    @Binds
    @Singleton
    abstract fun syncQueueRepository(impl: RoomSyncQueueRepository): SyncQueueRepository

    @Binds
    @Singleton
    abstract fun progressRepository(impl: RoomProgressRepository): ProgressRepository

    @Binds
    @Singleton
    abstract fun deviceRepository(impl: RoomDeviceRepository): DeviceRepository
}
