package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BAQuestStorageState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val TAG = "BAQuestDataStore"
private const val DATASTORE_NAME = "ba_quest_storage"

private val Context.baQuestDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATASTORE_NAME
)

class BAQuestDataStore(
    private val context: Context,
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
) {
    private val stateKey = stringPreferencesKey("ba_quest_state_json")
    private val guestModeKey = booleanPreferencesKey("guest_mode_enabled")
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
    private val firstMissionChoiceSeenKey = booleanPreferencesKey("first_mission_choice_seen")
    private val adapter = moshi.adapter(BAQuestStorageState::class.java)

    val guestModeFlow: Flow<Boolean> = context.baQuestDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading DataStore guest mode preference", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs[guestModeKey] == true }

    val onboardingCompletedFlow: Flow<Boolean> = context.baQuestDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading DataStore onboarding preference", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs[onboardingCompletedKey] == true }

    val firstMissionChoiceSeenFlow: Flow<Boolean> = context.baQuestDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading DataStore first mission choice preference", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs[firstMissionChoiceSeenKey] == true }

    val stateFlow: Flow<BAQuestStorageState> = context.baQuestDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading DataStore preferences", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val rawJson = prefs[stateKey]
            if (rawJson.isNullOrBlank()) {
                BAQuestStorageState()
            } else {
                try {
                    adapter.fromJson(rawJson) ?: BAQuestStorageState()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to deserialize BAQuestStorageState JSON", e)
                    BAQuestStorageState()
                }
            }
        }

    suspend fun setGuestMode(enabled: Boolean) {
        context.baQuestDataStore.edit { prefs ->
            prefs[guestModeKey] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.baQuestDataStore.edit { prefs ->
            prefs[onboardingCompletedKey] = completed
        }
    }

    suspend fun setFirstMissionChoiceSeen(seen: Boolean) {
        context.baQuestDataStore.edit { prefs ->
            prefs[firstMissionChoiceSeenKey] = seen
        }
    }

    suspend fun saveState(state: BAQuestStorageState) {
        val json = adapter.toJson(state)
        context.baQuestDataStore.edit { prefs ->
            prefs[stateKey] = json
        }
    }

    suspend fun updateState(transform: (BAQuestStorageState) -> BAQuestStorageState) {
        context.baQuestDataStore.edit { prefs ->
            val current = prefs[stateKey]?.let { raw ->
                try {
                    adapter.fromJson(raw)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to deserialize current state during update", e)
                    null
                }
            } ?: BAQuestStorageState()
            val updated = transform(current)
            prefs[stateKey] = adapter.toJson(updated)
        }
    }

    val guidedCasesDir: java.io.File
        get() = java.io.File(context.filesDir, "guided_cases")

    val generatedScenariosDir: java.io.File
        get() = java.io.File(context.filesDir, "generated_scenarios")

    fun loadTravelCaseAsset(): com.example.data.model.TravelCaseLoadResult =
        TravelCaseAssetLoader.loadFromContext(context)
}
