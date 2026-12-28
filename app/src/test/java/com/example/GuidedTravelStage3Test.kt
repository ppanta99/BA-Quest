package com.example

import com.example.data.local.GuidedTravelCaseStorage
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.GuidedTravelStage3Engine
import com.example.data.model.PaymentCaptureRule
import com.example.data.model.PowerInterestQuadrant
import com.example.data.model.SupplierLockAssumption
import com.example.data.model.TraceInterpretationChoice
import com.example.data.model.TraceSampleChoice
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelProcessModelChoice
import com.example.data.model.EvidenceEntryType
import com.example.viewmodel.GuidedTravelCaseController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GuidedTravelStage3Test {

    private fun loadRealJson(): String {
        val file = listOf(
            File("src/main/assets/cases/travel_booking_v1.json"),
            File("app/src/main/assets/cases/travel_booking_v1.json")
        ).first { it.exists() }
        return file.readText(Charsets.UTF_8)
    }

    private fun loadRealCase(): TravelCasePackage =
        (TravelCaseValidator.parseAndValidate(loadRealJson()) as TravelCaseLoadResult.Valid).travelCase

    private fun createController(dir: File, userKey: String = "s3_user", onAwardXp: (Int) -> Unit = {}): GuidedTravelCaseController =
        GuidedTravelCaseController(
            storage = GuidedTravelCaseStorage(dir),
            caseLoader = { TravelCaseValidator.parseAndValidate(loadRealJson()) },
            initialUserKey = userKey,
            onAwardXp = onAwardXp
        )

    private fun completeThroughStage2(c: GuidedTravelCaseController, pkg: TravelCasePackage) {
        c.updateProblemStatement("Customers abandon booking at payment while availability stays pending.")
        c.updateAffectedUsers("Customers and support reps")
        c.selectMeasure("M1")
        c.updateProposedCause("Unclear pending status during manual supplier checks may drive abandonment.")
        c.updateInterviewPlan("Interview all four stakeholders to verify constraints and delays.")
        c.updateRootCauseEntry("why_0", "Customers cannot tell if booking is active.")
        c.updateRootCauseEntry("why_1", "Manual email checks run after payment.")
        GuidedTravelDialogueEngine.buildPestleItems(pkg).forEach { c.assignPestleCategory(it.id, it.expectedCategory) }
        c.updateSupportingEvidenceIdea("Follow-up calls noting confusion on spinner.")
        c.updateChallengingEvidenceIdea("Majority of exits caused by card declines.")
        c.verifyStage1Discovery()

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
    }

    private fun orderAsIsCorrectly(c: GuidedTravelCaseController) {
        val targetOrder = listOf("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8")
        targetOrder.forEachIndexed { targetIdx, id ->
            val currentIdx = c.state.value.progress.asIsSteps.indexOfFirst { it.id == id }
            if (currentIdx >= 0 && currentIdx != targetIdx) {
                c.moveAsIsStep(currentIdx, targetIdx)
            }
        }
        val owners = mapOf(
            "A1" to "Customer",
            "A2" to "Booking system",
            "A3" to "Support",
            "A4" to "Suppliers",
            "A5" to "Support",
            "A6" to "Reservations desk",
            "A7" to "Booking system",
            "A8" to "Support"
        )
        owners.forEach { (id, owner) -> c.updateAsIsStepOwner(id, owner) }
        c.toggleAsIsStepDelay("A4")
        c.toggleAsIsStepDuplicate("A3")
        c.updateAsIsStepMissingPath("A2", "No clear pending status or after-hours expectation.")
    }

    @Test
    fun stage3_modelChoiceAloneDoesNotCompleteAndAlternativesAccepted() {
        val pkg = loadRealCase()
        assertTrue(
            GuidedTravelStage3Engine.isModelChoiceAcceptable(
                TravelProcessModelChoice.SWIMLANE.name,
                "Shows who owns each handoff and where queues form."
            )
        )
        assertTrue(
            GuidedTravelStage3Engine.isModelChoiceAcceptable(
                TravelProcessModelChoice.BPMN_WITH_LANES.name,
                "Shows owners and parallel supplier exception paths."
            )
        )
        assertTrue(
            GuidedTravelStage3Engine.isModelChoiceAcceptable(
                TravelProcessModelChoice.VALUE_STREAM_MAP.name,
                "Helps separate waiting delay from actual staff work time."
            )
        )
        assertFalse(
            GuidedTravelStage3Engine.isModelChoiceAcceptable(
                TravelProcessModelChoice.SWIMLANE.name,
                ""
            )
        )

        val dir = Files.createTempDirectory("s3_model_only").toFile()
        try {
            val c = createController(dir)
            completeThroughStage2(c, pkg)
            c.setActiveStage(3)
            c.updateProcessInvestigationPlan("Trace each handoff across customer, support, and suppliers.")
            c.selectProcessModel(TravelProcessModelChoice.SWIMLANE.name)
            c.updateProcessModelJustification("Shows ownership and handoff delays clearly.")
            c.verifyStage3Process()
            assertFalse(c.state.value.progress.stage3Verified)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stage3_e09RevealedOnlyOnInspectionAndE10AlwaysHidden() {
        val pkg = loadRealCase()

        assertNull(GuidedTravelStage3Engine.traceEvidenceIfInspected(pkg, bookingTraceInspected = false))
        val beforeIds = TravelCaseValidator.visibleEvidenceForPhase3(pkg, bookingTraceInspected = false).map { it.id }
        assertFalse(beforeIds.contains("E09"))
        assertFalse(beforeIds.contains("E10"))

        val e09 = GuidedTravelStage3Engine.traceEvidenceIfInspected(pkg, bookingTraceInspected = true)
        assertNotNull(e09)
        assertEquals("E09", e09?.id)
        val afterIds = TravelCaseValidator.visibleEvidenceForPhase3(pkg, bookingTraceInspected = true).map { it.id }
        assertTrue(afterIds.contains("E09"))
        assertFalse("E10 pilot report must remain strictly hidden in Phase 3", afterIds.contains("E10"))
    }

    @Test
    fun stage3_challengesE04AndE05WithoutDiscardingDraftAndPreservesBothVersions() {
        val dir = Files.createTempDirectory("s3_e04_e05").toFile()
        try {
            val pkg = loadRealCase()
            val c = createController(dir)
            completeThroughStage2(c, pkg)
            c.setActiveStage(3)
            orderAsIsCorrectly(c)
            val originalAsIs = c.state.value.progress.asIsSteps

            c.copyAsIsToToBe()
            c.updateToBeStepLabel("A2", "Show clear pending status and update time")
            c.setPaymentCaptureRule(PaymentCaptureRule.CAPTURE_AT_PAYMENT)
            c.setSupplierLockAssumption(SupplierLockAssumption.REALTIME_API_LOCK)

            val challenges = GuidedTravelStage3Engine.evaluateDesignChallenges(c.state.value.progress)
            assertEquals(setOf("E04", "E05"), challenges.map { it.evidenceId }.toSet())

            // Revising payment rule & lock keeps the edited To-Be label AND original As-Is untouched
            c.setPaymentCaptureRule(PaymentCaptureRule.CAPTURE_AFTER_BOTH_ALLOCATED)
            c.setSupplierLockAssumption(SupplierLockAssumption.SERIALISED_DESK_REGISTER)
            assertTrue(GuidedTravelStage3Engine.evaluateDesignChallenges(c.state.value.progress).isEmpty())
            assertEquals(originalAsIs, c.state.value.progress.asIsSteps)
            assertEquals("Show clear pending status and update time", c.state.value.progress.toBeSteps.first { it.id == "A2" }.label)
            assertTrue(c.state.value.progress.decisionHistory.any { it.area == "Payment capture rule" })
            assertTrue(c.state.value.progress.decisionHistory.any { it.area == "Supplier locking assumption" })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stage3_benefitEstimateLabels144MinutesAsEstimateNotCash() {
        val pkg = loadRealCase()
        val est = GuidedTravelStage3Engine.calculateBenefitEstimate(pkg, "3")
        assertNotNull(est)
        assertEquals(48, est?.dailyChecks)
        assertEquals(144.0, est?.estimatedStaffMinutesPerDay ?: 0.0, 0.001)
        assertTrue(est!!.displayLabel.contains("144 staff minutes per day"))
        assertTrue(est.disclaimer.lowercase().contains("estimate"))
        assertTrue(est.disclaimer.lowercase().contains("not measured"))
        assertTrue(est.disclaimer.lowercase().contains("cash"))
    }

    @Test
    fun stage3_fullVerificationAwards45XpOnceAndUnlocksStage4() {
        val dir = Files.createTempDirectory("s3_full").toFile()
        try {
            val pkg = loadRealCase()
            var totalXp = 0
            val c = createController(dir, onAwardXp = { totalXp += it })
            completeThroughStage2(c, pkg)
            assertEquals(70, totalXp) // +30 + 40 preserved

            c.setActiveStage(3)
            c.updateProcessInvestigationPlan("Walk bookings from payment page through Support and Suppliers.")
            c.selectProcessModel(TravelProcessModelChoice.SWIMLANE.name)
            c.updateProcessModelJustification("Clearly shows handoff owners and where waiting queues build.")
            orderAsIsCorrectly(c)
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
            c.updateBusinessCaseAssumptions("Daily volume remains around 48 checks with supplier hours unchanged.")
            c.updateBusinessCaseTestPlan("Pilot prefill and pending status across comparable working days.")

            c.verifyStage3Process()
            assertTrue(c.state.value.progress.stage3Verified)
            assertEquals(4, c.state.value.progress.activeStage)
            assertEquals(115, totalXp) // 30 + 40 + 45

            // Retry does NOT duplicate XP
            c.verifyStage3Process()
            assertEquals(115, totalXp)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stage3_returnToInterviewPreservesStage3Draft() {
        val dir = Files.createTempDirectory("s3_draft_keep").toFile()
        try {
            val pkg = loadRealCase()
            val c = createController(dir)
            completeThroughStage2(c, pkg)
            c.setActiveStage(3)
            c.updateProcessInvestigationPlan("My saved Stage 3 investigation plan stays intact.")
            c.openInterviewForMissingEvidence("S2")
            assertEquals(2, c.state.value.progress.activeStage)
            assertEquals("S2", c.state.value.progress.selectedStakeholderId)
            c.setActiveStage(3)
            assertEquals(
                "My saved Stage 3 investigation plan stays intact.",
                c.state.value.progress.processInvestigationPlan
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
