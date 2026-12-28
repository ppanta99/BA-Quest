package com.example

import com.example.data.model.AssistantMode
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.example.data.remote.AiMentorModelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AiMentorSecurityTest {

    @Test
    fun assistantModes_useOnlySupportedFirebaseAiLogicModels() {
        assertEquals("gemini-4-hydrogen", AiMentorModelConfig.PRIMARY_MODEL)
        assertEquals("gemini-3.5-flash-lite", AiMentorModelConfig.FALLBACK_MODEL)

        AssistantMode.entries.forEach { mode ->
            assertTrue(
                "Mode ${mode.name} uses unsupported model ${mode.modelId}",
                mode.modelId in AiMentorModelConfig.supportedModels
            )
            assertFalse(mode.modelId.startsWith("gemini-2.0"))
            assertFalse(mode.modelId.startsWith("gemini-2.5"))
            assertFalse(mode.modelId.startsWith("gemini-1.5"))
        }
    }

    @Test
    fun errorClassification_failsOverOnlyOnTransientErrors_andMarksSetupErrorsUnavailable() {
        // Transient availability errors -> allow failover
        assertTrue(AiMentorModelConfig.isTransientErrorMessage("HTTP 429 Too Many Requests"))
        assertTrue(AiMentorModelConfig.isTransientErrorMessage("503 Service Unavailable"))
        assertTrue(AiMentorModelConfig.isTransientErrorMessage("Resource exhausted / quota exceeded"))
        assertTrue(AiMentorModelConfig.isTransientErrorMessage("504 Deadline exceeded"))

        // Non-transient / auth / App Check errors -> never fail over
        assertFalse(AiMentorModelConfig.isTransientErrorMessage("400 Invalid argument"))
        assertFalse(AiMentorModelConfig.isTransientErrorMessage("401 Unauthenticated"))
        assertFalse(AiMentorModelConfig.isTransientErrorMessage("403 App Check token rejected"))
        assertFalse(AiMentorModelConfig.isTransientErrorMessage("App Check attestation failed"))

        // Setup-incomplete / attestation errors -> route to safe Unavailable state
        assertTrue(AiMentorModelConfig.isSetupUnavailableMessage("HTTP 403 Forbidden"))
        assertTrue(AiMentorModelConfig.isSetupUnavailableMessage("App Check token invalid"))
        assertTrue(AiMentorModelConfig.isSetupUnavailableMessage("Firebase AI API has not been used in project"))
        assertTrue(AiMentorModelConfig.isSetupUnavailableMessage("reCAPTCHA site key missing"))
        assertFalse(AiMentorModelConfig.isSetupUnavailableMessage("503 Service overloaded"))
    }

    @Test
    fun discoveryRubric_remainsFourCriteriaWhenMentorIsUnavailable() {
        assertEquals(4, FirstTimeDiscoveryPolicy.defaultRubric.size)
        val parsed = FirstTimeDiscoveryPolicy.parseMentorFeedback(
            rawReply = """
                Strength: Identifies the affected billing team.
                Missing point: No baseline KPI included yet.
                Follow-up question: How many invoices fail each week?
            """.trimIndent(),
            modelUsed = AiMentorModelConfig.PRIMARY_MODEL
        )
        assertEquals(AiMentorModelConfig.PRIMARY_MODEL, parsed.modelUsed)
        assertTrue(parsed.rawFallback == null)
    }

    @Test
    fun sourceGuards_haveNoRawKey_noDirectRetrofitGemini_andNoDebugProviderInRelease() {
        val repoRoot = File(System.getProperty("user.dir") ?: ".")
        val candidateRoot = if (File(repoRoot, "src/main").exists()) repoRoot else File(repoRoot, "app")

        val geminiRepo = File(candidateRoot, "src/main/java/com/example/data/remote/GeminiRepository.kt").readText()
        assertFalse(geminiRepo.contains("BuildConfig.GEMINI_API_KEY"))
        assertFalse(geminiRepo.contains("generativelanguage.googleapis.com"))
        assertFalse(geminiRepo.contains("x-goog-api-key"))
        assertFalse(geminiRepo.contains("retrofit2"))
        assertFalse(geminiRepo.contains("okhttp3"))
        assertFalse(geminiRepo.contains("gemini-2.5"))
        assertFalse(geminiRepo.contains("gemini-2.0"))

        assertFalse(File(candidateRoot, "src/main/java/com/example/data/remote/GeminiApiService.kt").exists())
        assertFalse(File(candidateRoot, "src/main/java/com/example/data/remote/GeminiApiModels.kt").exists())

        val releaseAppCheck = File(candidateRoot, "src/release/java/com/example/ui/util/AppCheckConfigurator.kt").readText()
        assertFalse(releaseAppCheck.contains("DebugAppCheckProviderFactory"))
        assertFalse(releaseAppCheck.contains("DEBUG_SECRET"))
        assertFalse(releaseAppCheck.contains("FIREBASE_APPCHECK_DEBUG_TOKEN"))
        assertTrue(releaseAppCheck.contains("RecaptchaAppCheckProviderFactory"))

        val gradleScript = File(candidateRoot, "build.gradle.kts").readText()
        assertFalse(gradleScript.contains("alias(libs.plugins.secrets)"))
        assertTrue(gradleScript.contains("debugImplementation(libs.firebase.appcheck.debug)"))
        assertTrue(gradleScript.contains("releaseImplementation(libs.firebase.appcheck.recaptcha)"))
    }
}
