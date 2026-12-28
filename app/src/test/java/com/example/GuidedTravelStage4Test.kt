package com.example

import com.example.data.local.GuidedTravelCaseStorage
import com.example.data.model.DeliveryApproachChoice
import com.example.data.model.EvidenceEntryType
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.GuidedTravelStage3Engine
import com.example.data.model.GuidedTravelStage4Engine
import com.example.data.model.KanoCategory
import com.example.data.model.MoscowPriority
import com.example.data.model.PaymentCaptureRule
import com.example.data.model.PowerInterestQuadrant
import com.example.data.model.RequirementClassification
import com.example.data.model.RequirementModelType
import com.example.data.model.SupplierLockAssumption
import com.example.data.model.TraceInterpretationChoice
import com.example.data.model.TraceSampleChoice
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelProcessModelChoice
import com.example.data.model.ValueEffortQuadrant
import com.example.viewmodel.GuidedTravelCaseController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GuidedTravelStage4Test {

    private fun loadRealJson(): String {
        val file = listOf(
            File("src/main/assets/cases/travel_booking_v1.json"),
            File("app/src/main/assets/cases/travel_booking_v1.json")
        ).first { it.exists() }
        return file.readText(Charsets.UTF_8)
    }

    private fun loadRealCase(): TravelCasePackage =
        (TravelCaseValidator.parseAndValidate(loadRealJson()) as TravelCaseLoadResult.Valid).travelCase

    private fun createController(
        dir: File,
        userKey: String = "s4_user",
        onAwardXp: (Int) -> Unit = {}
    ): GuidedTravelCaseController = GuidedTravelCaseController(
        storage = GuidedTravelCaseStorage(dir),
        caseLoader = { TravelCaseValidator.parseAndValidate(loadRealJson()) },
        initialUserKey = userKey,
        onAwardXp = onAwardXp
    )

    private fun completeThroughStage3(c: GuidedTravelCaseController, pkg: TravelCasePackage) {
        // Stage 1
        c.updateProblemStatement("Customers abandon booking at payment while availability stays pending.")
        c.updateAffectedUsers("Customers and support reps")
        c.selectMeasure("M1")
        c.updateProposedCause("Unclear pending status during manual checks may drive abandonment.")
        c.updateInterviewPlan("Interview all four stakeholders to verify constraints and delays.")
        c.updateRootCauseEntry("why_0", "Customers cannot tell if booking is active.")
        c.updateRootCauseEntry("why_1", "Manual email checks run after payment.")
        GuidedTravelDialogueEngine.buildPestleItems(pkg).forEach { c.assignPestleCategory(it.id, it.expectedCategory) }
        c.updateSupportingEvidenceIdea("Follow-up calls noting confusion on spinner.")
        c.updateChallengingEvidenceIdea("Majority of exits caused by card declines.")
        c.verifyStage1Discovery()

        // Stage 2
        c.askStakeholderQuestion("S1", "What happens to the customer during the booking payment wait?")
        c.askStakeholderQuestion("S2", "When may we capture payment funds?")
        c.askStakeholderQuestion("S3", "What can the legacy supplier API lock in real time?")
        c.askStakeholderQuestion("S4", "How much manual email work does Support handle?")
        c.addEvidenceNote(EvidenceEntryType.FACT, "Spinner waits for suppliers.", "Asha Patel", "Wait?", "E03")
        c.addEvidenceNote(EvidenceEntryType.FACT, "API cannot lock.", "Leo Brooks", "Lock?", "E05")
        c.updateStakeholderSummary("S1", "Customers drop when pending status is unclear.")
        c.updateStakeholderSummary("S2", "No capture before both allocations are confirmed.")
        c.updateStakeholderSummary("S3", "Legacy API cannot lock; use desk register.")
        c.updateStakeholderSummary("S4", "Retyping emails consumes support hours.")
        c.placeStakeholderOnGrid("S1", PowerInterestQuadrant.MANAGE_CLOSELY)
        c.placeStakeholderOnGrid("S2", PowerInterestQuadrant.KEEP_SATISFIED)
        c.placeStakeholderOnGrid("S3", PowerInterestQuadrant.MANAGE_CLOSELY)
        c.placeStakeholderOnGrid("S4", PowerInterestQuadrant.KEEP_INFORMED)
        c.verifyStage2Interviews()

        // Stage 3
        c.setActiveStage(3)
        c.updateProcessInvestigationPlan("Walk bookings from payment page through Support and Suppliers.")
        c.selectProcessModel(TravelProcessModelChoice.SWIMLANE.name)
        c.updateProcessModelJustification("Clearly shows handoff owners and waiting queues.")
        val targetOrder = listOf("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8")
        targetOrder.forEachIndexed { targetIdx, id ->
            val currentIdx = c.state.value.progress.asIsSteps.indexOfFirst { it.id == id }
            if (currentIdx >= 0 && currentIdx != targetIdx) c.moveAsIsStep(currentIdx, targetIdx)
        }
        mapOf(
            "A1" to "Customer",
            "A2" to "Booking system",
            "A3" to "Support",
            "A4" to "Suppliers",
            "A5" to "Support",
            "A6" to "Reservations desk",
            "A7" to "Booking system",
            "A8" to "Support"
        ).forEach { (id, owner) -> c.updateAsIsStepOwner(id, owner) }
        c.toggleAsIsStepDelay("A4")
        c.toggleAsIsStepDuplicate("A3")
        c.updateAsIsStepMissingPath("A2", "No clear pending status or after-hours update time.")
        c.inspectBookingTrace()
        c.selectWaitingVsWorkAnswer(TraceInterpretationChoice.WAITING_NOT_WORK)
        c.selectTraceSampleAnswer(TraceSampleChoice.SINGLE_EXAMPLE_ONLY)
        c.copyAsIsToToBe()
        c.setHandlesSupplierDelay(true)
        c.setHandlesMissingAllocation(true)
        c.setHandlesPaymentFailure(true)
        c.setPaymentCaptureRule(PaymentCaptureRule.CAPTURE_AFTER_BOTH_ALLOCATED)
        c.setSupplierLockAssumption(SupplierLockAssumption.SERIALISED_DESK_REGISTER)
        c.selectBusinessOption("O2")
        c.updateProposedMinutesSaved("3")
        c.updateBusinessCaseAssumptions("Daily volume remains around 48 checks with same supplier hours.")
        c.updateBusinessCaseTestPlan("Compare pending status and prefill across comparable days.")
        c.verifyStage3Process()
    }

    private fun completeAllRawStatements(c: GuidedTravelCaseController) {
        (0..2).forEach { idx ->
            c.updateStatementAttempt(idx) {
                it.copy(
                    classification = when (idx) {
                        0 -> RequirementClassification.NON_FUNCTIONAL.name
                        1 -> RequirementClassification.BUSINESS_RULE.name
                        else -> RequirementClassification.SOLUTION_OUT_OF_SCOPE.name
                    },
                    ambiguityIdentified = "Defines measurable threshold and boundary clearly",
                    ownerId = if (idx == 1) "S2" else "S3",
                    citedEvidenceIds = listOf(if (idx == 1) "E04" else "E05"),
                    measurableRequirement = "Booking status shows within 2 seconds for 95% of 50 users.",
                    normalCase = "Both resources allocated and payment succeeds once.",
                    exceptionCase = "Guide unconfirmed keeps booking pending without capture."
                )
            }
        }
    }

    @Test
    fun phase2SaveCompatibility_loadsLegacyJsonWithoutResettingProgressOrXp() {
        val dir = Files.createTempDirectory("p2_legacy_save").toFile()
        try {
            val legacyPhase2Json = """
                {
                  "schemaVersion": 1,
                  "userKey": "legacy_guest",
                  "caseId": "travel-booking-01",
                  "activeStage": 2,
                  "problemStatement": "Saved Phase 2 problem statement",
                  "stage1Verified": true,
                  "stage2Verified": true,
                  "unlockedEvidenceIds": ["E03", "E04", "E05", "E06"],
                  "notesAndEvidence": [
                    {
                      "id": "ev_legacy_1",
                      "projectId": "travel-booking-01",
                      "entryType": "FACT",
                      "text": "Legacy saved fact",
                      "source": "Finance Manager",
                      "questionAsked": "When may we charge?",
                      "evidenceId": "E04",
                      "createdAtMillis": 1700000000000
                    }
                  ],
                  "awardedMilestoneIds": ["travel_s1_discovery", "travel_s2_interviews"]
                }
            """.trimIndent()
            File(dir, "legacy_guest_travel-booking-01.json").writeText(legacyPhase2Json, Charsets.UTF_8)

            var extraXp = 0
            val c = createController(dir, userKey = "legacy_guest", onAwardXp = { extraXp += it })
            val restored = c.state.value.progress
            assertTrue(restored.stage1Verified)
            assertTrue(restored.stage2Verified)
            assertFalse(restored.stage3Verified)
            assertFalse(restored.stage4Verified)
            assertEquals("Saved Phase 2 problem statement", restored.problemStatement)
            assertEquals(1, restored.notesAndEvidence.size)
            assertEquals(listOf("travel_s1_discovery", "travel_s2_interviews"), restored.awardedMilestoneIds)
            assertEquals(3, c.state.value.nextTask?.targetStage)

            // Re-verifying Stage 1 and Stage 2 awards ZERO duplicate XP
            c.verifyStage2Interviews()
            assertEquals(0, extraXp)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stage4_capacityCalculatorAndUnsafeScopeProtection() {
        val pkg = loadRealCase()

        // R1–R4 total 8 pts (exact fit)
        val r1to4 = GuidedTravelStage4Engine.calculateCapacity(pkg, listOf("R1", "R2", "R3", "R4"))
        assertEquals(8, r1to4.selectedPoints)
        assertEquals(8, r1to4.capacityLimit)
        assertFalse(r1to4.isOverCapacity)
        assertTrue(r1to4.missingMustSafeguards.isEmpty())

        // Adding R5 gives 10 > 8 (over capacity, nothing silently removed!)
        val r1to5 = GuidedTravelStage4Engine.calculateCapacity(pkg, listOf("R1", "R2", "R3", "R4", "R5"))
        assertEquals(10, r1to5.selectedPoints)
        assertTrue(r1to5.isOverCapacity)
        assertTrue(r1to5.statusLabel.contains("Over capacity"))

        // Dropping R3 or R4 is flagged unsafe
        val missingR3 = GuidedTravelStage4Engine.calculateCapacity(pkg, listOf("R1", "R2", "R4"))
        assertTrue(missingR3.missingMustSafeguards.any { it.contains("R3") })
        assertTrue(missingR3.statusLabel.contains("Unsafe scope"))

        val missingR4 = GuidedTravelStage4Engine.calculateCapacity(pkg, listOf("R1", "R2", "R3"))
        assertTrue(missingR4.missingMustSafeguards.any { it.contains("R4") })
    }

    @Test
    fun stage4_adaptiveDeliveryNeverAutoSwitchesAndRevisionFlagsOnlyAffectedItems() {
        val dir = Files.createTempDirectory("s4_delivery_rev").toFile()
        try {
            val pkg = loadRealCase()
            val c = createController(dir)
            completeThroughStage3(c, pkg)

            // Selecting AGILE stays AGILE (never silently forced to HYBRID)
            c.setDeliveryApproach(DeliveryApproachChoice.AGILE)
            assertEquals(DeliveryApproachChoice.AGILE.name, c.state.value.progress.deliveryApproach)
            val agilePlan = GuidedTravelStage4Engine.buildAdaptedGovernance(DeliveryApproachChoice.AGILE, c.state.value.progress)
            assertTrue(agilePlan.coexistenceNote.contains("stays Agile"))

            // Changing to HYBRID preserves AGILE in decisionHistory and flags only delivery items
            c.setDeliveryApproach(DeliveryApproachChoice.HYBRID)
            assertEquals(DeliveryApproachChoice.HYBRID.name, c.state.value.progress.deliveryApproach)
            assertTrue(c.state.value.progress.decisionHistory.any {
                it.area == "Delivery approach" && it.previousValue == "AGILE" && it.newValue == "HYBRID"
            })
            assertTrue(c.state.value.progress.affectedReviewFlags.contains("Governance documents"))
            assertTrue(c.state.value.progress.affectedReviewFlags.contains("Approval sequence"))
            assertFalse(c.state.value.progress.affectedReviewFlags.contains("To-Be process payment step"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stage4_paymentSafeguardTraceabilityRequiredAndNoWorkedExampleLeak() {
        val dir = Files.createTempDirectory("s4_safeguard").toFile()
        try {
            val pkg = loadRealCase()
            val c = createController(dir)
            completeThroughStage3(c, pkg)

            // Neutral catalog does not leak priority/AC strings
            val neutral = GuidedTravelStage4Engine.neutralRequirementCatalog(pkg)
            assertEquals(7, neutral.size)

            completeAllRawStatements(c)
            // Worked example is hidden until explicitly requested
            assertFalse(c.state.value.progress.statementAttempts["0"]?.workedExampleShown == true)
            assertFalse(c.state.value.progress.stage4Assisted)

            c.selectRequirementModel(RequirementModelType.USER_STORY_GWT)
            c.updateRequirementModelJustification("Given/When/Then clarifies normal and exception payment rules.")
            c.updateBuiltRequirementModelText("Given guide is unconfirmed, when capture runs, then block capture.")

            // Only E03->R1 link (missing E04->R3 payment safeguard!)
            c.addTraceabilityLink("E03", "R1", "Show Pending status with update time", "Verify spinner replaced with pending message")
            c.addTraceabilityLink("E06", "R2", "Prefill date and guide details", "Check both emails contain trip details")
            listOf("R1", "R2", "R3", "R4").forEach { c.setMoscowChoice(it, MoscowPriority.MUST) }
            c.setValueEffortChoice("R6", ValueEffortQuadrant.FILL_IN)
            c.setKanoChoice("R4", KanoCategory.MUST_BE)
            listOf("R1", "R2", "R3", "R4").forEach { c.toggleSprintRequirement(it) }
            c.updateCapacityJustification("R5 waits until next sprint to keep scope at 8 points.")
            c.setDeliveryApproach(DeliveryApproachChoice.HYBRID)
            c.updateDeliveryApproachJustification("Finance and supplier checks stay formal while status messaging iterates.")

            c.verifyStage4Requirements()
            assertFalse("Stage 4 must block without E04 -> R3 payment safeguard", c.state.value.progress.stage4Verified)

            // Add learner-written E04 -> R3 safeguard check
            c.addTraceabilityLink(
                "E04",
                "R3",
                "Do not capture funds while guide is unconfirmed",
                "Block capture when vehicle is allocated and guide is pending"
            )
            c.verifyStage4Requirements()
            assertTrue(c.state.value.progress.stage4Verified)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stage4_fullCompletionOpensReviewScreenWithoutDeliveryAndAwardsXpOnceAcrossRestartAndIsolation() {
        val dir = Files.createTempDirectory("s4_review_xp").toFile()
        try {
            val pkg = loadRealCase()
            var totalXp = 0
            val c = createController(dir, userKey = "google_uid_p3", onAwardXp = { totalXp += it })
            completeThroughStage3(c, pkg)
            assertEquals(115, totalXp) // 30 + 40 + 45

            completeAllRawStatements(c)
            c.selectRequirementModel(RequirementModelType.DECISION_TABLE)
            c.updateRequirementModelJustification("Shows combinations of vehicle, guide, and payment capture.")
            c.updateBuiltRequirementModelText("Vehicle=Yes Guide=No => Block capture and keep Pending.")
            c.addTraceabilityLink("E04", "R3", "Block capture until both allocated", "Test blocks capture when guide is missing")
            c.addTraceabilityLink("E03", "R1", "Show Pending status", "Verify pending message shown")
            listOf("R1", "R2", "R3", "R4").forEach { c.setMoscowChoice(it, MoscowPriority.MUST) }
            c.setValueEffortChoice("R6", ValueEffortQuadrant.FILL_IN)
            c.setKanoChoice("R4", KanoCategory.MUST_BE)
            listOf("R1", "R2", "R3", "R4").forEach { c.toggleSprintRequirement(it) }
            c.updateCapacityJustification("Defer R5 (2 pts) to stay safely inside the 8-point limit.")
            c.setDeliveryApproach(DeliveryApproachChoice.HYBRID)
            c.updateDeliveryApproachJustification("Keep formal Finance and supplier gates while iterating workflow UI.")

            c.verifyStage4Requirements()
            assertTrue(c.state.value.progress.stage4Verified)
            assertEquals(5, c.state.value.progress.activeStage) // Review Screen, NOT delivery!
            assertEquals(5, c.state.value.nextTask?.targetStage)
            assertEquals("Phase 3 Complete · Review Ready", c.state.value.nextTask?.stageLabel)
            assertEquals(170, totalXp) // 30 + 40 + 45 + 55

            // E10 still strictly hidden!
            val visibleIds = TravelCaseValidator.visibleEvidenceForPhase3(pkg, c.state.value.progress.bookingTraceInspected).map { it.id }
            assertFalse(visibleIds.contains("E10"))

            // Retry does NOT award duplicate XP
            c.verifyStage4Requirements()
            assertEquals(170, totalXp)

            // Restart restores Review Screen and nextTask without awarding XP again
            val restarted = createController(dir, userKey = "google_uid_p3", onAwardXp = { totalXp += it })
            assertEquals(5, restarted.state.value.progress.activeStage)
            assertTrue(restarted.state.value.progress.stage4Verified)
            assertEquals(5, restarted.state.value.nextTask?.targetStage)
            restarted.verifyStage4Requirements()
            assertEquals(170, totalXp)

            // Switching to Guest is strictly isolated
            restarted.switchUser("guest")
            assertFalse(restarted.state.value.progress.stage1Verified)
            assertFalse(restarted.state.value.progress.stage3Verified)
            assertFalse(restarted.state.value.progress.stage4Verified)
            assertEquals(1, restarted.state.value.progress.activeStage)
        } finally {
            dir.deleteRecursively()
        }
    }
}
