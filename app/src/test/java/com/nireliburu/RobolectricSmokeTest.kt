package com.nireliburu

import org.junit.Test as Junit4Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Toolchain smoke test (not a feature test): proves the Robolectric half of
 * the ADR-005 test stack (Robolectric-on-JUnit4-vintage under the same
 * JUnit Platform) boots Android types. Safe to delete once real Phase 2+
 * tests land.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricSmokeTest {

    @Junit4Test
    fun `application is the Hilt one`() {
        val app = RuntimeEnvironment.getApplication()
        checkNotNull(app) { "Robolectric did not bootstrap the application" }
        assertEquals("com.nireliburu", app.packageName)
        assertEquals(NireLiburuApplication::class.java, app.javaClass)
    }
}
