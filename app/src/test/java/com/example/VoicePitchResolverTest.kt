package com.example

import com.example.data.model.StakeholderPersona
import com.example.ui.voice.MAX_CONTRAST_VOICE_PITCHES
import com.example.ui.voice.MAX_VOICE_PITCH
import com.example.ui.voice.MIN_VOICE_PITCH
import com.example.ui.voice.clampVoicePitch
import com.example.ui.voice.formatPitchMultiplier
import com.example.ui.voice.pitchToneLabel
import com.example.ui.voice.resolveEffectivePitch
import com.example.ui.voice.voiceProfileFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePitchResolverTest {

    @Test
    fun resolveEffectivePitch_prefersCustomOverrideAndClampsBounds() {
        val overrides = mapOf(
            StakeholderPersona.BUSINESS_STAKEHOLDER.name to 1.32f,
            StakeholderPersona.PRODUCT_OWNER.name to 0.25f, // below min
            StakeholderPersona.SOFTWARE_DEVELOPER.name to 2.50f // above max
        )

        assertEquals(
            1.32f,
            resolveEffectivePitch(StakeholderPersona.BUSINESS_STAKEHOLDER, overrides, hasDistinctDeviceVoices = true),
            0.001f
        )
        assertEquals(
            MIN_VOICE_PITCH,
            resolveEffectivePitch(StakeholderPersona.PRODUCT_OWNER, overrides, hasDistinctDeviceVoices = true),
            0.001f
        )
        assertEquals(
            MAX_VOICE_PITCH,
            resolveEffectivePitch(StakeholderPersona.SOFTWARE_DEVELOPER, overrides, hasDistinctDeviceVoices = false),
            0.001f
        )
        // Uncustomized persona falls back cleanly to distinct vs fallback profile pitch
        assertEquals(
            voiceProfileFor(StakeholderPersona.QA_TESTER).distinctPitch,
            resolveEffectivePitch(StakeholderPersona.QA_TESTER, overrides, hasDistinctDeviceVoices = true),
            0.001f
        )
        assertEquals(
            voiceProfileFor(StakeholderPersona.QA_TESTER).fallbackPitch,
            resolveEffectivePitch(StakeholderPersona.QA_TESTER, overrides, hasDistinctDeviceVoices = false),
            0.001f
        )
    }

    @Test
    fun maxContrastPreset_assignsDistinctBoundedPitchToEveryStakeholder() {
        val pitches = StakeholderPersona.entries.map { persona ->
            resolveEffectivePitch(persona, MAX_CONTRAST_VOICE_PITCHES, hasDistinctDeviceVoices = false)
        }
        assertEquals("All 4 stakeholders should have unique pitches", 4, pitches.toSet().size)
        assertTrue(pitches.all { it in MIN_VOICE_PITCH..MAX_VOICE_PITCH })

        assertEquals("Deep", pitchToneLabel(0.70f))
        assertEquals("Warm", pitchToneLabel(0.84f))
        assertEquals("Natural", pitchToneLabel(1.00f))
        assertEquals("Bright", pitchToneLabel(1.18f))
        assertEquals("High", pitchToneLabel(1.42f))
        assertEquals("1.18x", formatPitchMultiplier(clampVoicePitch(1.184f)))
    }
}
