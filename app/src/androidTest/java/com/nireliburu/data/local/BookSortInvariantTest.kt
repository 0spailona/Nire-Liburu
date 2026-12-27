package com.nireliburu.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * Roadmap T1.2 AC (instrumented Room): "sort order invariant holds
 * (null-last always after read ones, stable within groups per T0.2
 * decision)" — ADR-011 + the T0.2 `NeverReadOrderingRule`.
 *
 * The DAO's grid query must produce the total order:
 *   read books by lastReadAt DESC,
 *   then never-read (null lastReadAt) by addedAt DESC,
 *   ties broken by bookId ASC.
 */
@RunWith(AndroidJUnit4::class)
class BookSortInvariantTest {

    private lateinit var db: NireLiburuDatabase
    private lateinit var dao: BookDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NireLiburuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.bookDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun book(
        bookId: String,
        addedAt: Long,
        lastReadAt: Long?,
    ): BookEntity = BookEntity(
        bookId = bookId,
        displayName = "Book $bookId",
        author = null,
        format = com.nireliburu.core.model.BookFormat.FB2,
        addedAt = addedAt,
        lastReadAt = lastReadAt,
        needsDownload = false,
        driveFileId = null,
        localUri = "content://x/$bookId",
        coverPath = null,
        fileSizeBytes = 1024L,
    )

    @Test
    fun gridOrderMatchesTheT0Dot2Rule() = runBlocking {
        // Insert deliberately shuffled.
        dao.upsert(book("cccccccccccccccc", addedAt = 200, lastReadAt = null))
        dao.upsert(book("bbbbbbbbbbbbbbbb", addedAt = 100, lastReadAt = 500))
        dao.upsert(book("eeeeeeeeeeeeeeee", addedAt = 100, lastReadAt = null))
        dao.upsert(book("aaaaaaaaaaaaaaaa", addedAt = 100, lastReadAt = 300))
        dao.upsert(book("dddddddddddddddd", addedAt = 200, lastReadAt = null))

        val order = dao.observeLibrary().first().map { it.bookId }

        assertEquals(
            listOf(
                "bbbbbbbbbbbbbbbb", // read, lastReadAt 500 (DESC first)
                "aaaaaaaaaaaaaaaa", // read, lastReadAt 300
                "cccccccccccccccc", // never-read, addedAt 200, id asc
                "dddddddddddddddd", // never-read, addedAt 200, id asc
                "eeeeeeeeeeeeeeee", // never-read, addedAt 100
            ),
            order,
        )
    }

    @Test
    fun neverReadBooksAlwaysComeAfterReadOnes() = runBlocking {
        // A very old read book still beats a very fresh import (ADR-011).
        dao.upsert(book("ffffffffffffffff", addedAt = 9_999, lastReadAt = 1))
        dao.upsert(book("0000000000000000", addedAt = 10_000, lastReadAt = null))

        val order = dao.observeLibrary().first().map { it.bookId }

        assertEquals(
            listOf("ffffffffffffffff", "0000000000000000"),
            order,
        )
    }
}
