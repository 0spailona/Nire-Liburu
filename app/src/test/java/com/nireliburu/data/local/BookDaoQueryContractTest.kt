package com.nireliburu.data.local

import com.nireliburu.core.NeverReadOrderingRule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * The grid query must stay byte-identical to the T0.2 decision constant.
 *
 * Why this test exists: the ADR-011 ORDER BY fragment is spelled out
 * literally in [BookDao.observeLibrary] (KSP does not evaluate constant
 * concatenation inside annotation arguments), so drift is possible. This
 * contract test reads the DAO source and asserts the @Query literal equals
 * `"SELECT * FROM books ORDER BY " + NeverReadOrderingRule.ORDER_BY_SQL`
 * — the single source of truth (AppConfig.kt).
 *
 * Source-level (not reflection) because Room's annotations have CLASS
 * retention: `getAnnotation` returns null at runtime.
 */
class BookDaoQueryContractTest {

    private fun daoSource(): String {
        val candidates = listOf(
            File("app/src/main/java/com/nireliburu/data/local/BookDao.kt"),
            File("src/main/java/com/nireliburu/data/local/BookDao.kt"),
        )
        val file = candidates.firstOrNull { it.isFile }
        assertTrue(file != null, "BookDao.kt not found relative to ${File(".").absolutePath}")
        return file!!.readText()
    }

    @Test
    fun `grid query ORDER BY matches the T0-dot-2 rule constant`() {
        val source = daoSource()
        val start = source.indexOf("@Query(")
        val end = source.indexOf("fun observeLibrary")
        assertTrue(start >= 0 && end > start, "observeLibrary @Query not found in source")

        // Guard against a silent parse shift: the slice below ends right
        // before "fun observeLibrary", so any "fun " inside it means another
        // method slipped in between the annotation and the target — the
        // literal concatenation would then read the wrong source region.
        assertTrue(
            !source.substring(start, end).contains("fun "),
            "a method slipped in between @Query( and observeLibrary",
        )

        // Concatenate every string literal between @Query( and the method —
        // the annotation argument is written as a two-part constant concat.
        val literal = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")
            .findAll(source.substring(start, end))
            .joinToString("") { it.groupValues[1] }

        assertEquals(
            "SELECT * FROM books ORDER BY " + NeverReadOrderingRule.ORDER_BY_SQL,
            literal,
        )
    }

    @Test
    fun `annotation target is the observeLibrary method`() {
        val source = daoSource()
        val start = source.indexOf("@Query(")
        val end = source.indexOf("fun observeLibrary")
        assertTrue(start in 0 until end)
        // The @Query block sits directly on observeLibrary (no other method
        // between them), and Query is the Room annotation in use.
        assertTrue(source.contains("import androidx.room.Query"))
    }
}
