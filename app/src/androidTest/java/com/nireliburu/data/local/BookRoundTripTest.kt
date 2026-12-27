package com.nireliburu.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nireliburu.core.model.BookFormat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * Roadmap T1.2 AC (instrumented Room): "Metadata-only card
 * (`needsDownload=true`, `localUri=null`) round-trips."
 *
 * Also covers the full-card round trip (enum converter, nullable columns)
 * and the basic row updates the later phases rely on.
 */
@RunWith(AndroidJUnit4::class)
class BookRoundTripTest {

    private lateinit var db: NireLiburuDatabase
    private lateinit var repo: RoomBookRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, NireLiburuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db = database
        repo = RoomBookRepository(database.bookDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun metadataOnly(bookId: String) = BookEntity(
        bookId = bookId,
        displayName = "Cloud-restore book",
        author = "Author",
        format = BookFormat.PDF,
        addedAt = 1_000L,
        lastReadAt = null,
        needsDownload = true,
        driveFileId = "drive-file-1",
        localUri = null,
        coverPath = null,
        fileSizeBytes = null,
    )

    @Test
    fun metadataOnlyCardRoundTrips() = runBlocking {
        val card = metadataOnly("0f2a9c1d2e3b4f56")
        repo.upsert(card)

        assertEquals(card, repo.byId("0f2a9c1d2e3b4f56"))
        assertEquals(listOf(card), repo.needingDownload())
    }

    @Test
    fun fullCardRoundTripsIncludingFormatEnum() = runBlocking {
        val full = BookEntity(
            bookId = "aaaaaaaaaaaaaaaa",
            displayName = "Полное имя книги",
            author = "Автор",
            format = BookFormat.TXT,
            addedAt = 500L,
            lastReadAt = 900L,
            needsDownload = false,
            driveFileId = null,
            localUri = "content://x/full",
            coverPath = "/data/covers/a.png",
            fileSizeBytes = 4096L,
        )
        repo.upsert(full)
        assertEquals(full, repo.byId("aaaaaaaaaaaaaaaa"))
    }

    @Test
    fun driveLinkCanBeSetAndCleared() = runBlocking {
        val card = metadataOnly("bbbbbbbbbbbbbbbb")
        repo.upsert(card)

        repo.setDriveFileId("bbbbbbbbbbbbbbbb", "drive-file-2")
        assertEquals("drive-file-2", repo.byId("bbbbbbbbbbbbbbbb")!!.driveFileId)

        // Local-only after account switch (ADR-003): driveFileId cleared.
        repo.setDriveFileId("bbbbbbbbbbbbbbbb", null)
        assertNull(repo.byId("bbbbbbbbbbbbbbbb")!!.driveFileId)
    }

    @Test
    fun lastReadAtUpdateFeedsTheGridQuery() = runBlocking {
        val card = metadataOnly("cccccccccccccccc")
        repo.upsert(card)
        assertNull(repo.byId("cccccccccccccccc")!!.lastReadAt)

        repo.setLastReadAt("cccccccccccccccc", 1_234L)
        assertEquals(1_234L, repo.byId("cccccccccccccccc")!!.lastReadAt)
        assertTrue(repo.needingDownload().isEmpty().not())
    }

    @Test
    fun deleteRemovesExactlyOneRow() = runBlocking {
        repo.upsert(metadataOnly("dddddddddddddddd"))
        repo.upsert(metadataOnly("eeeeeeeeeeeeeeee"))
        repo.delete("dddddddddddddddd")
        assertNull(repo.byId("dddddddddddddddd"))
        assertEquals("eeeeeeeeeeeeeeee", repo.byId("eeeeeeeeeeeeeeee")!!.bookId)
    }
}
