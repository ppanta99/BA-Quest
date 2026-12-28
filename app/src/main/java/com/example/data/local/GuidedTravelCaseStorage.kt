package com.example.data.local

import android.content.Context
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelCaseValidator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

/**
 * Loads and validates the standalone versioned Travel Booking JSON asset offline.
 */
object TravelCaseAssetLoader {
    const val ASSET_PATH = "cases/travel_booking_v1.json"

    fun loadFromContext(context: Context, assetPath: String = ASSET_PATH): TravelCaseLoadResult =
        try {
            val raw = context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            TravelCaseValidator.parseAndValidate(raw)
        } catch (e: Exception) {
            TravelCaseLoadResult.Invalid(
                listOf("Required travel case asset '$assetPath' is missing or unreadable: ${e.message ?: "I/O error"}")
            )
        }
}

/**
 * Per-user, offline-only local file persistence for the Guided Travel Case.
 * Strictly isolated by `userKey` ("guest" vs signed-in Google UID) and completely
 * separate from Firestore and the 12-field `analysisWorkspace`.
 */
class GuidedTravelCaseStorage(
    private val baseDir: File,
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
) {
    private val adapter = moshi.adapter(TravelCaseUserProgress::class.java)

    private fun safeUserKey(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return if (cleaned.isBlank()) "guest" else cleaned.take(64)
    }

    private fun fileFor(userKey: String, caseId: String = TravelCaseValidator.EXPECTED_CASE_ID): File {
        val safeUser = safeUserKey(userKey)
        val safeCase = caseId.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return File(baseDir, "${safeUser}_${safeCase}.json")
    }

    @Synchronized
    fun load(userKey: String, caseId: String = TravelCaseValidator.EXPECTED_CASE_ID): TravelCaseUserProgress {
        val target = fileFor(userKey, caseId)
        val normalizedKey = safeUserKey(userKey)
        if (!target.exists()) {
            return TravelCaseUserProgress(userKey = normalizedKey, caseId = caseId)
        }
        return try {
            val raw = target.readText(Charsets.UTF_8)
            adapter.fromJson(raw) ?: TravelCaseUserProgress(userKey = normalizedKey, caseId = caseId)
        } catch (_: Exception) {
            TravelCaseUserProgress(userKey = normalizedKey, caseId = caseId)
        }
    }

    @Synchronized
    fun save(progress: TravelCaseUserProgress) {
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        val target = fileFor(progress.userKey, progress.caseId)
        val temp = File(baseDir, "${target.name}.tmp")
        val json = adapter.toJson(progress.copy(lastUpdatedMillis = System.currentTimeMillis()))
        temp.writeText(json, Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            target.writeText(json, Charsets.UTF_8)
            temp.delete()
        }
    }

    @Synchronized
    fun clearUserCase(userKey: String, caseId: String = TravelCaseValidator.EXPECTED_CASE_ID) {
        val target = fileFor(userKey, caseId)
        if (target.exists()) target.delete()
    }
}
