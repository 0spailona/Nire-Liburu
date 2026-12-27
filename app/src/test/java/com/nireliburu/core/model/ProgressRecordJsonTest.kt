package com.nireliburu.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Roadmap T1.1: "kotlinx.serialization round-trips the progress JSON
 * byte-exactly (golden-file test)."
 *
 * The golden file (`src/test/resources/progress/golden_v1.json`) pins the
 * schema v1 wire bytes exactly as shown in ADR-002 — any change to field
 * order, discriminator names, or number/text rendering breaks this test
 * and must go through the contract's breaking-change checklist.
 */
class ProgressRecordJsonTest {

    private val goldenRecord = ProgressRecord(
        bookId = "0f2a9c1d2e3b4f56",
        format = "fb2",
        position = ReadingPosition.CharOffset(charOffset = 104857),
        percent = 0.42f,
        deviceId = "a1b2c3d4-0000-0000-0000-000000000001",
        revision = 17,
        updatedAt = "2026-09-18T10:00:00Z",
    )

    private fun goldenBytes(): ByteArray =
        javaClass.getResourceAsStream("/progress/golden_v1.json")!!
            .readBytes()

    private fun encode(record: ProgressRecord): ByteArray =
        ProgressJson.encodeToString(ProgressRecord.serializer(), record)
            .encodeToByteArray()

    private fun decode(json: String): ProgressRecord =
        ProgressJson.decodeFromString(ProgressRecord.serializer(), json)

    @Test
    fun `encoding matches the golden file byte-exactly`() {
        val actual = String(encode(goldenRecord), Charsets.UTF_8).trimEnd('\n')
        val golden = String(goldenBytes(), Charsets.UTF_8).trimEnd('\n')
        assertEquals(golden, actual)
    }

    @Test
    fun `decoding the golden file gives the expected record`() {
        val decoded = decode(String(goldenBytes(), Charsets.UTF_8))
        assertEquals(goldenRecord, decoded)
    }

    @Test
    fun `round trip through bytes is stable - encode decode encode is byte-identical`() {
        val first = encode(goldenRecord)
        val second = encode(decode(String(first, Charsets.UTF_8)))
        assertTrue(first.contentEquals(second))
    }

    @Test
    fun `page position renders the pdf shape of the schema`() {
        val pdf = goldenRecord.copy(
            format = "pdf",
            position = ReadingPosition.Page(page = 12),
            percent = 0.5f,
        )
        val json = ProgressJson.encodeToString(ProgressRecord.serializer(), pdf)
        assertTrue(json.contains("\"position\":{\"kind\":\"page\",\"page\":12}"))
    }

    @Test
    fun `unknown fields are ignored - v1 readers stay tolerant`() {
        // Contract breaking-change checklist: a future schema bump keeps
        // v1 readers tolerant to unknown fields.
        val withFutureField = String(goldenBytes(), Charsets.UTF_8)
            .trimEnd('\n')
            .removeSuffix("}")
            .plus(",\"futureField\":123}")
        assertEquals(goldenRecord, decode(withFutureField))
    }

    @Test
    fun `unsupported schema version is rejected`() {
        val futureSchema = String(goldenBytes(), Charsets.UTF_8)
            .replace("\"schema\":1", "\"schema\":2")
        assertThrows(IllegalArgumentException::class.java) {
            decode(futureSchema)
        }
    }

    @Test
    fun `bookId that is not 16 lowercase hex chars is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(bookId = "NOT-A-BOOK-ID")
        }
    }

    @Test
    fun `percent outside the 0-1 range is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(percent = 1.5f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(percent = -0.01f)
        }
    }

    @Test
    fun `updatedAt that is not an RFC 3339 timestamp is rejected`() {
        // contracts/drive-storage.md: unparsable progress JSON is a
        // NoProgress fallback, not an error — which requires the broken
        // timestamp to fail at decode, not later inside the LWW merge.
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(updatedAt = "not-a-date")
        }
    }

    @Test
    fun `unknown book format is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(format = "epub")
        }
    }

    @Test
    fun `position kind that does not match the book format is rejected`() {
        // Reading-domain invariant: the position is fully determined by the
        // book format (txt/fb2 -> charOffset, pdf -> page). Broken records
        // must fail at decode, not later inside the reader.
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(format = "fb2", position = ReadingPosition.Page(page = 12))
        }
        assertThrows(IllegalArgumentException::class.java) {
            goldenRecord.copy(
                format = "pdf",
                position = ReadingPosition.CharOffset(charOffset = 5),
            )
        }
    }

    @Test
    fun `negative charOffset fails at decode - unparsable progress is NoProgress`() {
        // The value guard lives in CharOffset's constructor, so a broken
        // document fails at decode (contracts/drive-storage.md: unparsable
        // progress JSON is a NoProgress fallback), never inside the reader.
        val broken = String(goldenBytes(), Charsets.UTF_8)
            .replace("\"charOffset\":104857", "\"charOffset\":-5")
        assertThrows(IllegalArgumentException::class.java) { decode(broken) }
    }

    @Test
    fun `page zero fails at decode - unparsable progress is NoProgress`() {
        // Page is 1-based (ADR-002, `page: 12`); a wire value of 0 must not
        // survive decode into the reader.
        val pdf = goldenRecord.copy(
            format = "pdf",
            position = ReadingPosition.Page(page = 12),
            percent = 0.5f,
        )
        val broken = ProgressJson.encodeToString(ProgressRecord.serializer(), pdf)
            .replace("\"page\":12", "\"page\":0")
        assertThrows(IllegalArgumentException::class.java) { decode(broken) }
    }
}
