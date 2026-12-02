package com.example.data.model

/**
 * Progressive project complexity tiers unlocked automatically as the user's BA Level increases.
 * Beginners start with simple, everyday 2-story projects (Tier 1) and gradually advance
 * up to flagship 6-story global transformation programs at Levels 90–100 (Tier 5).
 */
enum class ProjectDifficulty(
    val tier: Int,
    val label: String,
    val shortBadge: String,
    val levelRangeLabel: String,
    val minLevel: Int,
    val maxLevel: Int,
    val targetStoryCount: Int,
    val summaryDescription: String
) {
    STARTER(
        tier = 1,
        label = "Starter",
        shortBadge = "Starter · Easy",
        levelRangeLabel = "Lvl 1–9",
        minLevel = 1,
        maxLevel = 9,
        targetStoryCount = 2,
        summaryDescription = "Simple, everyday projects with clear goals and 2 focused user stories."
    ),
    GROWING(
        tier = 2,
        label = "Growing",
        shortBadge = "Growing",
        levelRangeLabel = "Lvl 10–29",
        minLevel = 10,
        maxLevel = 29,
        targetStoryCount = 3,
        summaryDescription = "Practical multi-step business workflows with 3 user stories and clear constraints."
    ),
    PROFESSIONAL(
        tier = 3,
        label = "Professional",
        shortBadge = "Professional",
        levelRangeLabel = "Lvl 30–59",
        minLevel = 30,
        maxLevel = 59,
        targetStoryCount = 4,
        summaryDescription = "Full cross-functional software initiatives with 4 user stories and strict SLAs."
    ),
    ENTERPRISE(
        tier = 4,
        label = "Enterprise",
        shortBadge = "Enterprise",
        levelRangeLabel = "Lvl 60–89",
        minLevel = 60,
        maxLevel = 89,
        targetStoryCount = 5,
        summaryDescription = "Regulated, multi-system enterprise platforms with 5 user stories and deep compliance."
    ),
    CAPSTONE(
        tier = 5,
        label = "Capstone",
        shortBadge = "Capstone · Master",
        levelRangeLabel = "Lvl 90–100",
        minLevel = 90,
        maxLevel = 100,
        targetStoryCount = 6,
        summaryDescription = "Flagship global transformation programs with 6 user stories for BA masters."
    );

    companion object {
        fun forLevel(level: Int): ProjectDifficulty {
            val clamped = level.coerceIn(1, MilestoneProgression.MAX_LEVEL)
            return entries.firstOrNull { clamped in it.minLevel..it.maxLevel } ?: STARTER
        }

        fun fromTier(tier: Int): ProjectDifficulty =
            entries.firstOrNull { it.tier == tier } ?: STARTER
    }
}

enum class BadgePalette {
    EMERALD,
    SKY,
    COBALT,
    INDIGO,
    VIOLET,
    AMBER,
    CORAL,
    TEAL,
    CRIMSON,
    CHAMPION_GOLD
}

data class MilestoneBadge(
    val level: Int,
    val title: String,
    val subtitle: String,
    val congratulationHeadline: String,
    val congratulationMessage: String,
    val unlockedComplexityNote: String,
    val palette: BadgePalette,
    val isGrandVictory: Boolean = false
)

/**
 * Pure deterministic Level 1–100 XP curve and every-10-levels Milestone Badge registry.
 */
object MilestoneProgression {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 100
    const val MILESTONE_STEP = 10

    val milestoneLevels: List<Int> = (10..100 step MILESTONE_STEP).toList()

