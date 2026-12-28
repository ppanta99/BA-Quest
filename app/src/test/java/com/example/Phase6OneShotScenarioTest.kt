package com.example

import com.example.data.local.GenerationRequestRecord
import com.example.data.local.GenerationRequestStatus
import com.example.data.local.ScenarioGenerationStore
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCaseValidator
import com.example.data.model.ReusableScenarioEngine
import com.example.data.model.ScenarioChangeRequest
import com.example.data.model.ScenarioCompany
import com.example.data.model.ScenarioContextFactor
import com.example.data.model.ScenarioDelivery
import com.example.data.model.ScenarioDialogueNode
import com.example.data.model.ScenarioDiscovery
import com.example.data.model.ScenarioEvidence
import com.example.data.model.ScenarioHypothesis
import com.example.data.model.ScenarioMetric
import com.example.data.model.ScenarioMetricValue
import com.example.data.model.ScenarioOutcome
import com.example.data.model.ScenarioPackage
import com.example.data.model.ScenarioPackageValidator
import com.example.data.model.ScenarioProcess
import com.example.data.model.ScenarioProcessNode
import com.example.data.model.ScenarioRequirement
import com.example.data.model.ScenarioRubricCheck
import com.example.data.model.ScenarioSponsor
import com.example.data.model.ScenarioStakeholder
import com.example.data.model.ScenarioTestCase
import com.example.data.model.ScenarioTraceHighlight
import com.example.data.model.ScenarioValidationResult
import com.example.data.remote.FirebaseAiOneShotScenarioProvider
import com.example.data.remote.OneShotGenerationResult
import com.example.data.remote.OneShotScenarioGenerator
import com.example.data.remote.ScenarioGenerationDisabledException
import com.example.data.remote.ScenarioGenerationProvider
import com.example.data.remote.ScenarioGenerationRequest
import com.example.viewmodel.ReusableScenarioController
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class Phase6OneShotScenarioTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class CountingFakeProvider(
        override val isLiveProviderEnabled: Boolean = true,
        override val modelLabel: String = "fake-one-shot-v1",
        private val responseBlock: suspend (ScenarioGenerationRequest, Int) -> String
    ) : ScenarioGenerationProvider {
        val callCount = AtomicInteger(0)
        val capturedRequests = mutableListOf<ScenarioGenerationRequest>()

        override suspend fun generateRawJson(request: ScenarioGenerationRequest): String {
            val n = callCount.incrementAndGet()
            synchronized(capturedRequests) {
                capturedRequests += request
            }
            return responseBlock(request, n)
        }
    }

    private fun newStore(): ScenarioGenerationStore =
        ScenarioGenerationStore(tempFolder.newFolder("scenarios_${System.nanoTime()}"))

    private fun warehouseFixture(
        id: String = "warehouse-stock-rec-01"
    ): ScenarioPackage = ScenarioPackage(
        schemaVersion = 1,
        id = id,
        industry = "Warehousing",
        difficulty = "Intermediate",
        company = ScenarioCompany(
            name = "Northdock Depot",
            description = "Regional dry-goods distribution hub handling pallet intake and daily bin audits."
        ),
        title = "Warehouse Stock Reconciliation",
        objectives = listOf(
            "Reduce unresolved daily bin variances without weakening dual-count controls.",
            "Distinguish queue wait time from active counting work on one pallet batch."
        ),
        sponsor = ScenarioSponsor(
            name = "Priya Nair",
            role = "Operations Director",
            memo = "Night-shift bin variances delay morning dispatch while supervisors re-enter paper tallies into the ERP."
        ),
        delivery = ScenarioDelivery(
            approach = "Scrum (1-week pilot sprint)",
            context = "Single depot aisle pilot with handheld scanners",
            sprintGoal = "Stabilise daily stock variance tracking while protecting dual-count sign-off",
            capacityPoints = 10,
            changeAuthority = "Operations Director",
            businessAcceptanceOwner = "Inventory Controller",
            daysPerWeek = 5,
            decisionRuleSummary = "Dual-count audit control cannot be waived for speed."
        ),
        metrics = listOf(
            ScenarioMetric(
                id = "WM1",
                name = "Unresolved variance rate",
                unit = "%",
                definition = "Daily bins with unresolved variance divided by total audited bins.",
                comparator = "LTE",
                targetValue = 4.0,
                baseline = ScenarioMetricValue(count = 18, total = 200),
                pilot = ScenarioMetricValue(count = 6, total = 200)
            ),
            ScenarioMetric(
                id = "WM2",
                name = "Re-entry effort",
                unit = "minutes/day",
                definition = "Daily tally count multiplied by minutes spent transcribing per sheet.",
                comparator = "LTE",
                targetValue = 60.0,
                baseline = ScenarioMetricValue(volume = 12, minutesPerUnit = 10),
                pilot = ScenarioMetricValue(volume = 5, minutesPerUnit = 10)
            ),
            ScenarioMetric(
                id = "WM3",
                name = "First-pass count accuracy",
                unit = "%",
                definition = "Matched bin counts divided by total audited bins.",
                comparator = "GTE",
                targetValue = 95.0,
                baseline = ScenarioMetricValue(count = 170, total = 200),
                pilot = ScenarioMetricValue(count = 192, total = 200)
            )
        ),
        evidence = listOf(
            ScenarioEvidence(
                id = "WE01",
                stage = 1,
                source = "Sponsor memo",
                text = "Paper tally sheets accumulate at the dock desk overnight before ERP entry."
            ),
            ScenarioEvidence(
                id = "WE02",
                stage = 2,
                source = "Floor Supervisor interview",
                text = "Pickers pause replenishment whenever a bin count differs by more than two cartons."
            ),
            ScenarioEvidence(
                id = "WE03",
                stage = 2,
                source = "Receiving Clerk interview",
                text = "Night shift writes counts on clipboards because dead-zone Wi-Fi drops tablet sync."
            ),
            ScenarioEvidence(
                id = "WE04",
                stage = 2,
                source = "Internal Audit SOP",
                text = "Variance adjustments above 500 units require independent dual-count sign-off before posting.",
                isKeyControl = true
            ),
            ScenarioEvidence(
                id = "WE05",
                stage = 2,
                source = "Inventory Controller interview",
                text = "ERP rejects partial batch uploads if the reason code is missing."
            ),
            ScenarioEvidence(
                id = "WE06",
                stage = 3,
                source = "Batch #408 trace log",
                text = "Pallet sheet waited 140 minutes in the dock tray while active verification took 18 minutes.",
                isTraceEvidence = true
            ),
            ScenarioEvidence(
                id = "WE99",
                stage = 5,
                source = "Pilot reconciliation summary",
                text = "Week 1 pilot reduced unresolved variance from 18/200 to 6/200 and raised accuracy to 192/200.",
                isPilotReport = true
            )
        ),
        stakeholders = listOf(
            ScenarioStakeholder(
                id = "ST-1",
                name = "Marco Silva",
                role = "Floor Supervisor",
                goal = "Keep morning dispatch moving on schedule.",
                power = "high",
                interest = "high",
                conflict = "Wants faster variance posting even if checks are deferred.",
                topic = "dispatch pauses and variance thresholds",
                dialogue = listOf(
                    ScenarioDialogueNode(
                        id = "WD-1",
                        keywords = listOf("pause", "variance", "dispatch"),
                        unlocksEvidenceId = "WE02",
                        reply = "Pickers pause replenishment whenever a bin count differs by more than two cartons."
                    )
                )
            ),
            ScenarioStakeholder(
                id = "ST-2",
                name = "Dana Cho",
                role = "Receiving Clerk",
                goal = "Avoid double typing tally sheets after night shift.",
                power = "low",
                interest = "high",
                conflict = "Stops using tablets when Wi-Fi drops in aisle four.",
                topic = "night shift clipboards and Wi-Fi drops",
                dialogue = listOf(
                    ScenarioDialogueNode(
                        id = "WD-2",
                        keywords = listOf("clipboard", "wifi", "wi-fi", "tablet", "night"),
                        unlocksEvidenceId = "WE03",
                        reply = "Night shift writes counts on clipboards because dead-zone Wi-Fi drops tablet sync."
                    )
                )
            ),
            ScenarioStakeholder(
                id = "ST-3",
                name = "Laila Osei",
                role = "Internal Auditor",
                goal = "Prevent unverified shrinkage write-offs.",
                power = "high",
                interest = "high",
                conflict = "Blocks any shortcut that bypasses dual-count sign-off.",
                topic = "dual-count control and audit policy",
                dialogue = listOf(
                    ScenarioDialogueNode(
                        id = "WD-3",
                        keywords = listOf("audit", "dual", "control", "sign-off", "policy"),
                        unlocksEvidenceId = "WE04",
                        reply = "Variance adjustments above 500 units require independent dual-count sign-off before posting."
                    )
                )
            ),
            ScenarioStakeholder(
                id = "ST-4",
                name = "Kenji Sato",
                role = "Inventory Controller",
                goal = "Keep ERP ledger totals accurate each morning.",
                power = "high",
                interest = "high",
                conflict = "Needs reason codes on every adjustment batch.",
                topic = "ERP batch rejections and reason codes",
                dialogue = listOf(
                    ScenarioDialogueNode(
                        id = "WD-4",
                        keywords = listOf("erp", "batch", "reason", "reject"),
                        unlocksEvidenceId = "WE05",
                        requiresNodeId = "WD-1",
                        reply = "ERP rejects partial batch uploads if the reason code is missing."
                    )
                )
            )
        ),
        discovery = ScenarioDiscovery(
            hypotheses = listOf(
                ScenarioHypothesis(
                    id = "WH-1",
                    claim = "Queue wait between shift handover and ERP entry drives most variance delays.",
                    supportedByEvidenceIds = listOf("WE01", "WE06"),
                    limits = "Based on one traced batch.",
                    testIdea = "Time-stamp five consecutive night-shift handover sheets."
                )
            ),
            contextFactors = listOf(
                ScenarioContextFactor("Technical", "Dead-zone Wi-Fi in aisle four drops live sync.", "WE03"),
                ScenarioContextFactor("Regulatory", "Annual stock audit mandates dual-count sign-off.", "WE04")
            )
        ),
        process = ScenarioProcess(
            asIs = listOf(
                ScenarioProcessNode("P1", "Receiving Clerk", "Count pallets on paper sheet", listOf("P2")),
                ScenarioProcessNode("P2", "Dock Tray", "Hold sheets until morning handover", listOf("P3")),
                ScenarioProcessNode("P3", "Floor Supervisor", "Re-key counts into ERP", listOf("P4")),
                ScenarioProcessNode("P4", "Inventory Controller", "Approve variance batch", emptyList())
            ),
            toBe = listOf(
                ScenarioProcessNode("TB1", "Receiving Clerk", "Scan pallets offline on handheld", listOf("TB2")),
                ScenarioProcessNode("TB2", "Internal Auditor", "Trigger dual-count when > 500 units", listOf("TB3")),
                ScenarioProcessNode("TB3", "Inventory Controller", "Review reason-coded batch and post", emptyList())
            ),
            traceHighlight = ScenarioTraceHighlight(
                evidenceId = "WE06",
                title = "Batch #408 handover trace",
                waitingMinutes = 140,
                workMinutes = 18,
                sampleCaveat = "Single batch sample; validate across peak shifts."
            )
        ),
        requirements = listOf(
            ScenarioRequirement(
                id = "WR-1",
                type = "FR",
                priority = "Must",
                points = 3,
                ownerStakeholderId = "ST-2",
                title = "Offline scan queue with automatic sync on reconnect",
                acceptanceExample = "Scanner caches 50 bin counts offline and uploads once Wi-Fi returns.",
                sourceEvidenceIds = listOf("WE03"),
                isMandatorySafeguard = false
            ),
            ScenarioRequirement(
                id = "WR-2",
                type = "NFR",
                priority = "Must",
                points = 4,
                ownerStakeholderId = "ST-3",
                title = "Mandatory dual-count sign-off above 500 units",
                acceptanceExample = "ERP blocks adjustment posting until two distinct user IDs sign off.",
                sourceEvidenceIds = listOf("WE04"),
                isMandatorySafeguard = true
            ),
            ScenarioRequirement(
                id = "WR-3",
                type = "FR",
                priority = "Should",
                points = 3,
                ownerStakeholderId = "ST-4",
                title = "Reason-code validator before batch upload",
                acceptanceExample = "Missing reason code highlights offending bin row before submit.",
                sourceEvidenceIds = listOf("WE05"),
                isMandatorySafeguard = false
            ),
            ScenarioRequirement(
                id = "WR-4",
                type = "FR",
                priority = "Could",
                points = 4,
                ownerStakeholderId = "ST-1",
                title = "Automated Slack summary of daily shrink trends",
                acceptanceExample = "Posts top three aisles by variance every Friday.",
                sourceEvidenceIds = listOf("WE01"),
                isMandatorySafeguard = false
            )
        ),
        changeRequest = ScenarioChangeRequest(
            id = "WCR-9",
            title = "Skip dual-count sign-off during peak Mondays",
            trigger = "Supervisor wants morning trucks cleared 30 minutes sooner.",
            requestText = "Allow single-user variance overrides up to 2,000 units on Monday mornings.",
            fromRole = "Floor Supervisor",
            tradeOffSummary = "Faster truck release vs unverified shrinkage exposure.",
            affectedRequirementIds = listOf("WR-2"),
            controlEvidenceIds = listOf("WE04"),
            acceptablePaths = listOf(
                "Decline override bypass and keep dual-count active.",
                "Revise safely by pre-assigning a second verifier for Monday peak."
            ),
            unsafePatternDescription = "Single-user overrides above 500 units bypass WE04 audit controls.",
            unsafeKeywords = listOf("skip dual", "bypass", "single user override"),
            safeKeywords = listOf("pre-assign", "keep dual", "decline"),
            unaffectedNote = "Offline scanning (WR-1) continues unchanged."
        ),
        tests = listOf(
            ScenarioTestCase(
                id = "WT-PASS",
                requirementId = "WR-1",
                scenario = "Scan 20 bins offline then reconnect in loading bay",
                expected = "All 20 counts sync with zero duplicates.",
                actual = "20/20 synced cleanly in 4 seconds.",
                firstRun = "pass",
                severity = "normal"
            ),
            ScenarioTestCase(
                id = "WT-BLOCK",
                requirementId = "WR-2",
                scenario = "Submit 750-unit variance adjustment with only one signature",
                expected = "Posting is blocked until second verifier signs off.",
                actual = "First run posted adjustment with only one ID.",
                retestActual = "Batch mismatch halts posting and logs discrepancy ID until dual-count completes.",
                firstRun = "fail",
                severity = "blocking",
                defectGuidance = "Log defect, preserve original failure, and retest separately after fix."
            )
        ),
        outcome = ScenarioOutcome(
            pilotCondition = "One-aisle week-one pilot with pre-assigned Monday verifier.",
            limits = "Single depot sample; holiday peak not yet observed.",
            suggestedFollowUp = "Re-measure variance rate after 4 weeks across all aisles.",
            causationNote = "Shorter dock queue coincided with a quieter receiving week; avoid claiming sole causation."
        ),
        rubric = listOf(
            ScenarioRubricCheck("RC-1", "P1", "Elicitation", "Uncover hidden evidence from stakeholders", "Finds real constraints."),
            ScenarioRubricCheck("RC-2", "P1", "Elicitation", "Capture sourced notes and confirm understanding", "Avoids hearsay."),
            ScenarioRubricCheck("RC-3", "P2", "Analysis", "Separate queue waiting from active work time", "Targets true bottleneck."),
            ScenarioRubricCheck("RC-4", "P2", "Analysis", "Identify process handoff delays", "Surfaces rework."),
            ScenarioRubricCheck("RC-5", "P3", "Requirements", "Trace key control evidence to safeguard requirement", "Protects compliance."),
            ScenarioRubricCheck("RC-6", "P3", "Requirements", "Keep sprint scope within capacity and mandatory safeguards", "Delivers safely."),
            ScenarioRubricCheck("RC-7", "P4", "Delivery", "Escalate change request against authority and controls", "Prevents scope leaks."),
            ScenarioRubricCheck("RC-8", "P4", "Delivery", "Preserve blocking failure and verify separate retest", "Protects go-live quality.")
        )
    )

    private fun assertNoTravelStrings(text: String, context: String) {
        val lower = text.lowercase()
        val forbiddenSubstrings = listOf("booking", "payment", "harbour trail", "harbor trail", "travel", "guide")
        forbiddenSubstrings.forEach { term ->
            assertFalse("Unexpected travel term '$term' found in $context:\n$text", lower.contains(term))
        }
        val forbiddenTokenPatterns = listOf(Regex("\\bcr1\\b"), Regex("\\bt3\\b"), Regex("\\be10\\b"))
        forbiddenTokenPatterns.forEach { rx ->
            assertFalse("Unexpected travel token '${rx.pattern}' found in $context:\n$text", rx.containsMatchIn(lower))
        }
    }

    @Test
    fun liveProviderIsDisabledByDefaultAndDoesNotRun() = runBlocking {
        val defaultProvider = FirebaseAiOneShotScenarioProvider()
        assertFalse(defaultProvider.isLiveProviderEnabled)
        var threwDisabled = false
        try {
            defaultProvider.generateRawJson(
                ScenarioGenerationRequest("req_default", "Warehousing", "Intermediate")
            )
        } catch (e: ScenarioGenerationDisabledException) {
            threwDisabled = true
        }
        assertTrue(threwDisabled)

        val store = newStore()
        val generator = OneShotScenarioGenerator(store, defaultProvider)
        val result = generator.generateOnce("guest", "Warehousing", "Intermediate")
        assertTrue(result is OneShotGenerationResult.Failure)
        assertTrue(store.loadLedger("guest").isEmpty())
    }

    @Test
    fun endToEndWarehouseScenarioGeneratesPlaysDebriefsAndExportsWithZeroTravelTextAndZeroGameplayCalls() = runBlocking {
        val fixture = warehouseFixture()
        val json = ScenarioPackageValidator.serialize(fixture)
        val provider = CountingFakeProvider { _, _ -> json }
        val store = newStore()
        val generator = OneShotScenarioGenerator(store, provider)

        // 1. One-shot generation uses strictly 1 call and fictional-only input
        val genResult = generator.generateOnce(
            userKey = "guest",
            industry = "Warehousing",
            difficulty = "Intermediate",
            fictionalTopicHint = "Night-shift bin variances"
        )
        assertTrue(genResult is OneShotGenerationResult.Success)
        assertEquals(1, provider.callCount.get())
        val sent = provider.capturedRequests.single()
        assertEquals("Warehousing", sent.industry)
        assertEquals("Intermediate", sent.difficulty)
        assertFalse(sent.fictionalTopicHint.contains("@"))

        // Refuses to overwrite existing immutable snapshot
        val overwriteAttempt = generator.generateOnce("guest", "Warehousing", "Intermediate")
        assertTrue(overwriteAttempt is OneShotGenerationResult.Failure)
        assertEquals(2, provider.callCount.get()) // 2nd explicit request ran, but refused overwrite
        assertEquals(1, store.listUserScenarios("guest").size)

        // 2. Play offline through ALL 5 stages + debrief + export with ZERO extra AI calls
        val controller = ReusableScenarioController(store)
        assertTrue(controller.openScenario("guest", fixture.id))

        // Pilot evidence MUST be hidden before acceptance
        assertFalse(
            ReusableScenarioEngine.visibleEvidence(fixture, controller.state.value.progress)
                .any { it.isPilotReport }
        )

        // Stage 1: Discovery
        controller.updateProblemStatement("Night-shift bin variances delay dispatch and force manual ERP re-entry.")
        controller.selectMeasure("WM1")
        controller.updateProposedCause("Queue waiting at handover plus missing Wi-Fi drive delays.")
        controller.verifyStage1()
        assertTrue(controller.state.value.progress.stage1Verified)
        assertEquals(2, controller.state.value.progress.activeStage)

        // Stage 2: Interviews + notes + Power/Interest grid
        controller.askQuestion("ST-1", "When do pickers pause for variance?")
        controller.askQuestion("ST-3", "What is the dual-count audit policy?")
        // Prerequisite gating: ST-4 WD-4 requires WD-1 (already unlocked above)
        controller.askQuestion("ST-4", "Why does ERP reject the batch reason code?")
        controller.askQuestion("ST-4", "Just to confirm, ERP requires reason codes, right that?")
        controller.addNote("FACT", "Secret private learner reflection note", "Interview note", "WE04")
        controller.placeStakeholderOnGrid("ST-1", "Manage Closely")
        controller.placeStakeholderOnGrid("ST-2", "Keep Informed")
        controller.placeStakeholderOnGrid("ST-3", "Manage Closely")
        controller.placeStakeholderOnGrid("ST-4", "Manage Closely")
        controller.verifyStage2()
        assertTrue(controller.state.value.progress.stage2Verified)

        // Stage 3: Process + Trace
        controller.toggleDelayNode("P2")
        controller.inspectTrace()
        controller.confirmTraceDistinction(true)
        controller.verifyStage3()
        assertTrue(controller.state.value.progress.stage3Verified)

        // Stage 4: Requirements & control link within capacity (3 + 4 + 3 = 10 <= 10)
        controller.addControlLink("WE04", "WR-2")
        controller.toggleRequirement("WR-1")
        controller.toggleRequirement("WR-2")
        controller.toggleRequirement("WR-3")
        controller.updateCapacityJustification("Keeps WR-2 safeguard and core sync within 10 points.")
        controller.verifyStage4()
        assertTrue(controller.state.value.progress.stage4Verified)

        // Stage 5: Scope approval + Change Request WCR-9
        controller.approveScope("Inventory Controller approved pilot scope v1.")
        assertTrue(controller.state.value.progress.scopeApproved)

        // Unsafe attempt must be refused by Operations Director
        controller.inspectChangeEvidence("WE04")
        controller.setChangeRecommendation("ACCEPT_AS_IS")
        controller.updateChangeReasoning("Skip dual-count so trucks leave faster on Monday mornings.")
        controller.submitChangeDecision()
        assertFalse(controller.state.value.progress.changeResolved)
        assertTrue(controller.state.value.progress.changeSponsorOutcome.contains("Operations Director"))

        // Safe revised option accepted
        controller.setChangeRecommendation("SAFE_REVISE")
        controller.updateChangeReasoning("Keep dual-count active and pre-assign a second verifier for peak Mondays.")
        controller.submitChangeDecision()
        assertTrue(controller.state.value.progress.changeResolved)
        assertEquals(2, controller.state.value.progress.approvedScopeVersion)

        // UAT tests: WT-PASS passes, WT-BLOCK preserves first failure & requires separate retest
        controller.recordTestDecision("WT-PASS", "PASS", "All 20 counts synced cleanly.")
        controller.recordTestDecision("WT-BLOCK", "FAIL", "Single signature allowed adjustment posting.")
        controller.setBaAcceptanceRecommendation("REJECT", "Blocking defect WT-BLOCK remains open.")
        controller.signBusinessAcceptance("Attempting early acceptance.")
        assertFalse(controller.state.value.progress.businessAcceptanceSigned)

        controller.resolveBlockingDefectRetest(
            "WT-BLOCK",
            "Defect WT-BLOCK: single-ID adjustment posted without dual sign-off.",
            "Fix enforces two distinct user IDs before posting."
        )
        controller.setBaAcceptanceRecommendation("ACCEPT", "All tests verified after separate WT-BLOCK retest.")
        controller.signBusinessAcceptance("Inventory Controller accepted pilot build.")
        assertTrue(controller.state.value.progress.businessAcceptanceSigned)

        // Pilot report now visible + LTE/GTE comparison calculations
        assertTrue(
            ReusableScenarioEngine.visibleEvidence(fixture, controller.state.value.progress)
                .any { it.isPilotReport }
        )
        controller.submitPilotCalculation("WM1 dropped 9.0% to 3.0%, WM2 fell to 50 min/day, WM3 rose to 96.0%.")
        val comparisons = ReusableScenarioEngine.computeMetricComparisons(fixture)
        assertEquals(3, comparisons.size)
        assertTrue(comparisons.all { it.targetMet })

        // Debrief & privacy-safe export
        controller.openDebrief()
        val exportDefault = ReusableScenarioEngine.buildPortfolioSummary(
            pkg = fixture,
            p = controller.state.value.progress,
            includePrivateNotes = false
        )
        assertTrue(exportDefault.contains(ReusableScenarioEngine.PORTFOLIO_LABEL.uppercase()))
        assertTrue(exportDefault.contains("Warehouse Stock Reconciliation"))
        assertTrue(exportDefault.contains("WCR-9"))
        assertTrue(exportDefault.contains("WT-BLOCK"))
        assertTrue(exportDefault.contains("Inventory Controller"))
        assertTrue(exportDefault.contains("Operations Director"))
        assertTrue(exportDefault.contains("Targets met: 3 of 3"))
        assertFalse("Private notes must be excluded by default", exportDefault.contains("Secret private learner reflection note"))
        assertNoTravelStrings(exportDefault, "default portfolio export")

        val rubric = ReusableScenarioEngine.evaluateRubric(fixture, controller.state.value.progress)
        assertEquals(8, rubric.size)
        assertTrue(rubric.all { it.isAssessed })
        rubric.forEach { r ->
            assertNoTravelStrings("${r.checkId} ${r.pillarName} ${r.criterion} ${r.evidenceNote} ${r.realBaRoleMeaning}", "rubric ${r.checkId}")
        }

        // Offline reopening reuses saved snapshot & progress with ZERO provider calls
        val reopenController = ReusableScenarioController(store)
        assertTrue(reopenController.openScenario("guest", fixture.id))
        assertEquals(6, reopenController.state.value.progress.activeStage)
        assertTrue(reopenController.state.value.progress.businessAcceptanceSigned)
        assertEquals(2, provider.callCount.get()) // Still exactly the 2 explicit generation calls; 0 during play/debrief/export/reopen!
    }

    @Test
    fun rapidConcurrentTapsAllowOnlyOneProviderCall() = runBlocking {
        val provider = CountingFakeProvider { _, _ ->
            delay(200)
            ScenarioPackageValidator.serialize(warehouseFixture("concurrent-case-01"))
        }
        val store = newStore()
        val generator = OneShotScenarioGenerator(store, provider)

        val results = (1..5).map {
            async { generator.generateOnce("guest", "Warehousing", "Beginner") }
        }.awaitAll()

        assertEquals(1, provider.callCount.get())
        assertEquals(1, results.count { it is OneShotGenerationResult.Success })
        assertEquals(4, results.count { it is OneShotGenerationResult.Failure && it.wasDuplicateOrBlocked })
    }

    @Test
    fun validationRejectionsNeverSavePartialSnapshotsOrRetry() = runBlocking {
        val invalidCases = listOf(
            "malformed json" to "{not valid json",
            "wrong schema" to ScenarioPackageValidator.serialize(warehouseFixture("bad-ver")).replace("\"schemaVersion\":1", "\"schemaVersion\":99"),
            "unsafe script" to ScenarioPackageValidator.serialize(warehouseFixture("xss-case")).replace("Northdock", "<script>alert(1)</script>"),
            "oversized" to ("x".repeat(ScenarioPackageValidator.MAX_JSON_BYTES + 100)),
            "over capacity" to ScenarioPackageValidator.serialize(
                warehouseFixture("over-cap").copy(
                    delivery = warehouseFixture("over-cap").delivery.copy(capacityPoints = 2)
                )
            ),
            "missing blocking retest" to ScenarioPackageValidator.serialize(
                warehouseFixture("no-retest").copy(
                    tests = warehouseFixture("no-retest").tests.map {
                        if (it.id == "WT-BLOCK") it.copy(retestActual = null) else it
                    }
                )
            ),
            "unreachable stage 2 evidence" to ScenarioPackageValidator.serialize(
                warehouseFixture("orphan-ev").let { pkg ->
                    pkg.copy(evidence = pkg.evidence + ScenarioEvidence("WE88", 2, "Hidden", "Unreachable item."))
                }
            ),
            "cyclic dialogue" to ScenarioPackageValidator.serialize(
                warehouseFixture("cycle-case").let { pkg ->
                    pkg.copy(
                        stakeholders = pkg.stakeholders.mapIndexed { i, st ->
                            if (i == 0) st.copy(dialogue = st.dialogue.map { it.copy(requiresNodeId = "WD-4") }) else st
                        }
                    )
                }
            )
        )

        invalidCases.forEach { (label, payload) ->
            val store = newStore()
            val provider = CountingFakeProvider { _, _ -> payload }
            val generator = OneShotScenarioGenerator(store, provider)
            val result = generator.generateOnce("guest", "Warehousing", "Intermediate")
            assertTrue("Expected failure for $label", result is OneShotGenerationResult.Failure)
            assertEquals("Expected zero repair/retry calls for $label", 1, provider.callCount.get())
            assertTrue("No partial snapshot allowed for $label", store.listUserScenarios("guest").isEmpty())
            assertEquals(
                GenerationRequestStatus.FAILED,
                store.loadLedger("guest").single().statusEnum()
            )
        }
    }

    @Test
    fun timeoutRateLimitAndUnavailableErrorsFailCleanlyWithZeroRetries() = runBlocking {
        val failures = listOf(
            "timeout" to RuntimeException("DEADLINE_EXCEEDED: request timeout"),
            "rate limit" to RuntimeException("HTTP 429 RESOURCE_EXHAUSTED quota exceeded"),
            "unavailable" to RuntimeException("503 service unavailable"),
            "app check" to RuntimeException("403 App Check token rejected")
        )
        failures.forEach { (label, err) ->
            val store = newStore()
            val provider = CountingFakeProvider { _, _ -> throw err }
            val generator = OneShotScenarioGenerator(store, provider)
            val result = generator.generateOnce("guest", "Logistics", "Intermediate")
            assertTrue("Expected failure for $label", result is OneShotGenerationResult.Failure)
            assertEquals("Zero automatic retries allowed for $label", 1, provider.callCount.get())
            assertTrue(store.listUserScenarios("guest").isEmpty())
            val rec = store.loadLedger("guest").single()
            assertEquals(GenerationRequestStatus.FAILED, rec.statusEnum())
            assertNotNull(rec.failureReason)
        }
    }

    @Test
    fun restartWithPendingRequestReconcilesAsUncertainAndDoesNotAutoRetry() = runBlocking {
        val store = newStore()
        // Simulate process killed right after persisting PENDING
        store.recordPendingRequest(
            GenerationRequestRecord(
                requestId = "req_interrupted_01",
                userKey = "guest",
                industry = "Warehousing",
                difficulty = "Intermediate",
                status = GenerationRequestStatus.PENDING.name,
                createdAtMillis = 1000L
            )
        )

        val provider = CountingFakeProvider { _, _ ->
            ScenarioPackageValidator.serialize(warehouseFixture("fresh-after-restart"))
        }
        val generator = OneShotScenarioGenerator(store, provider)

        // First call detects leftover PENDING, converts it to UNCERTAIN_INTERRUPTED, does NOT call provider
        val first = generator.generateOnce("guest", "Warehousing", "Intermediate")
        assertTrue(first is OneShotGenerationResult.Failure)
        assertTrue((first as OneShotGenerationResult.Failure).wasDuplicateOrBlocked)
        assertEquals(0, provider.callCount.get())
        assertEquals(
            GenerationRequestStatus.UNCERTAIN_INTERRUPTED,
            store.loadLedger("guest").single { it.requestId == "req_interrupted_01" }.statusEnum()
        )

        // Explicit NEW tap after seeing notice succeeds with exactly 1 call
        val second = generator.generateOnce("guest", "Warehousing", "Intermediate")
        assertTrue(second is OneShotGenerationResult.Success)
        assertEquals(1, provider.callCount.get())
    }

    @Test
    fun accountSwitchingIsolatesProgressPerOwnerAndScenarioId() {
        val store = newStore()
        val pkg = warehouseFixture("shared-snapshot-01")
        assertTrue(
            store.saveImmutableSnapshot(
                pkg,
                com.example.data.model.GeneratedScenarioMeta(
                    scenarioId = pkg.id,
                    requestId = "req_shared",
                    title = pkg.title,
                    companyName = pkg.company.name,
                    industry = pkg.industry,
                    difficulty = pkg.difficulty,
                    ownerUserKey = "guest",
                    createdAtMillis = 1L,
                    modelUsed = "fake"
                )
            )
        )

        val guestCtrl = ReusableScenarioController(store)
        assertTrue(guestCtrl.openScenario("guest", pkg.id))
        guestCtrl.updateProblemStatement("Guest problem statement saved locally.")

        val googleCtrl = ReusableScenarioController(store)
        assertTrue(googleCtrl.openScenario("google_uid_abc", pkg.id))
        assertEquals("", googleCtrl.state.value.progress.problemStatement)
        googleCtrl.updateProblemStatement("Google user independent problem statement.")

        // Re-check guest progress untouched
        val guestCheck = ReusableScenarioController(store)
        assertTrue(guestCheck.openScenario("guest", pkg.id))
        assertEquals("Guest problem statement saved locally.", guestCheck.state.value.progress.problemStatement)

        // Re-check Google progress untouched
        val googleCheck = ReusableScenarioController(store)
        assertTrue(googleCheck.openScenario("google_uid_abc", pkg.id))
        assertEquals("Google user independent problem statement.", googleCheck.state.value.progress.problemStatement)
    }

    @Test
    fun existingOfflineTravelCaseRemainsIntactWithZeroAiCalls() {
        val assetFile = File("src/main/assets/cases/travel_booking_v1.json")
        assertTrue("travel_booking_v1.json must exist", assetFile.exists())
        val loaded = TravelCaseValidator.parseAndValidate(assetFile.readText(Charsets.UTF_8))
        assertTrue(loaded is TravelCaseLoadResult.Valid)
    }

    @Test
    fun diagnosticsCounterTracksSuccessDoubleTapsFailureAndRestartWithoutLeakingData() = runBlocking {
        val dir = tempFolder.newFolder("diag_test_${System.nanoTime()}")
        val store = ScenarioGenerationStore(dir)
        val secretTopic = "CONFIDENTIAL_TOPIC_MARKER_987"
        val secretEmail = "private.person@example.org"

        // 1. Success + concurrent double tap -> counter must stay strictly 1
        val successProvider = CountingFakeProvider { _, _ ->
            delay(180)
            ScenarioPackageValidator.serialize(warehouseFixture("diag-case-01"))
        }
        val gen1 = OneShotScenarioGenerator(store, successProvider)
        val concurrent = (1..4).map {
            async { gen1.generateOnce(secretEmail, "Warehousing", "Intermediate", secretTopic) }
        }.awaitAll()
        assertEquals(1, concurrent.count { it is OneShotGenerationResult.Success })
        assertEquals(3, concurrent.count { it is OneShotGenerationResult.Failure && it.wasDuplicateOrBlocked })
        assertEquals(1, successProvider.callCount.get())
        assertEquals(1, gen1.sessionCallCount())
        val afterSuccess = gen1.refreshDiagnostics(secretEmail)
        assertEquals(1, afterSuccess.persistedProviderCalls)
        assertEquals("SUCCEEDED", afterSuccess.lastStatus)
        assertEquals("success", afterSuccess.lastResultCategory)
        assertNotNull(afterSuccess.lastRequestId)

        // 2. Failure (rate limit) -> increments actual provider calls to 2, zero retries
        val failProvider = CountingFakeProvider { _, _ ->
            throw RuntimeException("HTTP 429 RESOURCE_EXHAUSTED secret=$secretTopic")
        }
        val gen2 = OneShotScenarioGenerator(store, failProvider)
        val failed = gen2.generateOnce(secretEmail, "Warehousing", "Intermediate", secretTopic)
        assertTrue(failed is OneShotGenerationResult.Failure)
        assertEquals(1, failProvider.callCount.get())
        val afterFail = gen2.refreshDiagnostics(secretEmail)
        assertEquals(1, afterFail.sessionProviderCalls)
        assertEquals(2, afterFail.persistedProviderCalls)
        assertEquals("FAILED", afterFail.lastStatus)
        assertEquals("rate_limit", afterFail.lastResultCategory)

        // 3. Simulated process restart with leftover PENDING -> reconciles without calling provider
        store.recordPendingRequest(
            GenerationRequestRecord(
                requestId = "req_restart_diag",
                userKey = secretEmail,
                industry = "Warehousing",
                difficulty = "Intermediate",
                status = GenerationRequestStatus.PENDING.name,
                createdAtMillis = 2000L
            )
        )
        val restartProvider = CountingFakeProvider { _, _ ->
            ScenarioPackageValidator.serialize(warehouseFixture("should-not-run"))
        }
        val genAfterRestart = OneShotScenarioGenerator(store, restartProvider)
        val interrupted = store.reconcileInterruptedRequests(secretEmail)
        assertNotNull(interrupted)
        val afterRestart = genAfterRestart.refreshDiagnostics(secretEmail)
        assertEquals(0, restartProvider.callCount.get())
        assertEquals(0, afterRestart.sessionProviderCalls)
        assertEquals(2, afterRestart.persistedProviderCalls)
        assertEquals("UNCERTAIN_INTERRUPTED", afterRestart.lastStatus)
        assertEquals("interrupted_no_retry", afterRestart.lastResultCategory)

        // 4. Verify diagnostics JSON file contains ZERO prompts, topic hints, emails, or raw errors
        val diagFiles = File(dir, "diagnostics").listFiles().orEmpty()
        assertEquals(1, diagFiles.size)
        val rawDiag = diagFiles.single().readText(Charsets.UTF_8)
        assertFalse(rawDiag.contains(secretTopic))
        assertFalse(rawDiag.contains(secretEmail))
        assertFalse(rawDiag.contains("Northdock"))
    }
}

