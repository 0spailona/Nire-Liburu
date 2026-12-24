package com.nireliburu

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Toolchain smoke test (not a feature test): proves the JVM half of the
 * ADR-005 test stack (JUnit Jupiter 6.x — ADR-005's "JUnit 5" row — +
 * MockK + Turbine) resolves and runs under the configured JUnit Platform.
 * Safe to delete once real Phase 2+ tests land.
 */
class JUnit5MockKTurbineSmokeTest {

    @Test
    fun `junit5 + mockk + turbine`() = runTest {
        val repo = mockk<SmokeRepository>()
        coEvery { repo.observe() } returns flow {
            emit(1)
            delay(10)
            emit(2)
        }

        repo.observe().test {
            assertEquals(1, awaitItem())
            assertEquals(2, awaitItem())
            awaitComplete()
        }
    }

    private interface SmokeRepository {
        fun observe(): kotlinx.coroutines.flow.Flow<Int>
    }
}
