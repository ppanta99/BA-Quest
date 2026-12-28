package com.example.data.remote

import android.content.Context
import android.content.Intent

/**
 * Release build implementation of [OneShotDebugGate].
 * Unconditionally disabled: release users cannot activate live one-shot generation via UI or Intent.
 */
object OneShotDebugGate {
    const val INTENT_EXTRA_ENABLE = "ENABLE_PHASE6_ONE_SHOT_TEST"

    fun isOverrideSupported(): Boolean = false

    fun isActiveForCurrentProcess(): Boolean = false

    fun isTemporarilyEnabled(context: Context): Boolean = false

    fun setTemporarilyEnabled(context: Context, enabled: Boolean) {
        // Deliberately no-op in release builds.
    }

    fun syncFromStorage(context: Context, intent: Intent?) {
        // Deliberately no-op in release builds.
    }
}
