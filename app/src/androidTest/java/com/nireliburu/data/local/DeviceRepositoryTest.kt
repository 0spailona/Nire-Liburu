package com.nireliburu.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.UUID

/**
 * The device identity (ADR-002 LWW tie-break; owner's Phase 1 decision: a
 * random UUID persisted in Room from the first call) must be stable within
 * an installation's database and unique across databases.
 */
@RunWith(AndroidJUnit4::class)
class DeviceRepositoryTest {

    private lateinit var db: NireLiburuDatabase
    private lateinit var repo: RoomDeviceRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NireLiburuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomDeviceRepository(db.deviceDao()) { UUID.randomUUID().toString() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private val UUID_REGEX =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

    @Test
    fun firstCallGeneratesCanonicalUuid() = runBlocking {
        val id = repo.getOrCreate()
        assertTrue("id=$id", UUID_REGEX.matches(id))
        assertEquals(36, id.length)
    }

    @Test
    fun consecutiveCallsReturnTheSameId() = runBlocking {
        val first = repo.getOrCreate()
        val second = repo.getOrCreate()
        assertEquals(first, second)
    }

    @Test
    fun interleavedFirstCallsAgreeOnOnePersistedId() = runBlocking {
        // The race the IGNORE insert covers: first calls interleaved at the
        // suspension points (async on the runBlocking event loop, not true
        // parallelism) may all generate an id, but they must agree on the
        // single persisted row.
        val ids = (1..4).map { async { repo.getOrCreate() } }.map { it.await() }
        assertEquals(1, ids.distinct().size)
        assertEquals(db.deviceDao().get()!!.deviceId, ids.first())
    }

    @Test
    fun idSurvivesUsingOnlyTheDao() = runBlocking {
        val generated = repo.getOrCreate()
        assertEquals(generated, db.deviceDao().get()!!.deviceId)
    }

    @Test
    fun separateInstallationsGetDistinctIds() = runBlocking {
        val idA = repo.getOrCreate()

        // A fresh database (another installation) yields a different id.
        val freshContext = ApplicationProvider.getApplicationContext<Context>()
        val freshDb = Room.inMemoryDatabaseBuilder(freshContext, NireLiburuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val freshRepo = RoomDeviceRepository(freshDb.deviceDao()) {
                UUID.randomUUID().toString()
            }
            val idB = freshRepo.getOrCreate()
            assertTrue("idB=$idB", UUID_REGEX.matches(idB))
            assertNotEquals(idA, idB)
        } finally {
            freshDb.close()
        }
    }
}
