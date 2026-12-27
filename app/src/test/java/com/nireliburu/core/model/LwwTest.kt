package com.nireliburu.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Roadmap T1.1: "LWW tests cover all tie-break branches and
 * timezone/clock-skew inputs."
 *
 * Branches (ADR-002 Decision p.4, sync-domain invariant):
 * 1. `updatedAt` desc (compared as instants — RFC 3339 offsets normalize);
 * 2. `revision` desc on equal instants;
 * 3. `deviceId` desc (lexicographic) on equal revision;
 * 4. full tie → first argument (documented totality fix, see [Lww]).
 */
class LwwTest {

    private fun record(
        updatedAt: String = "2026-09-18T10:00:00Z",
        revision: Long = 17,
        deviceId: String = "device-a",
        charOffset: Int = 1000,
    ): ProgressRecord = ProgressRecord(
        bookId = "0f2a9c1d2e3b4f56",
        format = "fb2",
        position = ReadingPosition.CharOffset(charOffset),
        percent = 0.42f,
        deviceId = deviceId,
        revision = revision,
        updatedAt = updatedAt,
    )

    @Test
    fun `newer local timestamp wins`() {
        val local = record(updatedAt = "2026-09-18T11:00:00Z")
        val remote = record(updatedAt = "2026-09-18T10:00:00Z")
        assertEquals(local, Lww.winner(local, remote))
    }

    @Test
    fun `newer remote timestamp wins`() {
        val local = record(updatedAt = "2026-09-18T09:00:00Z")
        val remote = record(updatedAt = "2026-09-18T10:00:00Z")
        assertEquals(remote, Lww.winner(local, remote))
    }

    @Test
    fun `equal instants in different timezone renderings tie into revision branch`() {
        // 13:00+03:00 is the same instant as 10:00Z: inputs that render in
        // different timezones but denote the same moment must compare equal.
        val zulu = record(updatedAt = "2026-09-18T10:00:00Z", revision = 17)
        val moscow = record(updatedAt = "2026-09-18T13:00:00+03:00", revision = 18)
        assertEquals(moscow, Lww.winner(zulu, moscow))
    }

    @Test
    fun `equal instants - higher revision wins regardless of side`() {
        val local = record(revision = 17)
        val remote = record(revision = 18)
        assertEquals(remote, Lww.winner(local, remote))
    }

    @Test
    fun `equal instants and revisions - lexicographically greater deviceId wins`() {
        val deviceB = record(deviceId = "device-b", revision = 17)
        val deviceA = record(deviceId = "device-a", revision = 17)
        // "device-b" > "device-a": deviceB wins on either argument side.
        assertEquals(deviceB, Lww.winner(deviceB, deviceA))
        assertEquals(deviceB, Lww.winner(deviceA, deviceB))
    }

    @Test
    fun `one-second clock difference decides over equal revisions`() {
        val local = record(updatedAt = "2026-09-18T10:00:01Z", revision = 17)
        val remote = record(updatedAt = "2026-09-18T10:00:00Z", revision = 17)
        assertEquals(local, Lww.winner(local, remote))
    }

    @Test
    fun `full tie returns the first argument (totality fix)`() {
        val local = record()
        val remote = record()
        assertEquals(local, Lww.winner(local, remote))
    }

    @Test
    fun `resolution is pure - same inputs give same winner`() {
        val local = record(revision = 5)
        val remote = record(revision = 9)
        assertEquals(Lww.winner(local, remote), Lww.winner(local, remote))
    }
}
