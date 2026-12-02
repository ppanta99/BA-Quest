package com.example

import com.example.data.local.ProjectScenarioEngine
import com.example.data.model.KanbanColumn
import com.example.data.model.ProjectDifficulty
import com.example.data.model.StakeholderPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ProjectScenarioEngineTest {

    private val allDomains = listOf("Logistics", "Fintech", "HealthTech", "E-Commerce", "SaaS", "EdTech")

    private fun loadBundledScenariosJson(): String {
        val candidates = listOf(
            File("src/main/assets/project_scenarios.json"),
            File("app/src/main/assets/project_scenarios.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate project_scenarios.json in ${candidates.map { it.absolutePath }}")
        return file.readText()
    }

    private fun createEngine(): ProjectScenarioEngine =
        ProjectScenarioEngine.fromJsonLoader(::loadBundledScenariosJson)

    @Test
    fun bundledJsonLibraryParsesAllTieredTemplatesCleanly() {
        val engine = createEngine()
        val library = engine.loadLibrary()

        assertEquals(2, library.version)
        assertEquals(40, library.scenarios.size)
        assertTrue(library.variantEditionTags.size >= 3)
        assertTrue(library.variantCompaniesByDomain.keys.containsAll(allDomains))

        // Verify every difficulty tier (1..5) covers all 6 domains
        ProjectDifficulty.entries.forEach { diff ->
            val tierTemplates = library.scenarios.filter { it.difficultyTier == diff.tier }
            assertTrue("Tier ${diff.tier} (${diff.label}) should have at least 6 templates", tierTemplates.size >= 6)
            allDomains.forEach { domain ->
                assertTrue(
                    "Tier ${diff.tier} missing domain $domain",
                    tierTemplates.any { it.domain.equals(domain, ignoreCase = true) }
                )
            }
        }

        library.scenarios.forEach { tpl ->
            assertTrue("Template ${tpl.id} title blank", tpl.title.isNotBlank())
            assertTrue("Template ${tpl.id} company blank", tpl.companyName.isNotBlank())
            val expectedStories = ProjectDifficulty.fromTier(tpl.difficultyTier).targetStoryCount
            assertEquals(
                "Template ${tpl.id} (tier ${tpl.difficultyTier}) should have $expectedStories stories",
                expectedStories,
                tpl.userStories.size
            )
            tpl.userStories.forEach { story ->
                assertTrue("Story ${story.code} in ${tpl.id} needs >= 2 AC", story.acceptanceCriteria.size >= 2)
            }
            StakeholderPersona.entries.forEach { persona ->
                assertTrue(
                    "Template ${tpl.id} missing insight for ${persona.name}",
                    tpl.stakeholderInsights[persona.name].orEmpty().isNotEmpty()
                )
            }
        }
    }

    @Test
    fun projectsStartEasyAtLevel1AndGrowProgressivelyBiggerWithUserLevel() {
        val engine = createEngine()

        val starterProject = engine.generateProject(domainHint = "Any", userLevel = 1, random = Random(10))
        val growingProject = engine.generateProject(domainHint = "Any", userLevel = 15, random = Random(11))
        val proProject = engine.generateProject(domainHint = "Any", userLevel = 42, random = Random(12))
        val enterpriseProject = engine.generateProject(domainHint = "Any", userLevel = 74, random = Random(13))
        val capstoneProject = engine.generateProject(domainHint = "Any", userLevel = 95, random = Random(14))

        assertEquals(1, starterProject.difficultyTier)
        assertEquals("Starter", starterProject.difficultyLabel)
        assertEquals(2, starterProject.userStories.size)

        assertEquals(2, growingProject.difficultyTier)
        assertEquals("Growing", growingProject.difficultyLabel)
        assertEquals(3, growingProject.userStories.size)

        assertEquals(3, proProject.difficultyTier)
        assertEquals("Professional", proProject.difficultyLabel)
        assertEquals(4, proProject.userStories.size)

        assertEquals(4, enterpriseProject.difficultyTier)
        assertEquals("Enterprise", enterpriseProject.difficultyLabel)
        assertEquals(5, enterpriseProject.userStories.size)

        assertEquals(5, capstoneProject.difficultyTier)
        assertEquals("Capstone", capstoneProject.difficultyLabel)
        assertEquals(6, capstoneProject.userStories.size)

        // Confirm monotonic story growth as level rises
        assertTrue(starterProject.userStories.size < growingProject.userStories.size)
        assertTrue(growingProject.userStories.size < proProject.userStories.size)
        assertTrue(proProject.userStories.size < enterpriseProject.userStories.size)
        assertTrue(enterpriseProject.userStories.size < capstoneProject.userStories.size)
    }

    @Test
    fun generateProjectRespectsRequestedDomainAndPopulatesAllFields() {
        val engine = createEngine()

        allDomains.forEachIndexed { idx, domain ->
            val project = engine.generateProject(domainHint = domain, userLevel = 1, random = Random(100 + idx))
            assertEquals(domain, project.domain)
            assertEquals(1, project.difficultyTier)
            assertTrue(project.title.isNotBlank())
            assertTrue(project.companyName.isNotBlank())
            assertTrue(project.summary.isNotBlank())
            assertTrue(project.businessGoal.isNotBlank())
            assertTrue(project.constraints.size >= 2)
            assertTrue(project.keyMetrics.size >= 2)
            assertEquals(2, project.userStories.size)
            assertTrue(project.userStories.all { it.column == KanbanColumn.BACKLOG })
            assertTrue(project.userStories.all { it.acceptanceCriteria.size >= 2 })
            assertEquals(5, project.bundledQuiz.size)
            assertTrue(project.bundledQuiz.all { it.options.size == 4 && it.correctIndex in 0..3 })
            StakeholderPersona.entries.forEach { persona ->
                assertFalse(
                    "Missing stakeholder insights for ${persona.name}",
                    project.stakeholderInsights[persona.name].orEmpty().isEmpty()
                )
            }
        }
    }

    @Test
    fun repeatedGenerationAvoidsDuplicatesAndSynthesizesVariantsWhenExhausted() {
        val engine = createEngine()
        val seenTitles = mutableSetOf<String>()

        // Generating 6 Logistics Starter projects must synthesize unique variant editions cleanly
        repeat(6) { step ->
            val project = engine.generateProject(
                domainHint = "Logistics",
                existingTitles = seenTitles,
                userLevel = 1,
                random = Random(step + 7)
            )
            assertEquals("Logistics", project.domain)
            assertEquals(1, project.difficultyTier)
            assertFalse("Duplicate title generated: ${project.title}", project.title in seenTitles)
            seenTitles.add(project.title)
        }
        assertEquals(6, seenTitles.size)
    }

    @Test
    fun invalidJsonFallsBackGracefullyWithoutCrashing() {
        val brokenEngine = ProjectScenarioEngine.fromJsonLoader(jsonLoader = { "{ malformed json" })
        val project = brokenEngine.generateProject(domainHint = "Any", userLevel = 1, random = Random(1))

        assertTrue(project.title.isNotBlank())
        assertTrue(project.userStories.isNotEmpty())
        assertEquals(1, project.difficultyTier)
        assertEquals(5, project.bundledQuiz.size)
        assertNotEquals("", project.id)
    }
}
