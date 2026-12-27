package com.nireliburu.data.local

import com.nireliburu.core.model.BookFormat
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * [requireValidKindColumns] pins the flat progress row's kind⇔columns
 * invariant (sync-domain Core Types: `charOffset` set ⇔ kind ==
 * "charOffset", `page` set ⇔ kind == "page", exactly one set) — the schema
 * itself cannot express it (Room has no declarative CHECK), so the write
 * path is the guard. The guard is the unit under test, not the DAO.
 */
class RoomProgressRepositoryGuardTest {

    private fun entity(
        positionKind: String,
        charOffset: Int?,
        page: Int?,
    ) = ProgressEntity(
        bookId = "0f2a9c1d2e3b4f56",
        format = if (positionKind == "page") BookFormat.PDF else BookFormat.FB2,
        positionKind = positionKind,
        charOffset = charOffset,
        page = page,
        percent = 0.42f,
        revision = 17,
        updatedAt = 1_790_000_000_000L,
    )

    @Test
    fun `charOffset row with only charOffset set passes`() {
        assertDoesNotThrow {
            requireValidKindColumns(entity("charOffset", charOffset = 104857, page = null))
        }
    }

    @Test
    fun `page row with only page set passes`() {
        assertDoesNotThrow {
            requireValidKindColumns(entity("page", charOffset = null, page = 12))
        }
    }

    @Test
    fun `unknown kind is rejected even with well-formed columns`() {
        assertThrows(IllegalArgumentException::class.java) {
            requireValidKindColumns(entity("percent", charOffset = null, page = null))
        }
    }

    @Test
    fun `page kind with a charOffset value is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            requireValidKindColumns(entity("page", charOffset = 5, page = 12))
        }
    }

    @Test
    fun `page kind with a null page is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            requireValidKindColumns(entity("page", charOffset = null, page = null))
        }
    }

    @Test
    fun `charOffset kind with a page value is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            requireValidKindColumns(entity("charOffset", charOffset = 104857, page = 12))
        }
    }

    @Test
    fun `charOffset kind with a null charOffset is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            requireValidKindColumns(entity("charOffset", charOffset = null, page = null))
        }
    }
}