    val allBadges: List<MilestoneBadge> = listOf(
        MilestoneBadge(
            level = 10,
            title = "Starter Spark",
            subtitle = "Level 10 · Growing Projects Unlocked",
            congratulationHeadline = "Congratulations! Level 10 Reached",
            congratulationMessage = "You mastered simple starter projects and clear user stories. Ready for the next step? Growing 3-story business projects are now unlocked!",
            unlockedComplexityNote = "Unlocked: Growing Projects (3 user stories)",
            palette = BadgePalette.EMERALD
        ),
        MilestoneBadge(
            level = 20,
            title = "Backlog Builder",
            subtitle = "Level 20 · Requirements Craft",
            congratulationHeadline = "Congratulations! Level 20 Reached",
            congratulationMessage = "Your acceptance criteria are crisp, testable, and stakeholder-ready. Keep sharpening your elicitation skills across domains!",
            unlockedComplexityNote = "Growing Mastery · Higher-stakes stakeholder trade-offs",
            palette = BadgePalette.SKY
        ),
        MilestoneBadge(
            level = 30,
            title = "Stakeholder Bridge",
            subtitle = "Level 30 · Professional Projects Unlocked",
            congratulationHeadline = "Congratulations! Level 30 Reached",
            congratulationMessage = "You balance business goals, engineering constraints, and QA rigor with confidence. Professional 4-story software simulations are now unlocked!",
            unlockedComplexityNote = "Unlocked: Professional Projects (4 user stories)",
            palette = BadgePalette.COBALT
        ),
        MilestoneBadge(
            level = 40,
            title = "Sprint Strategist",
            subtitle = "Level 40 · Agile Delivery Leader",
            congratulationHeadline = "Congratulations! Level 40 Reached",
            congratulationMessage = "Your prioritization, decision logging, and sprint governance are operating at a senior agile level. Outstanding momentum!",
            unlockedComplexityNote = "Professional Mastery · Cross-functional SLA balancing",
            palette = BadgePalette.INDIGO
        ),
        MilestoneBadge(
            level = 50,
            title = "Halfway Hero",
            subtitle = "Level 50 · Halfway to BA Mastery",
            congratulationHeadline = "Congratulations! Level 50 Milestone",
            congratulationMessage = "You've reached the halfway mark of the BA Quest! Your analytical discipline and stakeholder alignment truly stand out.",
            unlockedComplexityNote = "Midpoint Milestone · 50% of the way to Level 100",
            palette = BadgePalette.VIOLET
        ),
        MilestoneBadge(
            level = 60,
            title = "Enterprise Pathfinder",
            subtitle = "Level 60 · Enterprise Projects Unlocked",
            congratulationHeadline = "Congratulations! Level 60 Reached",
            congratulationMessage = "You're ready for regulated, multi-system architecture. Enterprise 5-story platform simulations are now unlocked!",
            unlockedComplexityNote = "Unlocked: Enterprise Projects (5 user stories)",
            palette = BadgePalette.AMBER
        ),
        MilestoneBadge(
            level = 70,
            title = "Governance Guardian",
            subtitle = "Level 70 · Compliance & NFR Specialist",
            congratulationHeadline = "Congratulations! Level 70 Reached",
            congratulationMessage = "Audit trails, security NFRs, and zero-downtime rollouts are second nature to you now. Keep leading with clarity!",
            unlockedComplexityNote = "Enterprise Mastery · Regulatory & architectural precision",
            palette = BadgePalette.CORAL
        ),
        MilestoneBadge(
            level = 80,
            title = "Principal Visionary",
            subtitle = "Level 80 · Executive Strategy",
            congratulationHeadline = "Congratulations! Level 80 Reached",
            congratulationMessage = "Executive stakeholders trust your ROI framing and risk mitigation. You are operating at Principal Business Analyst caliber!",
            unlockedComplexityNote = "Executive Readiness · Preparing for Capstone Programs",
            palette = BadgePalette.TEAL
        ),
        MilestoneBadge(
            level = 90,
            title = "Capstone Commander",
            subtitle = "Level 90 · Flagship Capstone Unlocked",
            congratulationHeadline = "Congratulations! Level 90 Reached",
            congratulationMessage = "Flagship 6-story global transformation Capstone programs are now unlocked! Only 10 levels remain to pass the BA Quest!",
            unlockedComplexityNote = "Unlocked: Capstone Programs (6 user stories)",
            palette = BadgePalette.CRIMSON
        ),
        MilestoneBadge(
            level = 100,
            title = "BA Quest Champion",
            subtitle = "Level 100 · Passed the BA Quest",
            congratulationHeadline = "Passed the BA Quest!",
            congratulationMessage = "Congratulations! You reached Level 100 and officially Passed the BA Quest! From simple starter briefs to global enterprise capstones, you have mastered every craft of a world-class Business Analyst.",
            unlockedComplexityNote = "Grand Victory · All 10 Milestone Badges & 5 Complexity Tiers Mastered",
            palette = BadgePalette.CHAMPION_GOLD,
            isGrandVictory = true
        )
    )

