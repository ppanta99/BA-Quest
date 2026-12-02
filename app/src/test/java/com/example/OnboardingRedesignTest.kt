package com.example

import com.example.ui.screens.OnboardingSlideCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingRedesignTest {

    @Test
    fun onboardingCatalog_hasFiveSlides_andAuthOnlyOnFinalSlide() {
        assertEquals(5, OnboardingSlideCatalog.TOTAL_PAGES)
        assertEquals(4, OnboardingSlideCatalog.FINAL_PAGE_INDEX)
        assertEquals(5, OnboardingSlideCatalog.slides.size)

        OnboardingSlideCatalog.slides.forEachIndexed { index, slide ->
            assertEquals(index, slide.pageIndex)
            if (index < OnboardingSlideCatalog.FINAL_PAGE_INDEX) {
                assertTrue("Slide ${index + 1} should expose Skip", slide.showSkip)
                assertFalse("Slide ${index + 1} must not show auth controls", slide.showAuthControls)
                assertNotNull("Slide ${index + 1} must have a primary CTA", slide.primaryButtonRes)
            } else {
                assertFalse("Final slide must not show Skip", slide.showSkip)
                assertTrue("Final slide must expose auth controls", slide.showAuthControls)
                assertNull("Final slide replaces primary nav CTA with auth buttons", slide.primaryButtonRes)
            }
        }
        assertEquals(R.string.onboarding_action_get_started, OnboardingSlideCatalog.slides.first().primaryButtonRes)
        assertEquals(
            listOf(
                R.string.onboarding_slide1_title,
                R.string.onboarding_slide2_title,
                R.string.onboarding_slide3_title,
                R.string.onboarding_slide4_title,
                R.string.onboarding_slide5_title
            ),
            OnboardingSlideCatalog.slides.map { it.titleRes }
        )
        assertEquals(R.string.onboarding_action_next, OnboardingSlideCatalog.slides[1].primaryButtonRes)
        assertEquals(R.string.onboarding_action_next, OnboardingSlideCatalog.slides[2].primaryButtonRes)
        assertEquals(R.string.onboarding_action_next, OnboardingSlideCatalog.slides[3].primaryButtonRes)
    }

    @Test
    fun onboardingNavigation_initialPageAndStepBounds_workForFirstTimeReturningAndReplayUsers() {
        // First-time user starts on Slide 1 (index 0)
        assertEquals(0, OnboardingSlideCatalog.initialPageFor(onboardingCompleted = false, isReplayMode = false))
        // Returning signed-out user jumps directly to final auth Slide 5 (index 4)
        assertEquals(4, OnboardingSlideCatalog.initialPageFor(onboardingCompleted = true, isReplayMode = false))
        // Replaying onboarding from Settings always starts at Slide 1 (index 0)
        assertEquals(0, OnboardingSlideCatalog.initialPageFor(onboardingCompleted = true, isReplayMode = true))

        // Returning user detection covers both explicit onboarding completion and pre-existing local progress
        assertFalse(OnboardingSlideCatalog.isReturningSignedOutUser(onboardingCompleted = false, hasLocalProgress = false))
        assertTrue(OnboardingSlideCatalog.isReturningSignedOutUser(onboardingCompleted = true, hasLocalProgress = false))
        assertTrue(OnboardingSlideCatalog.isReturningSignedOutUser(onboardingCompleted = false, hasLocalProgress = true))

        // Forward, backward, and skip bounds
        assertEquals(1, OnboardingSlideCatalog.nextPageFor(0))
        assertEquals(4, OnboardingSlideCatalog.nextPageFor(4))
        assertEquals(0, OnboardingSlideCatalog.previousPageFor(0))
        assertEquals(3, OnboardingSlideCatalog.previousPageFor(4))
        assertEquals(4, OnboardingSlideCatalog.skipTargetPage())
    }
}
