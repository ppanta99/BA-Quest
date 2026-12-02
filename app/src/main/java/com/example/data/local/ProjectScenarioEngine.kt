package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.BAProject
import com.example.data.model.KanbanColumn
import com.example.data.model.ProjectDifficulty
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

private const val TAG = "ProjectScenarioEngine"
private const val SCENARIO_ASSET_FILE = "project_scenarios.json"

@JsonClass(generateAdapter = true)
data class ScenarioLibraryJson(
    val version: Int = 2,
    val variantEditionTags: List<String> = emptyList(),
    val variantCompaniesByDomain: Map<String, List<String>> = emptyMap(),
    val scenarios: List<ScenarioTemplateJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ScenarioTemplateJson(
    val id: String,
    val title: String,
    val companyName: String,
    val domain: String,
    val difficultyTier: Int = ProjectDifficulty.PROFESSIONAL.tier,
    val summary: String,
    val businessGoal: String,
    val constraints: List<String>,
    val keyMetrics: List<String>,
    val userStories: List<StoryTemplateJson>,
    val stakeholderInsights: Map<String, List<String>> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class StoryTemplateJson(
    val code: String,
    val title: String,
    val description: String,
    val acceptanceCriteria: List<String>,
    val priority: String = "MEDIUM",
    val storyPoints: Int = 3
)

/**
 * Local JSON-driven Project Scenario Engine.
 * Loads predefined JSON project templates from `assets/project_scenarios.json`, selects an unseen
 * template scaled to the user's current BA Level (starting with easy, simple Starter projects
 * at Level 1 and gradually growing into Enterprise & Capstone programs), and populates fresh IDs,
 * user stories, stakeholder insights, and a bundled 5-question quiz — 100% offline on device.
 */
class ProjectScenarioEngine private constructor(
    private val loadRawJson: () -> String,
    private val moshi: Moshi
) {

    constructor(
        context: Context,
        moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    ) : this(
        loadRawJson = {
            context.applicationContext.assets.open(SCENARIO_ASSET_FILE)
                .bufferedReader()
                .use { it.readText() }
        },
        moshi = moshi
    )

    companion object {
        fun fromJsonLoader(
            jsonLoader: () -> String,
            moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        ): ProjectScenarioEngine = ProjectScenarioEngine(jsonLoader, moshi)
    }

    @Volatile
    private var cachedLibrary: ScenarioLibraryJson? = null

    fun loadLibrary(): ScenarioLibraryJson {
        cachedLibrary?.let { return it }
        synchronized(this) {
            cachedLibrary?.let { return it }
            val parsed = runCatching {
                val raw = loadRawJson()
                moshi.adapter(ScenarioLibraryJson::class.java).fromJson(raw)
            }.onFailure { err ->
                runCatching { Log.e(TAG, "Failed to parse $SCENARIO_ASSET_FILE", err) }
            }.getOrNull()

            val library = parsed?.takeIf { it.scenarios.isNotEmpty() } ?: fallbackLibrary()
            cachedLibrary = library
            return library
        }
    }

    fun availableTemplateCount(): Int = loadLibrary().scenarios.size

    fun generateProject(
        domainHint: String? = null,
        existingTitles: Set<String> = emptySet(),
        userLevel: Int = 1,
        random: Random = Random.Default
    ): BAProject {
        val library = loadLibrary()
        val normalizedHint = domainHint?.trim().orEmpty()
        val targetDifficulty = ProjectDifficulty.forLevel(userLevel)

        val domainTemplates = if (normalizedHint.isEmpty() || normalizedHint.equals("Any", ignoreCase = true)) {
            library.scenarios
        } else {
            library.scenarios.filter { it.domain.equals(normalizedHint, ignoreCase = true) }
                .ifEmpty { library.scenarios }
        }

        val exactTierMatches = domainTemplates.filter { it.difficultyTier == targetDifficulty.tier }
        val matchingTemplates = if (exactTierMatches.isNotEmpty()) {
            exactTierMatches
        } else {
            // Gracefully pick the closest available difficulty tier for the chosen domain
            val minDistance = domainTemplates.minOf { abs(it.difficultyTier - targetDifficulty.tier) }
            domainTemplates.filter { abs(it.difficultyTier - targetDifficulty.tier) == minDistance }
        }

        val unseenTemplates = matchingTemplates.filter { tpl ->
            existingTitles.none { existing -> existing.equals(tpl.title, ignoreCase = true) }
        }

        val selected = if (unseenTemplates.isNotEmpty()) {
            unseenTemplates[random.nextInt(unseenTemplates.size)]
        } else {
            matchingTemplates[random.nextInt(matchingTemplates.size)]
        }

        val resolvedDifficulty = ProjectDifficulty.fromTier(selected.difficultyTier)

        val needsVariant = existingTitles.any { it.equals(selected.title, ignoreCase = true) }
        val populatedTitle = if (needsVariant) {
            buildUniqueVariantTitle(
                baseTitle = selected.title,
                editionTags = library.variantEditionTags,
                existingTitles = existingTitles,
                random = random
            )
        } else {
            selected.title.trim()
        }

        val populatedCompany = if (needsVariant) {
            val alternateCompanies = library.variantCompaniesByDomain[selected.domain].orEmpty()
                .filterNot { it.equals(selected.companyName, ignoreCase = true) }
            if (alternateCompanies.isNotEmpty()) {
                alternateCompanies[random.nextInt(alternateCompanies.size)]
            } else {
                selected.companyName.trim()
            }
        } else {
            selected.companyName.trim()
        }

        val populatedStories = selected.userStories.mapIndexed { idx, storyTpl ->
            val priority = when (storyTpl.priority.uppercase()) {
                "HIGH" -> StoryPriority.HIGH
                "LOW" -> StoryPriority.LOW
                else -> StoryPriority.MEDIUM
            }
            UserStory(
                id = UUID.randomUUID().toString(),
                code = storyTpl.code.ifBlank { "US-%02d".format(idx + 1) },
                title = storyTpl.title.trim(),
                description = storyTpl.description.trim(),
                acceptanceCriteria = storyTpl.acceptanceCriteria.map { it.trim() }.filter { it.isNotEmpty() },
                priority = priority,
                storyPoints = storyTpl.storyPoints.coerceIn(1, 13),
                column = KanbanColumn.BACKLOG
            )
        }

        val cleanedInsights = selected.stakeholderInsights.mapNotNull { (key, notes) ->
            val validPersonaKey = StakeholderPersona.entries
                .firstOrNull { it.name.equals(key, ignoreCase = true) }
                ?.name ?: return@mapNotNull null
            val cleanedNotes = notes.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanedNotes.isEmpty()) null else validPersonaKey to cleanedNotes
        }.toMap()

        val draftProject = BAProject(
            id = UUID.randomUUID().toString(),
            title = populatedTitle,
            companyName = populatedCompany,
            domain = selected.domain.trim(),
            summary = selected.summary.trim(),
            businessGoal = selected.businessGoal.trim(),
            constraints = selected.constraints.map { it.trim() }.filter { it.isNotEmpty() },
            keyMetrics = selected.keyMetrics.map { it.trim() }.filter { it.isNotEmpty() },
            userStories = populatedStories,
            stakeholderInsights = cleanedInsights,
            difficultyTier = resolvedDifficulty.tier,
            difficultyLabel = resolvedDifficulty.label
        )

        val bundledQuiz = LocalBASimulationEngine.generateProjectQuiz(
            project = draftProject,
            previousAttemptsForProject = 0
        )

        return draftProject.copy(bundledQuiz = bundledQuiz)
    }

    private fun buildUniqueVariantTitle(
        baseTitle: String,
        editionTags: List<String>,
        existingTitles: Set<String>,
        random: Random
    ): String {
        val tags = editionTags.ifEmpty {
            listOf("Phase 2 Expansion", "Regional Rollout", "Enterprise Edition")
        }.shuffled(random)
        for (tag in tags) {
            val candidate = "$baseTitle · $tag"
            if (existingTitles.none { it.equals(candidate, ignoreCase = true) }) {
                return candidate
            }
        }
        var wave = 2
        while (existingTitles.any { it.equals("$baseTitle (Wave $wave)", ignoreCase = true) }) {
            wave++
        }
        return "$baseTitle (Wave $wave)"
    }

    private fun fallbackLibrary(): ScenarioLibraryJson = ScenarioLibraryJson(
        version = 2,
        scenarios = listOf(
            ScenarioTemplateJson(
                id = "fallback_core",
                title = "Coffee Shop Digital Punch Card",
                companyName = "Morning Bean Cafe",
                domain = "Fintech",
                difficultyTier = ProjectDifficulty.STARTER.tier,
                summary = "Regular customers keep losing their paper coffee stamp cards, so staff spend extra time writing replacements during the morning rush.",
                businessGoal = "Let customers collect digital coffee stamps on their phone so 9 drinks earn 1 free drink automatically.",
                constraints = listOf(
                    "Must work in under 5 seconds at the cash register",
                    "Customers should not need to remember a complicated password"
                ),
                keyMetrics = listOf(
                    "80% of regular customers switch from paper cards within 60 days",
                    "Checkout scan takes less than 5 seconds"
                ),
                userStories = listOf(
                    StoryTemplateJson(
                        code = "US-01",
                        title = "Automated intake validation rules",
                        description = "As an operations analyst, I want incoming work requests validated automatically, so that incomplete items never enter execution.",
                        acceptanceCriteria = listOf(
                            "Given required metadata is missing, When submitted, Then the form blocks submission with field-level guidance.",
                            "Given all rules pass, When submitted, Then the request queues immediately with an audit timestamp."
                        ),
                        priority = "HIGH",
                        storyPoints = 5
                    ),
                    StoryTemplateJson(
                        code = "US-02",
                        title = "SLA escalation alerts for stalled items",
                        description = "As a team lead, I want alerts when an active request sits idle past 4 hours, so that bottlenecks are cleared proactively.",
                        acceptanceCriteria = listOf(
                            "Given an item remains unassigned for 4 hours, When evaluated, Then an escalation alert notifies the shift lead.",
                            "Given the item is claimed, When updated, Then the escalation flag clears automatically."
                        ),
                        priority = "MEDIUM",
                        storyPoints = 3
                    )
                ),
                stakeholderInsights = mapOf(
                    StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf("Reducing turnaround by 25% unlocks Q4 expansion budget."),
                    StakeholderPersona.PRODUCT_OWNER.name to listOf("Prioritize US-01 validation first to stop bad data at the gate."),
                    StakeholderPersona.SOFTWARE_DEVELOPER.name to listOf("Queue ERP writes asynchronously to absorb legacy latency spikes."),
                    StakeholderPersona.QA_TESTER.name to listOf("Verify audit logs record actor ID and UTC timestamps on every transition.")
                )
            )
        )
    )
}