    private val badgesByLevel: Map<Int, MilestoneBadge> = allBadges.associateBy { it.level }

    /**
     * XP cost to advance from [level] to [level + 1].
     * Early levels advance briskly (80 XP each) so beginners experience momentum and earn their
     * first Level 10 badge quickly, then gradually deepen across higher tiers.
     */
    fun xpStepForLevel(level: Int): Int = when {
        level < 10 -> 80
        level < 30 -> 100
        level < 60 -> 120
        level < 90 -> 150
        else -> 180
    }

    /**
     * Cumulative total XP required to reach [level] (1..100). Level 1 starts at 0 XP.
     */
    fun xpRequiredForLevel(level: Int): Int {
        val target = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        var cumulative = 0
        for (lvl in 1 until target) {
            cumulative += xpStepForLevel(lvl)
        }
        return cumulative
    }

    /**
     * Resolves the user's current level (1..100) from their cumulative [xp].
     */
    fun levelForXp(xp: Int): Int {
        val safeXp = xp.coerceAtLeast(0)
        var level = MIN_LEVEL
        var cumulative = 0
        while (level < MAX_LEVEL) {
            val step = xpStepForLevel(level)
            if (safeXp < cumulative + step) {
                return level
            }
            cumulative += step
            level++
        }
        return MAX_LEVEL
    }

    /**
     * Descriptive BA rank title for any level between 1 and 100.
     */
    fun rankTitleForLevel(level: Int): String = when (level.coerceIn(MIN_LEVEL, MAX_LEVEL)) {
        in 1..9 -> "Junior BA Apprentice"
        in 10..19 -> "Requirements Explorer"
        in 20..29 -> "Associate Business Analyst"
        in 30..39 -> "Stakeholder Whisperer"
        in 40..49 -> "Agile BA Practitioner"
        in 50..59 -> "Lead Systems Analyst"
        in 60..69 -> "Senior Business Analyst"
        in 70..79 -> "Enterprise BA Architect"
        in 80..89 -> "Principal BA Strategist"
        in 90..99 -> "Executive Transformation Lead"
        else -> "BA Quest Champion"
    }

    fun badgeForLevel(level: Int): MilestoneBadge? = badgesByLevel[level]

    /**
     * Returns all milestone badges (multiples of 10 from 10..100) that the user has now reached
     * and had not previously unlocked, sorted ascending (ending with Level 100 if crossed).
     */
    fun newlyUnlockedBadges(
        newLevel: Int,
        alreadyUnlockedLevels: Set<Int>
    ): List<MilestoneBadge> {
        val clamped = newLevel.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return allBadges.filter { badge ->
            badge.level <= clamped && badge.level !in alreadyUnlockedLevels
        }
    }

    /**
     * Returns the next upcoming multiple-of-10 badge level, or null if Level 100 is reached.
     */
    fun nextMilestoneLevel(currentLevel: Int): Int? {
        val clamped = currentLevel.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return milestoneLevels.firstOrNull { it > clamped }
    }

    /**
     * Scales story-completion / project-creation XP rewards slightly with project difficulty tier.
     */
    fun projectCreationXp(difficultyTier: Int): Int = 25 + ((difficultyTier - 1).coerceIn(0, 4) * 5)

    fun storyDoneXp(difficultyTier: Int): Int = 15 + ((difficultyTier - 1).coerceIn(0, 4) * 5)
}
