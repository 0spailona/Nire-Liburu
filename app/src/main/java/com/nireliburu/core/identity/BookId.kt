package com.nireliburu.core.identity

import java.io.InputStream
import java.security.MessageDigest

/**
 * Book identity — content hash identity per [ADR-002]
 * (specs/decisions/002-book-identity-and-progress-model.md):
 *
 * > "content hash SHA-256 of the book file bytes, truncated to the first
 * > 16 hex chars (64 bits) as `bookId`. Identity is path- and
 * > device-independent."
 *
 * Roadmap T1.1 pins the exact spelling: `bookId = sha256(content)[0..16)`
 * as 16 lowercase hex chars. Identity is computed over the book content
 * bytes — for fb2.zip that is the unzipped fb2 stream (ADR-004
 * unzip-at-import rule; the roadmap's acceptance criterion is that fb2 and
 * fb2.zip of the same content produce the same bookId).
 *
 * Hashing streams incrementally so import can hash files of any size
 * without loading them into memory (ADR-002 consequence: "hash once at
 * import, streaming").
 */
object BookId {

    /** Length of the id in hex characters (64 bits = 8 bytes = 16 chars). */
    const val LENGTH: Int = 16

    private const val SHA_256 = "SHA-256"
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    /**
     * Derives the book id from the book content bytes.
     */
    fun of(content: ByteArray): String = of(content.inputStream())

    /**
     * Derives the book id by streaming [content]; reads the stream to the
     * end and closes it.
     */
    fun of(content: InputStream): String {
        val digest = MessageDigest.getInstance(SHA_256)
        content.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                if (read > 0) digest.update(buffer, 0, read)
            }
        }
        return truncate(digest.digest())
    }

    /**
     * Lowercase hex of the digest, truncated to the first [LENGTH] chars.
     */
    private fun truncate(digest: ByteArray): String {
        val hex = StringBuilder(digest.size * 2)
        for (byte in digest) {
            val v = byte.toInt() and 0xFF
            hex.append(HEX_CHARS[v ushr 4]).append(HEX_CHARS[v and 0x0F])
        }
        return hex.substring(0, LENGTH)
    }
}
