package com.nireliburu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Skeleton entry point. The real library UI lands with Phase 3; this only
 * proves the toolchain end to end (./gradlew assembleDebug).
 *
 * [AndroidEntryPoint] makes the activity a Hilt injection boundary; the
 * @HiltAndroidApp Application must exist for the generated base class
 * (Hilt_MainActivity) to compile.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Empty Compose content for Phase 0; the real UI lands in Phase 3.
        setContent {
            MaterialTheme {
                // Intentionally empty — T0.1 skeleton (portrait-locked Activity).
            }
        }
    }
}
