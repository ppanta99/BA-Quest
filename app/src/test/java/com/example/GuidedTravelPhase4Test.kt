package com.example

import com.example.data.local.GuidedTravelCaseStorage
import com.example.data.model.DeliveryApproachChoice
import com.example.data.model.EvidenceEntryType
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.GuidedTravelPhase4Engine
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
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelChangeRecommendation
import com.example.data.model.TravelKanbanColumn
import com.example.data.model.TravelSponsorDecision
import com.example.data.model.TravelUatDecision
import com.example.data.model.ValueEffortQuadrant
import com.example.viewmodel.GuidedTravelCaseController
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GuidedTravelPhase4Test {

    private fun loadValidPackage(): TravelCasePackage {
        val file = File("src/main/assets/cases/travel_booking_v1.json")
        val raw = file.readText(Charsets.UTF_8)
        return (TravelCaseValidator.parseAndValidate(raw) as TravelCaseLoadResult.Valid).travelCase
    }

    private fun withTempDir(block: (File) -> Unit) {
        val dir = kotlin.io.path.createTempDirectory(prefix = "baquest_p4_test_").toFile()
        try {
            block(dir)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun createVerifiedStage4Controller(
        dir: File,
        userKey: String = "guest",
        approach: DeliveryApproachChoice = DeliveryApproachChoice.AGILE,
        onXp: (Int) -> Unit = {}
    ): GuidedTravelCaseController {
        val pkg = loadValidPackage()
        val storage = GuidedTravelCaseStorage(dir)
        val c = GuidedTravelCaseController(
            storage = storage,
            caseLoader = { TravelCaseLoadResult.Valid(pkg) },
            initialUserKey = userKey,
            onAwardXp = onXp
        )
        // Stage 1
        c.updateProblemStatement("Customers abandon booking payments while waiting for manual supplier checks.")
        c.updateAffectedUsers("Travellers, support staff, operations")
        c.selectMeasure("M1")
        c.updateProposedCause("Unclear spinner status increases abandonment during supplier waits.")
        c.updateInterviewPlan("Ask Asha, Maya, Leo and Ruth about waits and payment rules.")
        c.updateRootCauseEntry("0", "No status message shown")
        c.updateRootCauseEntry("1", "Manual email confirmations")
        GuidedTravelDialogueEngine.buildPestleItems(pkg).forEach { c.assignPestleCategory(it.id, it.expectedCategory) }
        c.updateSupportingEvidenceIdea("Exit count while pending")
        c.updateChallengingEvidenceIdea("Declined card ratio data")
        c.verifyStage1Discovery()

        // Stage 2
        c.askStakeholderQuestion("S1", "What happens while customers wait for availability?")
        c.askStakeholderQuestion("S2", "When may we capture payment funds?")
        c.askStakeholderQuestion("S3", "Can the supplier API lock a vehicle and guide?")
        c.askStakeholderQuestion("S4", "Which part of the manual email check takes effort?")
        c.addEvidenceNote(EvidenceEntryType.FACT, "Must not capture before allocation", "Finance Manager", "When capture?")
        c.addEvidenceNote(EvidenceEntryType.FACT, "Legacy API cannot lock in real time", "Lead Developer", "Can API lock?")
        pkg.stakeholders.forEach { s ->
            c.updateStakeholderSummary(s.id, "Summarised key facts and constraints from ${s.name}.")
            c.placeStakeholderOnGrid(s.id, PowerInterestQuadrant.expectedFor(s))
        }
        c.verifyStage2Interviews()

        // Stage 3
        c.setActiveStage(3)
        c.updateProcessInvestigationPlan("Trace each handoff across Support, Suppliers and Reservations desk.")
        c.selectProcessModel("SWIMLANE")
        c.updateProcessModelJustification("Swimlanes show ownership clearly and where delays form.")
        // Reorder scrambled As-Is steps into correct sequence (A1 -> A2 -> A3 -> A4 -> A5 -> A6 -> A7 -> A8)
        listOf("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8").forEachIndexed { targetIdx, id ->
            val currentIdx = c.state.value.progress.asIsSteps.indexOfFirst { it.id == id }
            if (currentIdx >= 0 && currentIdx != targetIdx) {
                c.moveAsIsStep(currentIdx, targetIdx)
            }
        }
        c.state.value.progress.asIsSteps.forEach { step ->
            c.updateAsIsStepOwner(step.id, "Support")
            if (step.id == "A4") c.toggleAsIsStepDelay(step.id)
            if (step.id == "A3") c.toggleAsIsStepDuplicate(step.id)
            if (step.id == "A6") c.updateAsIsStepMissingPath(step.id, "No timeout path")
        }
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
        c.updateBusinessCaseAssumptions("Assumes 48 daily checks remain constant.")
        c.updateBusinessCaseCostAndRisk("Training effort; supplier wait remains.")
        c.updateBusinessCaseTestPlan("Measure prefill handling time over pilot week.")
        c.verifyStage3Process()
        assertTrue(c.state.value.progress.stage3Verified)

        // Stage 4
        pkg.requirementExercises.indices.forEach { idx ->
            c.updateStatementAttempt(idx) {
                it.copy(
                    classification = RequirementClassification.FUNCTIONAL.name,
                    ambiguityIdentified = "Needs clear measurable condition",
                    ownerId = "S1",
                    citedEvidenceIds = listOf("E03"),
                    measurableRequirement = "Show status within agreed response time under normal load.",
                    normalCase = "Shows updated status cleanly.",
                    exceptionCase = "Shows pending message on delay."
                )
            }
        }
        c.selectRequirementModel(RequirementModelType.USER_STORY_GWT)
        c.updateRequirementModelJustification("Clear acceptance criteria for devs and Operations.")
        c.updateBuiltRequirementModelText("Given vehicle allocated and guide pending when capture attempted then block capture.")
        c.addTraceabilityLink("E04", "R3", "Do not capture funds while guide is pending", "Verify capture is blocked when guide unconfirmed")
        c.addTraceabilityLink("E03", "R1", "Show pending with next update time", "Verify spinner replaced with pending status")
        listOf("R1", "R2", "R3", "R4").forEach { reqId ->
            c.setMoscowChoice(reqId, MoscowPriority.MUST)
            c.toggleSprintRequirement(reqId)
        }
        c.setValueEffortChoice("R6", ValueEffortQuadrant.FILL_IN)
        c.setKanoChoice("R4", KanoCategory.MUST_BE)
        c.updateCapacityJustification("R5 deferred so Must items fit within 8 story points.")
        c.setDeliveryApproach(approach)
        c.updateDeliveryApproachJustification("Keep E04 financial gate while iterating messaging workflows.")
        c.verifyStage4Requirements()
        return c
    }

    private fun approveScope(c: GuidedTravelCaseController) {
        c.setSponsorApprovalChecked(true)
        c.setFinanceApprovalChecked(true)
        c.setOpsApprovalChecked(true)
        c.updateScopeApprovalNote("Scope v1 approved at 8 points with E04/E05 controls documented.")
        c.approveScopeAndStartDelivery()
    }

    private fun fillCr1TradeOffs(c: GuidedTravelCaseController, revisedProposal: String = "") {
        c.unlockCr1Options()
        c.markCr1EvidenceInspected("E04")
        c.markCr1EvidenceInspected("E05")
        c.updateCr1TradeOffs(
            customers = "Immediate false confirmation risks angry cancellations.",
            paymentRisk = "Capturing before allocation breaches E04 rule.",
            cost = "Avoidable refunds and card dispute fees.",
            capacity = "Keep within 8 story points sprint limit.",
            testing = "Retest T1, T3 and T4 on updated state rules."
        )
        if (revisedProposal.isNotBlank()) {
            c.updateCr1RevisedProposal(revisedProposal)
        }
    }

    @Test
    fun oldPhase3SaveLoadsCleanlyWithoutLosing170XpOrResettingProgress() {
        withTempDir { dir ->
            val pkg = loadValidPackage()
            val storage = GuidedTravelCaseStorage(dir)
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val legacyJson = """
                {
                  "schemaVersion": 1,
                  "userKey": "guest",
                  "caseId": "travel-booking-01",
                  "activeStage": 5,
                  "stage1Verified": true,
                  "stage2Verified": true,
                  "stage3Verified": true,
                  "stage4Verified": true,
                  "selectedSprintRequirementIds": ["R1", "R2", "R3", "R4"],
                  "awardedMilestoneIds": [
                    "travel_s1_discovery",
                    "travel_s2_interviews",
                    "travel_s3_process",
                    "travel_s4_requirements"
                  ]
                }
            """.trimIndent()
            File(dir, "guest_travel-booking-01.json").writeText(legacyJson, Charsets.UTF_8)

            val c = GuidedTravelCaseController(storage, { TravelCaseLoadResult.Valid(pkg) }, "guest")
            assertEquals(170, c.state.value.stage1To4Xp)
            assertEquals(0, c.state.value.phase4Xp)
            assertTrue(c.state.value.progress.stage4Verified)
            assertFalse(c.state.value.progress.scopeApproved)
            assertFalse(c.state.value.progress.businessAcceptanceSigned)
            assertEquals(5, c.state.value.nextTask?.targetStage)
            assertTrue(c.state.value.nextTask?.whyChanged?.isNotBlank() == true)
            assertNotNull(moshi)
        }
    }

    @Test
    fun scopeApprovalFreezesV1_triggersCr1ExactlyOnce_andHandlesApproachSwitchExplicitly() {
        withTempDir { dir ->
            val c = createVerifiedStage4Controller(dir, approach = DeliveryApproachChoice.AGILE)
            assertEquals(170, c.state.value.stage1To4Xp)
            assertFalse(c.state.value.progress.cr1Triggered)

            // Cannot start without all simulated approvals
            c.setSponsorApprovalChecked(true)
            c.approveScopeAndStartDelivery()
            assertFalse(c.state.value.progress.scopeApproved)
            assertEquals(0, c.state.value.phase4Xp)

            approveScope(c)
            assertTrue(c.state.value.progress.scopeApproved)
            assertEquals(1, c.state.value.progress.approvedScopeVersion)
            assertEquals(1, c.state.value.progress.approvedScopeHistory.size)
            assertTrue(c.state.value.progress.cr1Triggered)
            assertEquals(20, c.state.value.phase4Xp)
            assertEquals(170, c.state.value.stage1To4Xp)

            // Approach advice shown, but NEVER auto-switches
            assertEquals(DeliveryApproachChoice.AGILE.name, c.state.value.progress.deliveryApproach)
            assertNotNull(GuidedTravelPhase4Engine.buildApproachSwitchAdvice(c.state.value.progress))
            c.respondToApproachSwitchAdvice(switchToHybrid = false)
            assertEquals(DeliveryApproachChoice.AGILE.name, c.state.value.progress.deliveryApproach)

            // Calling approval again does NOT re-trigger XP or duplicate v1 snapshot
            approveScope(c)
            assertEquals(1, c.state.value.progress.approvedScopeHistory.size)
            assertEquals(20, c.state.value.phase4Xp)
        }
    }

    @Test
    fun cr1BlocksUnsafeApproval_rejectedLeavesV1Unchanged_revisedReopensOnlyAffected() {
        withTempDir { dir ->
            // Case A: unsafe ACCEPT_AS_IS blocked
            val cUnsafe = createVerifiedStage4Controller(dir, userKey = "u_unsafe")
            approveScope(cUnsafe)
            cUnsafe.setCr1InitialRecommendation(TravelChangeRecommendation.ACCEPT_AS_IS)
            cUnsafe.updateCr1InitialReasoning("Customers want instant reassurance right away.")
            fillCr1TradeOffs(cUnsafe)
            cUnsafe.submitCr1Decision()
            assertFalse(cUnsafe.state.value.progress.cr1Resolved)
            assertEquals(TravelSponsorDecision.REJECTED_UNSAFE.name, cUnsafe.state.value.progress.cr1SponsorDecision)

            // Case B: rejected/deferred leaves v1 scope & cards untouched
            cUnsafe.setCr1InitialRecommendation(TravelChangeRecommendation.DECLINE)
            cUnsafe.updateCr1InitialReasoning("Decline instant confirm to protect Finance E04 and API constraint E05.")
            cUnsafe.submitCr1Decision()
            assertTrue(cUnsafe.state.value.progress.cr1Resolved)
            assertEquals(1, cUnsafe.state.value.progress.approvedScopeVersion)
            assertTrue(cUnsafe.state.value.progress.deliveryCards.all { it.reopenedByChangeId == null })

            // Case C: approved safe revision creates v2, selectively reopens R1/R3/R4, leaves R2 untouched
            val cRevise = createVerifiedStage4Controller(dir, userKey = "u_revise")
            approveScope(cRevise)
            cRevise.setCr1InitialRecommendation(TravelChangeRecommendation.REVISE_WITH_SAFE_INTERIM)
            cRevise.updateCr1InitialReasoning("Offer pending status with update time rather than premature capture.")
            fillCr1TradeOffs(
                cRevise,
                revisedProposal = "Show Pending status with next-update time and do not capture funds until both allocations exist."
            )
            cRevise.submitCr1Decision()
            assertTrue(cRevise.state.value.progress.cr1Resolved)
            assertEquals(2, cRevise.state.value.progress.approvedScopeVersion)
            assertEquals(2, cRevise.state.value.progress.approvedScopeHistory.size) // v1 preserved + v2 added
            val cardsById = cRevise.state.value.progress.deliveryCards.associateBy { it.requirementId }
            assertEquals("CR1", cardsById["R1"]?.reopenedByChangeId)
            assertEquals("CR1", cardsById["R3"]?.reopenedByChangeId)
            assertEquals("CR1", cardsById["R4"]?.reopenedByChangeId)
            assertNull(cardsById["R2"]?.reopenedByChangeId) // R2 untouched!
        }
    }

    @Test
    fun kanbanMoveCannotPassTests_t3BlocksAcceptanceUntilRetest_andE10StaysLockedEarly() {
        withTempDir { dir ->
            val pkg = loadValidPackage()
            val c = createVerifiedStage4Controller(dir)
            approveScope(c)

            // Resolve CR1 via defer so cards proceed to UAT
            c.setCr1InitialRecommendation(TravelChangeRecommendation.DEFER)
            c.updateCr1InitialReasoning("Defer until supplier API supports real-time inventory lock.")
            fillCr1TradeOffs(c)
            c.submitCr1Decision()

            // Early E10 strictly blocked before acceptance
            assertNull(GuidedTravelPhase4Engine.computePilotComparison(pkg, businessAcceptanceSigned = false))
            assertFalse(
                TravelCaseValidator.visibleEvidenceForPhase4(pkg, bookingTraceInspected = true, businessAcceptanceSigned = false)
                    .any { it.id == "E10" }
            )
            c.setActiveStage(8)
            assertEquals(7, c.state.value.progress.activeStage)

            // Moving R3 card with evidence note to Testing/UAT does NOT pass T3 or allow Done
            c.updateDeliveryCardEvidenceNote("R3", "Payment guard updated and ready for UAT verification.")
            c.moveDeliveryCard("R3", TravelKanbanColumn.TESTING_UAT)
            c.moveDeliveryCard("R3", TravelKanbanColumn.DONE)
            assertEquals(
                TravelKanbanColumn.TESTING_UAT.name,
                c.state.value.progress.deliveryCards.first { it.requirementId == "R3" }.column
            )

            // Evaluate T1–T7; T3 fails first run and preserves original failure
            pkg.tests.forEach { test ->
                if (test.id == "T3") {
                    c.setUatDecision("T3", TravelUatDecision.FAIL)
                    c.updateUatExplanation("T3", "Actual captured funds even though guide was still pending.")
                } else {
                    c.setUatDecision(test.id, TravelUatDecision.PASS)
                    c.updateUatExplanation(test.id, "Actual matches expected requirement outcome cleanly.")
                }
                c.revealUatFeedback(test.id)
            }
            assertTrue(c.state.value.progress.uatAttempts["T3"]?.originalFailurePreserved == true)

            // Cannot sign acceptance while T3 retest is pending
            c.updateBusinessAcceptanceNote("Accepted pending checks with no open blockers.")
            c.signBusinessAcceptance()
            assertFalse(c.state.value.progress.businessAcceptanceSigned)

            // Complete defect report, correction, and separate retest
            c.updateT3DefectReport("Blocking defect: funds captured while guide pending, violating E04.")
            c.updateT3CorrectionNote("Updated payment service to gate capture until both allocations confirmed.")
            c.triggerT3Retest()
            c.verifyT3RetestDecision(TravelUatDecision.PASS)
            assertTrue(c.state.value.progress.uatAttempts["T3"]?.retestVerified == true)
            assertTrue(c.state.value.progress.uatAttempts["T3"]?.originalFailurePreserved == true)

            // Now R3 can move to Done and business owner can accept
            c.moveDeliveryCard("R3", TravelKanbanColumn.DONE)
            assertEquals(
                TravelKanbanColumn.DONE.name,
                c.state.value.progress.deliveryCards.first { it.requirementId == "R3" }.column
            )

            c.signBusinessAcceptance()
            assertTrue(c.state.value.progress.businessAcceptanceSigned)
            assertEquals(90, c.state.value.phase4Xp) // 20 + 30 + 40

            // Now E10 unlocks!
            val comp = GuidedTravelPhase4Engine.computePilotComparison(pkg, businessAcceptanceSigned = true)
            assertNotNull(comp)
            assertEquals(GuidedTravelPhase4Engine.PILOT_HEADLINE, comp!!.headline)
            assertEquals(2, comp.targetsMetCount)
            assertEquals(3, comp.totalTargetsCount)
            assertFalse(comp.rows.first { it.id == "M1" }.targetMet)
            assertTrue(comp.rows.first { it.id == "M2" }.targetMet)
            assertTrue(comp.rows.first { it.id == "M3" }.targetMet)

            // Calculation attempt before reveal
            c.updatePilotCalculation(
                m1Base = "27",
                m1Pilot = "19",
                m1Gap = "4",
                m2Base = "240",
                m2Pilot = "96",
                m3Pilot = "0",
                interpretation = "M2 and M3 met target; M1 fell to 19% (4 pp above 15% ceiling). One pilot does not prove causation."
            )
            c.revealPilotComparison()
            assertTrue(c.state.value.progress.benefitsVerified)

            // Follow-up hints gated until attempt; opens on same project preserving accepted release & XP
            c.revealFollowUpHints()
            assertFalse(c.state.value.progress.followUpHintsShown)
            c.updateFollowUp(
                question = "Why did 19% of sessions still abandon payment?",
                evidence = "Break down pending exits by supplier delay and declined cards.",
                owner = "Asha Patel & Analytics",
                reviewWhen = "End of next sprint"
            )
            c.revealFollowUpHints()
            assertTrue(c.state.value.progress.followUpHintsShown)
            c.openFollowUpInvestigation()
            assertTrue(c.state.value.progress.followUpOpened)
            assertTrue(c.state.value.progress.phase4Completed)
            assertEquals(120, c.state.value.phase4Xp)
            assertEquals(170, c.state.value.stage1To4Xp)
        }
    }

    @Test
    fun offlineAccountIsolationAndNoAiCallsInGuidedTravelFiles() {
        withTempDir { dir ->
            val guest = createVerifiedStage4Controller(dir, userKey = "guest")
            approveScope(guest)
            val google = GuidedTravelCaseController(
                storage = GuidedTravelCaseStorage(dir),
                caseLoader = { TravelCaseLoadResult.Valid(loadValidPackage()) },
                initialUserKey = "google_user_123"
            )
            assertFalse(google.state.value.progress.scopeApproved)
            assertEquals(0, google.state.value.stage1To4Xp)
            assertEquals(0, google.state.value.phase4Xp)
        }

        // Static check: zero AI / Gemini / Firebase imports in Phase 4 or guided case files
        val guidedFiles = listOf(
            "src/main/java/com/example/data/model/GuidedTravelPhase4Models.kt",
            "src/main/java/com/example/data/model/GuidedTravelPhase4Engine.kt",
            "src/main/java/com/example/viewmodel/GuidedTravelCaseController.kt",
            "src/main/java/com/example/ui/components/TravelStage5DeliveryCr1View.kt",
            "src/main/java/com/example/ui/components/TravelStage6UatView.kt",
            "src/main/java/com/example/ui/components/TravelStage7BenefitsFollowUpView.kt",
            "src/main/java/com/example/ui/components/TravelKanbanBoardView.kt"
        )
        guidedFiles.forEach { path ->
            val content = File(path).readText(Charsets.UTF_8)
            assertFalse("$path must not call Firebase", content.contains("com.google.firebase"))
            assertFalse("$path must not call Gemini", content.contains("GeminiRepository"))
        }
    }
}
