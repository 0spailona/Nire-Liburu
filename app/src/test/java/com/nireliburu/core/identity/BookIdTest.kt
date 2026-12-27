package com.nireliburu.core.identity

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Roadmap T1.1 acceptance criteria:
 * - identical bytes → identical bookId across runs and devices;
 * - fb2 and fb2.zip of the same content produce the same bookId after
 *   unzip (ADR-004 unzip-at-import rule).
 *
 * The expected values for the first two cases are the standard SHA-256
 * test vectors (NIST): sha256("abc") and sha256("") truncated to the first
 * 16 lowercase hex chars — they pin the hash algorithm and the truncation
 * independently of the implementation.
 */
class BookIdTest {

    private fun zipOf(entryName: String, content: ByteArray): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry(entryName))
            zip.write(content)
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }

    private fun unzipSingle(zipBytes: ByteArray): ByteArray {
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            val entry = zip.nextEntry ?: error("empty zip")
            val content = zip.readBytes()
            zip.closeEntry()
            val extra = zip.nextEntry
            if (extra != null) error("unexpected second entry: ${extra.name}")
            return content
        }
    }

    @Test
    fun `known vector - abc`() {
        val id = BookId.of("abc".encodeToByteArray())
        assertEquals("ba7816bf8f01cfea", id)
    }

    @Test
    fun `known vector - empty content`() {
        val id = BookId.of(ByteArray(0))
        assertEquals("e3b0c44298fc1c14", id)
    }

    @Test
    fun `id is 16 lowercase hex chars`() {
        val id = BookId.of("any content".encodeToByteArray())
        assertEquals(16, id.length)
        assertTrue(id.all { it in "0123456789abcdef" }, "id=$id")
    }

    @Test
    fun `identical bytes give identical id across invocations`() {
        val content = "the same book bytes".encodeToByteArray()
        assertEquals(BookId.of(content), BookId.of(content))
        assertEquals(BookId.of(ByteArrayInputStream(content)), BookId.of(content))
    }

    @Test
    fun `different bytes give different ids`() {
        val a = BookId.of("book v1".encodeToByteArray())
        val b = BookId.of("book v2".encodeToByteArray())
        assertTrue(a != b)
    }

    @Test
    fun `streaming and one-shot hashing agree on a large content`() {
        // ~5 MB of deterministic pseudo-random bytes, hashed via stream.
        val content = ByteArray(5_000_000) { i -> (i * 31 and 0xFF).toByte() }
        assertEquals(
            BookId.of(content),
            BookId.of(ByteArrayInputStream(content)),
        )
    }

    @Test
    fun `fb2 and fb2-dot-zip of the same content give the same bookId after unzip`() {
        val fb2Bytes = "<FictionBook></FictionBook>".encodeToByteArray()
        val direct = BookId.of(fb2Bytes)
        val fromZip = BookId.of(unzipSingle(zipOf("book.fb2", fb2Bytes)))
        assertEquals(direct, fromZip)
    }

    @Test
    fun `zip with a different entry name still gives the same bookId`() {
        // Identity follows content, not the archive container or entry name.
        val fb2Bytes = "<FictionBook></FictionBook>".encodeToByteArray()
        assertEquals(
            BookId.of(fb2Bytes),
            BookId.of(unzipSingle(zipOf("совсем-другое-имя.fb2", fb2Bytes))),
        )
    }
}
