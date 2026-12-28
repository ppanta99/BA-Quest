package com.example

import com.example.data.local.GuidedTravelCaseStorage
import com.example.data.model.DeliveryApproachChoice
import com.example.data.model.EvidenceEntryType
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.GuidedTravelPhase4Engine
import com.example.data.model.GuidedTravelPhase5Engine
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
import com.example.data.model.TravelBaAcceptanceRecommendation
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelChangeRecommendation
import com.example.data.model.TravelIndependenceStatus
import com.example.data.model.TravelRubricScore
import com.example.data.model.TravelSelfReviewChoice
import com.example.data.model.TravelTransferActionChoice
import com.example.data.model.TravelUatDecision
import com.example.data.model.ValueEffortQuadrant
import com.example.viewmodel.GuidedTravelCaseController
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GuidedTravelPhase5Test {

    private fun loadValidPackage(): TravelCasePackage {
        val raw = File("src/main/assets/cases/travel_booking_v1.json").readText(Charsets.UTF_8)
        return (TravelCaseValidator.parseAndValidate(raw) as TravelCaseLoadResult.Valid).travelCase
    }

    private fun withTempDir(block: (File) -> Unit) {
        val dir = kotlin.io.path.createTempDirectory(prefix = "baquest_p5_test_").toFile()
        try {
            block(dir)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun advanceThroughStage4(
        controller: GuidedTravelCaseController,
        pkg: TravelCasePackage,
        copyWorkedExample: Boolean = false
    ) {
        // Stage 1
        controller.updateProblemStatement("Customers abandon booking payments while waiting for manual supplier checks.")
        controller.updateAffectedUsers("Travellers, support staff, operations")
        controller.selectMeasure("M1")
        controller.updateProposedCause("Unclear pending status causes exits during manual supplier waits.")
        controller.updateInterviewPlan("Interview Asha, Maya, Leo and Ruth about handoffs and payment rules.")
        controller.updateRootCauseEntry("0", "No status message shown")
        controller.updateRootCauseEntry("1", "Manual email confirmations")
        GuidedTravelDialogueEngine.buildPestleItems(pkg).forEach {
            controller.assignPestleCategory(it.id, it.expectedCategory)
        }
        controller.updateSupportingEvidenceIdea("Exit count while pending")
        controller.updateChallengingEvidenceIdea("Declined card ratio data")
        controller.verifyStage1Discovery()

        // Stage 2 (open + probing follow-up + confirmation)
        controller.askStakeholderQuestion("S1", "What happens while customers wait for availability?")
        controller.askStakeholderQuestion("S1", "Tell me more about what customers see when the supplier is slow?")
        controller.askStakeholderQuestion("S2", "When may we capture payment funds?")
        controller.askStakeholderQuestion("S2", "Just to confirm, we must never capture funds before allocation?")
        controller.askStakeholderQuestion("S3", "Can the supplier API lock a vehicle and guide?")
        controller.askStakeholderQuestion("S4", "Which part of the manual email check takes effort?")
        controller.addEvidenceNote(
            EvidenceEntryType.FACT,
            "Must not capture before allocation",
            "Finance Manager",
            "When capture?",
            evidenceId = "E04"
        )
        controller.addEvidenceNote(
            EvidenceEntryType.FACT,
            "Legacy API cannot lock in real time",
            "Lead Developer",
            "Can API lock?",
            evidenceId = "E05"
        )
        controller.addEvidenceNote(
            EvidenceEntryType.ASSUMPTION,
            "Private diary note: maybe add SMS later",
            "Learner private note"
        )
        pkg.stakeholders.forEach { s ->
            controller.updateStakeholderSummary(s.id, "Summary from ${s.name}.")
            controller.placeStakeholderOnGrid(s.id, PowerInterestQuadrant.expectedFor(s))
        }
        controller.verifyStage2Interviews()

        // Stage 3
        controller.setActiveStage(3)
        controller.updateProcessInvestigationPlan("Trace handoffs across Support, Suppliers and Reservations desk.")
        controller.selectProcessModel("SWIMLANE")
        controller.updateProcessModelJustification("Swimlanes show ownership clearly and highlight waiting bottlenecks.")
        listOf("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8").forEachIndexed { targetIdx, id ->
            val currentIdx = controller.state.value.progress.asIsSteps.indexOfFirst { it.id == id }
            if (currentIdx >= 0 && currentIdx != targetIdx) {
                controller.moveAsIsStep(currentIdx, targetIdx)
            }
        }
        controller.state.value.progress.asIsSteps.forEach { step ->
            controller.updateAsIsStepOwner(step.id, "Support")
            if (step.id == "A4") controller.toggleAsIsStepDelay(step.id)
            if (step.id == "A3") controller.toggleAsIsStepDuplicate(step.id)
            if (step.id == "A6") controller.updateAsIsStepMissingPath(step.id, "No timeout path")
        }
        controller.inspectBookingTrace()
        controller.selectWaitingVsWorkAnswer(TraceInterpretationChoice.WAITING_NOT_WORK)
        controller.selectTraceSampleAnswer(TraceSampleChoice.SINGLE_EXAMPLE_ONLY)
        controller.copyAsIsToToBe()
        controller.setHandlesSupplierDelay(true)
        controller.setHandlesMissingAllocation(true)
        controller.setHandlesPaymentFailure(true)
        controller.setPaymentCaptureRule(PaymentCaptureRule.CAPTURE_AFTER_BOTH_ALLOCATED)
        controller.setSupplierLockAssumption(SupplierLockAssumption.SERIALISED_DESK_REGISTER)
        controller.selectBusinessOption("O2")
        controller.updateProposedMinutesSaved("3")
        controller.updateBusinessCaseAssumptions("Assumes 48 daily checks remain similar.")
        controller.updateBusinessCaseCostAndRisk("Email delay risk mitigated by timeout notice.")
        controller.updateBusinessCaseTestPlan("Pilot 1,000 bookings and measure M1, M2, M3.")
        controller.verifyStage3Process()

        // Stage 4
        controller.setActiveStage(4)
        if (copyWorkedExample) {
            controller.revealStatementWorkedExample(0)
        }
        pkg.requirementExercises.forEachIndexed { idx, _ ->
            controller.updateStatementAttempt(idx) {
                it.copy(
                    classification = RequirementClassification.FUNCTIONAL.name,
                    ambiguityIdentified = "Needs clear measurable condition",
                    ownerId = "S1",
                    citedEvidenceIds = listOf(if (idx == 0) "E04" else "E05"),
                    measurableRequirement = "Hold payment authorisation and notify customer on timeout.",
                    normalCase = "Shows updated status cleanly.",
                    exceptionCase = "If supplier misses SLA, do not capture funds."
                )
            }
        }
        controller.selectRequirementModel(RequirementModelType.USER_STORY_GWT)
        controller.updateRequirementModelJustification("Fits agile incremental testing of safeguards.")
        controller.updateBuiltRequirementModelText("Given guide pending, when payment is submitted, then hold funds without capture.")
        controller.addTraceabilityLink(
            businessNeedOrEvidenceId = "E04",
            requirementId = "R3",
            acceptanceCriterion = "Do not capture funds while guide is pending",
            learnerTestCheck = "Verify capture is blocked when guide unconfirmed"
        )
        controller.addTraceabilityLink(
            businessNeedOrEvidenceId = "E05",
            requirementId = "R4",
            acceptanceCriterion = "Prevent duplicate vehicle or guide allocation",
            learnerTestCheck = "Verify double booking blocked"
        )
        pkg.requirements.forEach { r ->
            val p = when (r.id) {
                "R1", "R2", "R3", "R4" -> MoscowPriority.MUST
                else -> MoscowPriority.COULD
            }
            controller.setMoscowChoice(r.id, p)
            controller.setValueEffortChoice(r.id, ValueEffortQuadrant.QUICK_WIN)
            controller.setKanoChoice(r.id, KanoCategory.MUST_BE)
        }
        listOf("R1", "R2", "R3", "R4").forEach { controller.toggleSprintRequirement(it) }
        controller.updateCapacityJustification("Keeps core safeguards R3 and R4 within 8 story points.")
        controller.setDeliveryApproach(DeliveryApproachChoice.AGILE)
        controller.updateDeliveryApproachJustification("Allows short iterations while verifying controls.")
        controller.verifyStage4Requirements()
        assertTrue(controller.state.value.progress.stage4Verified)
    }

    private fun approveAndCompleteCr1(
        controller: GuidedTravelCaseController,
        rec: TravelChangeRecommendation
    ) {
        controller.setSponsorApprovalChecked(true)
        controller.setFinanceApprovalChecked(true)
        controller.setOpsApprovalChecked(true)
        controller.updateScopeApprovalNote("Sponsor, Finance and Operations signed off Scope v1.")
        controller.approveScopeAndStartDelivery()

        controller.setCr1InitialRecommendation(rec)
        controller.updateCr1InitialReasoning("Protect E04 payment hold and E05 supplier reality before confirming.")
        controller.unlockCr1Options()
        controller.markCr1EvidenceInspected("E04")
        controller.markCr1EvidenceInspected("E05")
        controller.updateCr1R2DependencyNote("R2 timeout messaging stays separate and untouched.")
        controller.updateCr1TradeOffs(
            customers = "Clear pending receipt reduces anxiety",
            paymentRisk = "Prevents capturing unconfirmed funds",
            cost = "No refund overhead",
            capacity = "Fits Sprint 1 buffer",
            testing = "Retest R1/R3/R4 if revised"
        )
        if (rec == TravelChangeRecommendation.REVISE_WITH_SAFE_INTERIM) {
            controller.updateCr1RevisedProposal("Send interim pending confirmation with authorised hold only.")
        }
        controller.submitCr1Decision()
    }

    private fun completeUatAndBenefits(controller: GuidedTravelCaseController, pkg: TravelCasePackage) {
        pkg.tests.forEach { t ->
            val decision = if (t.id == "T3") TravelUatDecision.FAIL else TravelUatDecision.PASS
            controller.setUatDecision(t.id, decision)
            controller.updateUatExplanation(t.id, "Compared expected rule against actual first run.")
            controller.revealUatFeedback(t.id)
        }
        controller.updateT3DefectReport("Funds captured while guide pending violates E04 and R3.")
        controller.updateT3CorrectionNote("Delivery updated gateway call to authorise-only until allocation.")
        controller.triggerT3Retest()
        controller.verifyT3RetestDecision(TravelUatDecision.PASS)

        controller.setBaAcceptanceRecommendation(TravelBaAcceptanceRecommendation.RECOMMEND_ACCEPT)
        controller.updateBaAcceptanceReasoning("All 7 tests reviewed; T3 original failure logged, fixed and retested Pass.")
        controller.updateBusinessAcceptanceNote("Travel Operations Lead accepts release for pilot.")
        controller.signBusinessAcceptance()

        controller.updatePilotCalculation(
            m1Base = "27",
            m1Pilot = "19",
            m1Gap = "4",
            m2Base = "240",
            m2Pilot = "96",
            m3Pilot = "0",
            interpretation = "M2 and M3 met targets; M1 improved but remains 4 pp above 15% ceiling."
        )
        controller.revealPilotComparison()
    }

    @Test
    fun allEightRubricChecksAndT3CreditWorkOnCompletePath() = withTempDir { dir ->
        val pkg = loadValidPackage()
        var totalXp = 0
        val controller = GuidedTravelCaseController(
            storage = GuidedTravelCaseStorage(dir),
            caseLoader = { TravelCaseLoadResult.Valid(pkg) },
            initialUserKey = "guest",
            onAwardXp = { totalXp += it }
        )

        advanceThroughStage4(controller, pkg, copyWorkedExample = false)
        approveAndCompleteCr1(controller, TravelChangeRecommendation.DECLINE)
        completeUatAndBenefits(controller, pkg)

        val xpBeforeDebrief = totalXp
        val nextAfterBenefits = controller.state.value.nextTask
        assertNotNull(nextAfterBenefits)
        assertEquals(9, nextAfterBenefits!!.targetStage)
        assertEquals("View my project debrief", nextAfterBenefits.actionLabel)

        controller.openProjectDebrief()
        val debrief = GuidedTravelPhase5Engine.evaluateDebrief(pkg, controller.state.value.progress)
        assertEquals(8, debrief.totalChecks)
        assertEquals(8, debrief.assessedCount)
        assertTrue(debrief.isCompleteAssessment)
        assertEquals("Delivery accepted", debrief.deliveryOutcomeTitle)
        assertEquals("2 of 3 business targets met", debrief.businessOutcomeTitle)
        assertTrue(debrief.whyAbandonmentMissed.contains("19%"))
        assertTrue(debrief.causationCaution.contains("causation", ignoreCase = true))

        // T3 simulated defect must NOT penalise learner
        val p42 = debrief.checks.first { it.checkId == "P4_2" }
        assertEquals(TravelRubricScore.TWO, p42.score)
        assertTrue(p42.supportingEvidence.contains("NOT your mistake"))

        // Reopening debrief or saving export must award ZERO extra XP
        controller.recordPortfolioSaved()
        controller.openProjectDebrief()
        assertEquals(xpBeforeDebrief, totalXp)
    }

    @Test
    fun incompleteSaveSeparatesNotAssessedFromZero() = withTempDir { dir ->
        val pkg = loadValidPackage()
        val controller = GuidedTravelCaseController(
            storage = GuidedTravelCaseStorage(dir),
            caseLoader = { TravelCaseLoadResult.Valid(pkg) },
            initialUserKey = "guest"
        )
        val debrief = GuidedTravelPhase5Engine.evaluateDebrief(pkg, controller.state.value.progress)
        assertEquals(0, debrief.assessedCount)
        assertFalse(debrief.isCompleteAssessment)
        assertTrue(debrief.checks.all { it.score == TravelRubricScore.NOT_ASSESSED })
        assertTrue(debrief.checks.none { it.score == TravelRubricScore.ZERO })
    }

    @Test
    fun legacySaveShowsIndependenceNotRecordedEvenAfterOpeningDebrief() = withTempDir { dir ->
        val pkg = loadValidPackage()
        // Simulate an older Phase 3/4 save JSON with no recordHasIndependenceMetadata key
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val legacyJson = """
            {
              "userKey": "guest",
              "caseId": "${pkg.id}",
              "activeStage": 4,
              "stage1Verified": true,
              "stage2Verified": true,
              "stage3Verified": true,
              "selectedProcessModel": "SWIMLANE"
            }
        """.trimIndent()
        val legacyProgress = moshi.adapter(TravelCaseUserProgress::class.java).fromJson(legacyJson)!!
        assertFalse(legacyProgress.recordHasIndependenceMetadata)

        val storage = GuidedTravelCaseStorage(dir)
        storage.save(legacyProgress)

        val controller = GuidedTravelCaseController(
            storage = storage,
            caseLoader = { TravelCaseLoadResult.Valid(pkg) },
            initialUserKey = "guest"
        )
        controller.openProjectDebrief()
        assertFalse(controller.state.value.progress.recordHasIndependenceMetadata)

        val debrief = GuidedTravelPhase5Engine.evaluateDebrief(pkg, controller.state.value.progress)
        val p11 = debrief.checks.first { it.checkId == "P1_1" }
        assertEquals(TravelIndependenceStatus.NOT_RECORDED, p11.independenceStatus)

        // Self-review must NOT overwrite legacy independence status or auto-score
        val scoreBefore = debrief.checks.first { it.checkId == "P2_2" }.score
        controller.setSelfReviewChoice("P2_2", TravelSelfReviewChoice.MET_WITH_EVIDENCE)
        assertFalse(controller.state.value.progress.recordHasIndependenceMetadata)
        val debriefAfter = GuidedTravelPhase5Engine.evaluateDebrief(pkg, controller.state.value.progress)
        assertEquals(scoreBefore, debriefAfter.checks.first { it.checkId == "P2_2" }.score)
    }

    @Test
    fun copiedWorkedExampleCapsP31AtOneAndEnablesTransferComparison() = withTempDir { dir ->
        val pkg = loadValidPackage()
        val controller = GuidedTravelCaseController(
            storage = GuidedTravelCaseStorage(dir),
            caseLoader = { TravelCaseLoadResult.Valid(pkg) },
            initialUserKey = "guest"
        )
        advanceThroughStage4(controller, pkg, copyWorkedExample = true)
        val debrief = GuidedTravelPhase5Engine.evaluateDebrief(pkg, controller.state.value.progress)
        val p31 = debrief.checks.first { it.checkId == "P3_1" }
        assertEquals(TravelRubricScore.ONE, p31.score)
        assertEquals(TravelIndependenceStatus.ASSISTED_WITH_EXAMPLE, p31.independenceStatus)

        // Open Transfer Diagnostic targeting P3; pre-attempt hints must be blocked
        controller.openTransferDiagnostic(targetPillarId = "P3")
        controller.revealTransferHints()
        assertFalse(controller.state.value.progress.transferHintsShown)

        // Complete Transfer Diagnostic independently without hints
        controller.setTransferChoice(TravelTransferActionChoice.MINIMAL_PROMPT_WITH_LINK)
        controller.updateTransferReasoning("C02 prohibits sensitive health details in unencrypted SMS; C03 shows wrong numbers drive missed slots.")
        controller.submitTransferAttempt()
        assertTrue(controller.state.value.progress.transferCompleted)
        assertTrue(controller.state.value.progress.transferResultSafe)

        val comparison = GuidedTravelPhase5Engine.buildTransferComparison(
            debrief.copy(recommendedPillarId = "P3"),
            controller.state.value.progress
        )
        assertTrue(comparison.canCompare)
    }

    @Test
    fun bothCr1PathsPreserveOrVersionScopeCorrectly() = withTempDir { dir ->
        val pkg = loadValidPackage()
        val c1 = GuidedTravelCaseController(GuidedTravelCaseStorage(dir), { TravelCaseLoadResult.Valid(pkg) }, "user_decline")
        advanceThroughStage4(c1, pkg)
        approveAndCompleteCr1(c1, TravelChangeRecommendation.DECLINE)
        assertEquals(1, c1.state.value.progress.approvedScopeVersion)

        val c2 = GuidedTravelCaseController(GuidedTravelCaseStorage(dir), { TravelCaseLoadResult.Valid(pkg) }, "user_revise")
        advanceThroughStage4(c2, pkg)
        approveAndCompleteCr1(c2, TravelChangeRecommendation.REVISE_WITH_SAFE_INTERIM)
        assertEquals(2, c2.state.value.progress.approvedScopeVersion)
    }

    @Test
    fun portfolioSummaryIsPrivacySafeAndExcludesPrivateDataByDefault() = withTempDir { dir ->
        val pkg = loadValidPackage()
        val controller = GuidedTravelCaseController(
            storage = GuidedTravelCaseStorage(dir),
            caseLoader = { TravelCaseLoadResult.Valid(pkg) },
            initialUserKey = "secret_user_email@example.com"
        )
        advanceThroughStage4(controller, pkg)
        approveAndCompleteCr1(controller, TravelChangeRecommendation.DECLINE)
        val debrief = GuidedTravelPhase5Engine.evaluateDebrief(pkg, controller.state.value.progress)

        val defaultSummary = GuidedTravelPhase5Engine.buildPortfolioSummary(
            pkg = pkg,
            progress = controller.state.value.progress,
            debrief = debrief
        )
        assertTrue(defaultSummary.contains(GuidedTravelPhase5Engine.PORTFOLIO_LABEL.uppercase()))
        assertFalse(defaultSummary.contains("secret_user_email"))
        assertFalse(defaultSummary.contains("Private diary note"))
        assertFalse(defaultSummary.contains("What happens while customers wait"))
        assertTrue(defaultSummary.contains("Pilot results (E10) hidden"))
        assertTrue(defaultSummary.contains("BA acceptance recommendation"))
        assertTrue(defaultSummary.contains("Simulated business decision"))

        val withPrivate = GuidedTravelPhase5Engine.buildPortfolioSummary(
            pkg = pkg,
            progress = controller.state.value.progress,
            debrief = debrief,
            includePrivateNotes = true,
            includeRawTranscripts = true
        )
        assertTrue(withPrivate.contains("Private diary note"))
        assertTrue(withPrivate.contains("What happens while customers wait"))
    }

    @Test
    fun accountIsolationAndPhase5ZeroAiFirebaseCheck() = withTempDir { dir ->
        val pkg = loadValidPackage()
        val storage = GuidedTravelCaseStorage(dir)
        val guest = GuidedTravelCaseController(storage, { TravelCaseLoadResult.Valid(pkg) }, "guest")
        guest.openTransferDiagnostic()
        guest.setTransferChoice(TravelTransferActionChoice.ESCALATE_WITH_OPTIONS)
        guest.updateTransferReasoning("Document privacy conflict C02 and wrong-number audit C03 before changing SMS.")
        guest.submitTransferAttempt()

        val other = GuidedTravelCaseController(storage, { TravelCaseLoadResult.Valid(pkg) }, "google_uid_456")
        assertFalse(other.state.value.progress.transferCompleted)

        val phase5Files = listOf(
            "src/main/java/com/example/data/model/GuidedTravelPhase5Models.kt",
            "src/main/java/com/example/data/model/GuidedTravelPhase5Engine.kt",
            "src/main/java/com/example/ui/components/TravelPhase5DebriefView.kt",
            "src/main/java/com/example/ui/components/TravelPhase5PortfolioView.kt",
            "src/main/java/com/example/ui/components/TravelPhase5TransferView.kt"
        )
        val forbidden = listOf("com.google.firebase", "firebase.ai", "GEMINI_API_KEY", "Retrofit", "OkHttp")
        phase5Files.forEach { path ->
            val content = File(path).readText(Charsets.UTF_8)
            forbidden.forEach { token ->
                assertFalse("Forbidden token '$token' found in $path", content.contains(token))
            }
        }
    }
}
