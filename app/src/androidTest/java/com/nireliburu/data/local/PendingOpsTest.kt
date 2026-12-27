package com.nireliburu.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * Roadmap T1.2 AC (instrumented Room): pending ops are queryable by
 * bookId, one row per book, newer close replaces the older payload.
 */
@RunWith(AndroidJUnit4::class)
class PendingOpsTest {

    private lateinit var db: NireLiburuDatabase
    private lateinit var repo: RoomSyncQueueRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, NireLiburuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db = database
        repo = RoomSyncQueueRepository(database.pendingOpDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun enqueueThenReadByBookId() = runBlocking {
        val op = PendingOpEntity(
            bookId = "0f2a9c1d2e3b4f56",
            enqueuedAt = 100L,
            payload = "{\"schema\":1}",
        )
        repo.enqueue(op)
        assertEquals(op, repo.pendingFor("0f2a9c1d2e3b4f56"))
    }

    @Test
    fun newerCloseReplacesOlderPayloadForSameBook() = runBlocking {
        repo.enqueue(
            PendingOpEntity("aaaaaaaaaaaaaaaa", enqueuedAt = 100L, payload = "old"),
        )
        repo.enqueue(
            PendingOpEntity("aaaaaaaaaaaaaaaa", enqueuedAt = 200L, payload = "new"),
        )

        val row = repo.pendingFor("aaaaaaaaaaaaaaaa")
        assertNotNull(row)
        assertEquals("new", row!!.payload)
        assertEquals(1, repo.allPending().size)
    }

    @Test
    fun allPendingIsOldestFirst() = runBlocking {
        repo.enqueue(PendingOpEntity("bbbbbbbbbbbbbbbb", enqueuedAt = 300L, payload = "b"))
        repo.enqueue(PendingOpEntity("aaaaaaaaaaaaaaaa", enqueuedAt = 100L, payload = "a"))
        repo.enqueue(PendingOpEntity("cccccccccccccccc", enqueuedAt = 200L, payload = "c"))

        assertEquals(
            listOf("aaaaaaaaaaaaaaaa", "cccccccccccccccc", "bbbbbbbbbbbbbbbb"),
            repo.allPending().map { it.bookId },
        )
    }

    @Test
    fun clearRemovesOnlyTheRequestedBook() = runBlocking {
        repo.enqueue(PendingOpEntity("aaaaaaaaaaaaaaaa", 100L, "a"))
        repo.enqueue(PendingOpEntity("bbbbbbbbbbbbbbbb", 200L, "b"))

        repo.clear("aaaaaaaaaaaaaaaa")

        assertNull(repo.pendingFor("aaaaaaaaaaaaaaaa"))
        assertNotNull(repo.pendingFor("bbbbbbbbbbbbbbbb"))
    }

    @Test
    fun pendingForUnknownBookIsNull() = runBlocking {
        assertNull(repo.pendingFor("ffffffffffffffff"))
    }
}
