package com.nireliburu.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nireliburu.core.model.BookFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * The local progress cache (ADR-005 "progress cache"; reading domain:
 * persisted on page turn / close / onStop) — save, read, replace, delete.
 */
@RunWith(AndroidJUnit4::class)
class ProgressCacheTest {

    private lateinit var db: NireLiburuDatabase
    private lateinit var repo: RoomProgressRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, NireLiburuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db = database
        repo = RoomProgressRepository(database.progressDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun charOffsetProgress(
        bookId: String,
        offset: Int,
        revision: Long = 1,
    ) = ProgressEntity(
        bookId = bookId,
        format = BookFormat.FB2,
        positionKind = "charOffset",
        charOffset = offset,
        page = null,
        percent = 0.42f,
        revision = revision,
        updatedAt = 1_000L,
    )

    @Test
    fun saveAndReadBack() = runBlocking {
        val progress = charOffsetProgress("0f2a9c1d2e3b4f56", offset = 104857)
        repo.save(progress)
        assertEquals(progress, repo.cachedFor("0f2a9c1d2e3b4f56"))
    }

    @Test
    fun newerSaveReplacesOlder() = runBlocking {
        repo.save(charOffsetProgress("aaaaaaaaaaaaaaaa", offset = 100, revision = 1))
        repo.save(charOffsetProgress("aaaaaaaaaaaaaaaa", offset = 500, revision = 2))
        val cached = repo.cachedFor("aaaaaaaaaaaaaaaa")!!
        assertEquals(500, cached.charOffset)
        assertEquals(2L, cached.revision)
    }

    @Test
    fun pdfPageProgressRoundTrips() = runBlocking {
        val pageProgress = ProgressEntity(
            bookId = "bbbbbbbbbbbbbbbb",
            format = BookFormat.PDF,
            positionKind = "page",
            charOffset = null,
            page = 12,
            percent = 0.5f,
            revision = 7,
            updatedAt = 2_000L,
        )
        repo.save(pageProgress)
        assertEquals(pageProgress, repo.cachedFor("bbbbbbbbbbbbbbbb"))
    }

    @Test
    fun observeEmitsTheCurrentRow() = runBlocking {
        val progress = charOffsetProgress("cccccccccccccccc", offset = 42)
        repo.save(progress)
        assertEquals(progress, repo.observe("cccccccccccccccc").first())
    }

    @Test
    fun deleteRemovesTheRow() = runBlocking {
        repo.save(charOffsetProgress("dddddddddddddddd", offset = 1))
        repo.delete("dddddddddddddddd")
        assertNull(repo.cachedFor("dddddddddddddddd"))
    }

    @Test
    fun unknownBookHasNoCache() = runBlocking {
        assertNull(repo.cachedFor("ffffffffffffffff"))
    }
}
