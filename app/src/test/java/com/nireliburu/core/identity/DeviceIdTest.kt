package com.nireliburu.core.identity

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The generated id must be a canonical (dashed, lowercase) UUID string:
 * the LWW tie-break compares deviceId lexicographically, so every device
 * needs a stable, collision-free identifier (see [DeviceId] KDoc).
 */
class DeviceIdTest {

    private val UUID_REGEX =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

    @Test
    fun `generated id is a canonical lowercase UUID string`() {
        val id = DeviceId.newDeviceId()
        assertTrue(UUID_REGEX.matches(id), "id=$id")
    }

    @Test
    fun `two generated ids differ`() {
        assertNotEquals(DeviceId.newDeviceId(), DeviceId.newDeviceId())
    }

    @Test
    fun `generation is deterministic in shape across many calls`() {
        repeat(100) {
            val id = DeviceId.newDeviceId()
            assertEquals(36, id.length)
            assertTrue(UUID_REGEX.matches(id), "id=$id")
        }
    }
}
