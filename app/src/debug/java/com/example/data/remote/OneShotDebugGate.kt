package com.example.data.remote

import android.content.Context
import android.content.Intent
import com.example.BuildConfig

/**
 * Debug-only temporary override gate for ONE supervised Phase 6 device test.
 * Completely excluded from release builds via source-set isolation (`src/release/` always returns false).
 *
 * Defaults to FALSE even on debug builds. Never logs tokens, prompts, responses, or personal data.
 */
object OneShotDebugGate {
    private const val PREF_NAME = "ba_quest_phase6_debug_gate"
    private const val KEY_TEMP_ENABLED = "temp_live_one_shot_enabled"
    const val INTENT_EXTRA_ENABLE = "ENABLE_PHASE6_ONE_SHOT_TEST"

    @Volatile
    private var activeForProcess: Boolean = false

    fun isOverrideSupported(): Boolean = BuildConfig.DEBUG

    /** Used by `FirebaseAiOneShotScenarioProvider` at call time without needing a Context reference. */
    fun isActiveForCurrentProcess(): Boolean = BuildConfig.DEBUG && activeForProcess

    fun isTemporarilyEnabled(context: Context): Boolean {
        if (!BuildConfig.DEBUG) return false
        val enabled = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TEMP_ENABLED, false)
        activeForProcess = enabled
        return enabled
    }

    fun setTemporarilyEnabled(context: Context, enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TEMP_ENABLED, enabled)
            .commit()
        activeForProcess = enabled
    }

    /**
     * Applies an optional launch intent extra (`--ez ENABLE_PHASE6_ONE_SHOT_TEST true|false`)
     * and synchronizes the in-memory flag from local debug preferences.
     */
    fun syncFromStorage(context: Context, intent: Intent?) {
        if (!BuildConfig.DEBUG) {
            activeForProcess = false
            return
        }
        if (intent != null && intent.hasExtra(INTENT_EXTRA_ENABLE)) {
            val requested = intent.getBooleanExtra(INTENT_EXTRA_ENABLE, false)
            setTemporarilyEnabled(context, requested)
        } else {
            activeForProcess = isTemporarilyEnabled(context)
        }
    }
}
