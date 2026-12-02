package com.example

import com.example.data.model.BARank
import com.example.data.model.MilestoneProgression
import com.example.data.model.ProjectDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelProgressionAndBadgesTest {

    @Test
    fun levelCurveIsStrictlyMonotonicFromLevel1ToLevel100() {
        var previousXp = -1
        for (level in 1..100) {
            val required = MilestoneProgression.xpRequiredForLevel(level)
            assertTrue("XP for level $level must exceed level ${level - 1}", required > previousXp)
            assertEquals("levelForXp must round-trip exact threshold for level $level", level, MilestoneProgression.levelForXp(required))
            if (level > 1) {
                assertEquals(
                    "One XP below level $level should still be level ${level - 1}",
                    level - 1,
                    MilestoneProgression.levelForXp(required - 1)
                )
            }
            previousXp = required
        }

        // Clamping beyond Level 100 stays at Level 100 and marks quest passed
        val level100Xp = MilestoneProgression.xpRequiredForLevel(100)
        val championRank = BARank.fromXp(level100Xp + 5000)
        assertEquals(100, championRank.level)
        assertTrue(championRank.isQuestPassed)
        assertEquals(1f, championRank.progressFor(level100Xp + 5000), 0.0001f)
        assertNull(championRank.nextMilestoneLevel)
    }

    @Test
    fun everyTenLevelsAwardsDistinctMilestoneBadgeUpToLevel100() {
        val expectedLevels = listOf(10, 20, 30, 40, 50, 60, 70, 80, 90, 100)
        assertEquals(expectedLevels, MilestoneProgression.milestoneLevels)
        assertEquals(10, MilestoneProgression.allBadges.size)

        val unlocked = mutableSetOf<Int>()
        for (level in 1..100) {
            val newlyUnlocked = MilestoneProgression.newlyUnlockedBadges(level, unlocked)
            if (level % 10 == 0) {
                assertEquals("Level $level must award exactly 1 milestone badge", 1, newlyUnlocked.size)
                assertEquals(level, newlyUnlocked.first().level)
                unlocked.add(level)
            } else {
                assertTrue("Level $level should not unlock a milestone badge", newlyUnlocked.isEmpty())
            }
        }
        assertEquals(expectedLevels.toSet(), unlocked)

        // Already-unlocked milestones must never re-trigger
        assertTrue(MilestoneProgression.newlyUnlockedBadges(100, unlocked).isEmpty())
    }

    @Test
    fun level100GrandVictoryCongratulatesUserWithPassedTheBAQuest() {
        val level100Badge = MilestoneProgression.badgeForLevel(100)
        assertNotNull(level100Badge)
        assertTrue(level100Badge!!.isGrandVictory)
        assertTrue(
            "Level 100 headline must say Passed the BA Quest",
            level100Badge.congratulationHeadline.contains("Passed the BA Quest", ignoreCase = true)
        )
        assertTrue(
            "Level 100 message must congratulate user on Passing the BA Quest",
            level100Badge.congratulationMessage.contains("Passed the BA Quest", ignoreCase = true)
        )

        // Earlier badges (10..90) must not be marked grand victory
        (10..90 step 10).forEach { lvl ->
            val badge = MilestoneProgression.badgeForLevel(lvl)
            assertNotNull(badge)
            assertFalse("Level $lvl should not be grand victory", badge!!.isGrandVictory)
        }
    }

    @Test
    fun difficultyTiersMapCorrectlyAcrossFullLevel1To100Range() {
        assertEquals(ProjectDifficulty.STARTER, ProjectDifficulty.forLevel(1))
        assertEquals(ProjectDifficulty.STARTER, ProjectDifficulty.forLevel(9))
        assertEquals(ProjectDifficulty.GROWING, ProjectDifficulty.forLevel(10))
        assertEquals(ProjectDifficulty.GROWING, ProjectDifficulty.forLevel(29))
        assertEquals(ProjectDifficulty.PROFESSIONAL, ProjectDifficulty.forLevel(30))
        assertEquals(ProjectDifficulty.PROFESSIONAL, ProjectDifficulty.forLevel(59))
        assertEquals(ProjectDifficulty.ENTERPRISE, ProjectDifficulty.forLevel(60))
        assertEquals(ProjectDifficulty.ENTERPRISE, ProjectDifficulty.forLevel(89))
        assertEquals(ProjectDifficulty.CAPSTONE, ProjectDifficulty.forLevel(90))
        assertEquals(ProjectDifficulty.CAPSTONE, ProjectDifficulty.forLevel(100))
    }

    @Test
    fun nextMilestoneLevelTracksUpcomingMultipleOfTen() {
        assertEquals(10, MilestoneProgression.nextMilestoneLevel(1))
        assertEquals(10, MilestoneProgression.nextMilestoneLevel(9))
        assertEquals(20, MilestoneProgression.nextMilestoneLevel(10))
        assertEquals(100, MilestoneProgression.nextMilestoneLevel(91))
        assertNull(MilestoneProgression.nextMilestoneLevel(100))
    }
}
