package com.example

import com.example.data.local.GuidedTravelCaseStorage
import com.example.data.model.EvidenceEntryType
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.PowerInterestQuadrant
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelQuestionStyle
import com.example.viewmodel.GuidedTravelCaseController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GuidedTravelCasePhase2Test {

    private fun loadRealAssetJson(): String {
        val candidates = listOf(
            File("src/main/assets/cases/travel_booking_v1.json"),
            File("app/src/main/assets/cases/travel_booking_v1.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate travel_booking_v1.json from ${File(".").absolutePath}")
        return file.readText(Charsets.UTF_8)
    }

    private fun loadRealTravelCase(): TravelCasePackage {
        val result = TravelCaseValidator.parseAndValidate(loadRealAssetJson())
        assertTrue("Expected real travel case asset to be valid, got: $result", result is TravelCaseLoadResult.Valid)
        return (result as TravelCaseLoadResult.Valid).travelCase
    }

    private fun completeStage1(controller: GuidedTravelCaseController, pkg: TravelCasePackage) {
        controller.updateProblemStatement("Customers abandon booking at payment while availability stays pending manually.")
        controller.updateAffectedUsers("Customers, support reps, operations")
        controller.selectMeasure("M1")
        controller.updateProposedCause("Unclear pending status during manual supplier checks may drive abandonment.")
        controller.updateInterviewPlan("Interview Asha, Maya, Leo, and Ruth to verify constraints and delays.")
        controller.setRootCauseMode("5_WHYS")
        controller.updateRootCauseEntry("why_0", "Customers cannot see if their booking is still active.")
        controller.updateRootCauseEntry("why_1", "Availability is checked manually only after reaching payment.")
        GuidedTravelDialogueEngine.buildPestleItems(pkg).forEach { item ->
            controller.assignPestleCategory(item.id, item.expectedCategory)
        }
        controller.updateSupportingEvidenceIdea("Follow-up calls showing confusion while waiting on the spinner.")
        controller.updateChallengingEvidenceIdea("Most exits actually coming from declined payments instead of pending status.")
        controller.verifyStage1Discovery()
    }

    private fun createController(
        storageDir: File,
        userKey: String = "guest",
        loader: () -> TravelCaseLoadResult = { TravelCaseValidator.parseAndValidate(loadRealAssetJson()) },
        onAwardXp: (Int) -> Unit = {}
    ): GuidedTravelCaseController = GuidedTravelCaseController(
        storage = GuidedTravelCaseStorage(storageDir),
        caseLoader = loader,
        initialUserKey = userKey,
        onAwardXp = onAwardXp
    )

    // --- 1. Offline asset loading & schema/link validation ---

    @Test
    fun assetValidation_acceptsRealTravelBookingJson() {
        val pkg = loadRealTravelCase()
        assertEquals(TravelCaseValidator.EXPECTED_CASE_ID, pkg.id)
        assertEquals(1, pkg.schemaVersion)
        assertEquals("Harbour Trail Travel", pkg.company.name)
        assertEquals(4, pkg.stakeholders.size)
        assertEquals(3, pkg.metrics.size)
        assertEquals(10, pkg.evidence.size)
    }

    @Test
    fun assetValidation_rejectsMissingBlankOrMalformedJson() {
        assertTrue(TravelCaseValidator.parseAndValidate(null) is TravelCaseLoadResult.Invalid)
        assertTrue(TravelCaseValidator.parseAndValidate("   ") is TravelCaseLoadResult.Invalid)
        assertTrue(TravelCaseValidator.parseAndValidate("{ broken json") is TravelCaseLoadResult.Invalid)
    }

    @Test
    fun assetValidation_rejectsBrokenEvidenceAndRequiresLinksAndMissingStakeholder() {
        val pkg = loadRealTravelCase()

        val badEvidenceLink = pkg.copy(
            stakeholders = pkg.stakeholders.mapIndexed { idx, s ->
                if (idx == 0) {
                    s.copy(dialogue = s.dialogue.mapIndexed { dIdx, d ->
                        if (dIdx == 0) d.copy(unlocks = "E99") else d
                    })
                } else s
            }
        )
        val evResult = TravelCaseValidator.validate(badEvidenceLink)
        assertTrue(evResult is TravelCaseLoadResult.Invalid)
        assertTrue((evResult as TravelCaseLoadResult.Invalid).errors.any { it.contains("E99") })

        val badRequiresLink = pkg.copy(
            stakeholders = pkg.stakeholders.mapIndexed { idx, s ->
                if (idx == 0) {
                    s.copy(dialogue = s.dialogue.mapIndexed { dIdx, d ->
                        if (dIdx == 1) d.copy(requires = "MISSING_NODE") else d
                    })
                } else s
            }
        )
        val reqResult = TravelCaseValidator.validate(badRequiresLink)
        assertTrue(reqResult is TravelCaseLoadResult.Invalid)
        assertTrue((reqResult as TravelCaseLoadResult.Invalid).errors.any { it.contains("MISSING_NODE") })

        val missingStakeholder = pkg.copy(stakeholders = pkg.stakeholders.take(3))
        val stResult = TravelCaseValidator.validate(missingStakeholder)
        assertTrue(stResult is TravelCaseLoadResult.Invalid)
        assertTrue((stResult as TravelCaseLoadResult.Invalid).errors.any { it.contains("Expected 4 stakeholders") })
    }

    @Test
    fun offlineController_surfacesValidationErrorsWhenAssetInvalid() {
        val tempDir = Files.createTempDirectory("travel_invalid_case").toFile()
        try {
            val controller = createController(
                storageDir = tempDir,
                loader = { TravelCaseValidator.parseAndValidate("") }
            )
            assertTrue(controller.state.value.isLoaded)
            assertFalse(controller.state.value.hasValidCase)
            assertNull(controller.state.value.travelCase)
            assertTrue(controller.state.value.loadErrors.isNotEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // --- 2. Hidden evidence & pilot metric invariant ---

    @Test
    fun hiddenEvidence_stage1AndStage2NeverExposeStage3PlusOrPilotValues() {
        val pkg = loadRealTravelCase()

        val stage1Ids = TravelCaseValidator.visibleEvidence(pkg, maxStage = 1).map { it.id }
        assertEquals(listOf("E01", "E02"), stage1Ids)

        val stage2Ids = TravelCaseValidator.visibleEvidence(pkg, maxStage = 2).map { it.id }
        assertEquals(listOf("E01", "E02", "E03", "E04", "E05", "E06", "E07", "E08"), stage2Ids)
        assertFalse(stage2Ids.contains("E09"))
        assertFalse(stage2Ids.contains("E10"))

        // Even if caller asks for higher maxStage, Phase 2 caps visibility at Stage 2.
        val cappedIds = TravelCaseValidator.visibleEvidence(pkg, maxStage = 5).map { it.id }
        assertFalse(cappedIds.contains("E09"))
        assertFalse(cappedIds.contains("E10"))

        val baselines = TravelCaseValidator.baselineMetrics(pkg)
        assertEquals(3, baselines.size)
        val combinedText = baselines.joinToString(" ") { "${it.baselineLabel} ${it.targetLabel}" }
        assertFalse("Pilot count 190 must not leak into baseline view", combinedText.contains("190"))
        assertFalse("Pilot time 96 must not leak into baseline view", combinedText.contains("96"))
        assertTrue(combinedText.contains("270 / 1000"))
        assertTrue(combinedText.contains("240 minutes per working day"))

        // Verify dialogue responses never mention hidden E09/E10 evidence text or pilot outcomes.
        pkg.stakeholders.forEach { stakeholder ->
            val unlocked = mutableSetOf<String>()
            listOf(
                "What happens during the booking process and payment wait?",
                "Why do customers leave? Any evidence or follow-up example?",
                "What are the API constraints and supplier hours after hours?",
                "How much manual work and time does the team spend?"
            ).forEach { question ->
                val reply = GuidedTravelDialogueEngine.respondToQuestion(pkg, stakeholder, question, unlocked)
                reply.unlockedDialogueId?.let { unlocked += it }
                assertFalse("E09 must not leak", reply.unlockedEvidence?.id == "E09")
                assertFalse("E10 must not leak", reply.unlockedEvidence?.id == "E10")
                assertFalse("18 minutes (E09) must not leak", reply.replyText.contains("18 minutes"))
                assertFalse("810 (E10 pilot) must not leak", reply.replyText.contains("810"))
            }
        }
    }

    // --- 3. Stage 1 Discovery validation ---

    @Test
    fun stage1Discovery_blocksIncompleteAndMisclassifiedPestle() {
        val pkg = loadRealTravelCase()
        val emptyCheck = GuidedTravelDialogueEngine.validateStage1Discovery(pkg, TravelCaseUserProgress())
        assertFalse(emptyCheck.isValid)
        assertTrue(emptyCheck.missingOrFixHints.size >= 5)

        val pestleItems = GuidedTravelDialogueEngine.buildPestleItems(pkg)
        val internalItem = pestleItems.first { it.expectedCategory.equals("Internal process", ignoreCase = true) }
        val wrongPestleMap = pestleItems.associate { it.id to it.expectedCategory }.toMutableMap()
        wrongPestleMap[internalItem.id] = "Technological"

        val almostComplete = TravelCaseUserProgress(
            problemStatement = "Customers leave on the payment page while waiting for email confirmations.",
            affectedUsers = "Customers and support team",
            selectedMeasureId = "M1",
            proposedCause = "Pending status is unclear during manual availability checks.",
            interviewPlan = "Interview operations, finance, engineering, and support stakeholders.",
            rootCauseMode = "FISHBONE",
            rootCauseEntries = mapOf(
                "fb_0" to "Manual retyping by staff",
                "fb_1" to "No real-time supplier lock"
            ),
            pestleAssignments = wrongPestleMap,
            supportingEvidenceIdea = "Follow-up calls mentioning unclear booking status.",
            challengingEvidenceIdea = "High rate of payment card declines instead of waiting exits."
        )
        val check = GuidedTravelDialogueEngine.validateStage1Discovery(pkg, almostComplete)
        assertFalse(check.isValid)
        assertTrue(check.missingOrFixHints.any { it.contains("PESTLE") })

        val fixedPestle = wrongPestleMap.toMutableMap().apply { put(internalItem.id, "Internal process") }
        val validCheck = GuidedTravelDialogueEngine.validateStage1Discovery(
            pkg,
            almostComplete.copy(pestleAssignments = fixedPestle)
        )
        assertTrue("Expected Stage 1 to pass once PESTLE is fixed: ${validCheck.missingOrFixHints}", validCheck.isValid)
    }

    // --- 4. Stage 2 Interview follow-ups, leading challenge & closed confirmation ---

    @Test
    fun stage2Interviews_enforcesPrerequisitesChallengesLeadingAndConfirmsClosed() {
        val pkg = loadRealTravelCase()
        val asha = pkg.stakeholders.first { it.id == "S1" }

        // Leading assumption is challenged without unlocking evidence
        val leadingReply = GuidedTravelDialogueEngine.respondToQuestion(
            pkg = pkg,
            stakeholder = asha,
            rawQuestion = "Don't you think we should just replace the supplier platform immediately?",
            alreadyUnlockedDialogueIds = emptySet()
        )
        assertEquals(TravelQuestionStyle.LEADING, leadingReply.questionStyle)
        assertTrue(leadingReply.isLeadingChallenge)
        assertNull(leadingReply.unlockedDialogueId)
        assertNull(leadingReply.unlockedEvidence)

        // Open question unlocks S1a -> E03 first
        val firstReply = GuidedTravelDialogueEngine.respondToQuestion(
            pkg = pkg,
            stakeholder = asha,
            rawQuestion = "What happens to the customer during the booking payment wait?",
            alreadyUnlockedDialogueIds = emptySet()
        )
        assertEquals("S1a", firstReply.unlockedDialogueId)
        assertEquals("E03", firstReply.unlockedEvidence?.id)

        // Probing follow-up after S1a unlocks S1b -> E07
        val probingReply = GuidedTravelDialogueEngine.respondToQuestion(
            pkg = pkg,
            stakeholder = asha,
            rawQuestion = "Why do customers leave? Any evidence?",
            alreadyUnlockedDialogueIds = setOf("S1a")
        )
        assertEquals(TravelQuestionStyle.PROBING, probingReply.questionStyle)
        assertEquals("S1b", probingReply.unlockedDialogueId)
        assertEquals("E07", probingReply.unlockedEvidence?.id)

        // Closed confirmation question sets isConfirmation = true
        val closedReply = GuidedTravelDialogueEngine.respondToQuestion(
            pkg = pkg,
            stakeholder = asha,
            rawQuestion = "So you mean we must wait for both allocations?",
            alreadyUnlockedDialogueIds = setOf("S1a", "S1b")
        )
        assertEquals(TravelQuestionStyle.CLOSED, closedReply.questionStyle)
        assertTrue(closedReply.isConfirmation)
    }

    @Test
    fun stage2Interviews_validatesAllStakeholdersSummariesFactsAndPowerInterestGrid() {
        val tempDir = Files.createTempDirectory("travel_stage2_full").toFile()
        try {
            val pkg = loadRealTravelCase()
            var totalXp = 0
            val controller = createController(tempDir, userKey = "learner_1", onAwardXp = { totalXp += it })

            // Cannot jump to Stage 2 before Stage 1 is verified
            controller.setActiveStage(2)
            assertEquals(1, controller.state.value.progress.activeStage)

            completeStage1(controller, pkg)
            assertTrue(controller.state.value.progress.stage1Verified)
            assertEquals(2, controller.state.value.progress.activeStage)
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP, totalXp)

            // Interview all 4 stakeholders
            controller.askStakeholderQuestion("S1", "What happens to the customer during the booking payment wait?")
            controller.askStakeholderQuestion("S2", "When may we capture payment funds?")
            controller.askStakeholderQuestion("S2", "So you mean we must wait for both allocations?")
            controller.askStakeholderQuestion("S3", "What can the legacy supplier API lock in real time?")
            controller.askStakeholderQuestion("S4", "How much manual email work does Support handle?")

            assertTrue(controller.state.value.progress.confirmedStakeholderIds.contains("S2"))
            assertTrue(controller.state.value.progress.unlockedEvidenceIds.containsAll(listOf("E03", "E04", "E05", "E06")))

            // Save 2 traceable facts with source, question, and projectId
            controller.addEvidenceNote(
                entryType = EvidenceEntryType.FACT,
                text = "Customer sees a spinner while waiting for both suppliers.",
                source = "Travel Operations Lead",
                questionAsked = "What happens to the customer during the booking payment wait?",
                evidenceId = "E03"
            )
            controller.addEvidenceNote(
                entryType = EvidenceEntryType.FACT,
                text = "Legacy supplier API cannot lock a vehicle or guide in real time.",
                source = "Lead Developer",
                questionAsked = "What can the legacy supplier API lock in real time?",
                evidenceId = "E05"
            )
            val savedNotes = controller.state.value.progress.notesAndEvidence
            assertEquals(2, savedNotes.size)
            assertTrue(savedNotes.all { it.projectId == "travel-booking-01" && it.source.isNotBlank() && it.questionAsked.isNotBlank() })

            // Write summaries for all 4 stakeholders
            controller.updateStakeholderSummary("S1", "Customers see a spinner and may leave when status is unclear.")
            controller.updateStakeholderSummary("S2", "Funds must not be captured until both allocations are recorded.")
            controller.updateStakeholderSummary("S3", "Supplier API cannot lock inventory; use serialised desk register.")
            controller.updateStakeholderSummary("S4", "Staff retype trip details into two emails and a spreadsheet.")

            // Wrong Power/Interest placement should fail verification
            controller.placeStakeholderOnGrid("S1", PowerInterestQuadrant.MONITOR)
            controller.placeStakeholderOnGrid("S2", PowerInterestQuadrant.KEEP_SATISFIED)
            controller.placeStakeholderOnGrid("S3", PowerInterestQuadrant.MANAGE_CLOSELY)
            controller.placeStakeholderOnGrid("S4", PowerInterestQuadrant.KEEP_INFORMED)
            controller.verifyStage2Interviews()
            assertFalse(controller.state.value.progress.stage2Verified)

            // Correct S1 -> MANAGE_CLOSELY and verify
            controller.placeStakeholderOnGrid("S1", PowerInterestQuadrant.MANAGE_CLOSELY)
            controller.verifyStage2Interviews()
            assertTrue(controller.state.value.progress.stage2Verified)
            assertEquals(3, controller.state.value.nextTask?.targetStage)
            assertEquals("Stage 3 · Process Model", controller.state.value.nextTask?.stageLabel)
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP + GuidedTravelDialogueEngine.STAGE2_XP, totalXp)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // --- 5. Restart persistence & exact next-task restoration ---

    @Test
    fun restartPersistence_restoresDraftsNotesUnlockedEvidenceStageAndNextTask() {
        val tempDir = Files.createTempDirectory("travel_restart").toFile()
        try {
            val pkg = loadRealTravelCase()
            val firstSession = createController(tempDir, userKey = "google_uid_restart")
            firstSession.updateProblemStatement("Draft problem statement preserved across app restart.")
            completeStage1(firstSession, pkg)
            firstSession.askStakeholderQuestion("S1", "What happens to the customer during the booking payment wait?")
            firstSession.addEvidenceNote(
                entryType = EvidenceEntryType.OPEN_QUESTION,
                text = "How often do after-hours enquiries drop overnight?",
                source = "Learner follow-up",
                questionAsked = "After hours behaviour"
            )
            val nextTaskBeforeRestart = firstSession.state.value.nextTask

            // Recreate a brand-new controller pointing to the same storage directory (simulates restart)
            val restartedSession = createController(tempDir, userKey = "google_uid_restart")
            val restored = restartedSession.state.value.progress
            assertTrue(restored.stage1Verified)
            assertEquals(2, restored.activeStage)
            assertTrue(restored.unlockedEvidenceIds.contains("E03"))
            assertEquals(1, restored.notesAndEvidence.size)
            assertEquals(EvidenceEntryType.OPEN_QUESTION, restored.notesAndEvidence.first().entryType)
            assertEquals(nextTaskBeforeRestart, restartedSession.state.value.nextTask)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // --- 6. User isolation (Guest vs signed-in Google UID) ---

    @Test
    fun userIsolation_guestAndSignedInUsersNeverShareProgress() {
        val tempDir = Files.createTempDirectory("travel_isolation").toFile()
        try {
            val pkg = loadRealTravelCase()
            val guestController = createController(tempDir, userKey = "guest")
            completeStage1(guestController, pkg)
            guestController.askStakeholderQuestion("S1", "What happens to the customer during the booking payment wait?")
            guestController.addEvidenceNote(
                entryType = EvidenceEntryType.ASSUMPTION,
                text = "Guest-only assumption note",
                source = "Guest session"
            )

            // Signed-in user starts completely fresh
            val signedInController = createController(tempDir, userKey = "google_uid_abc")
            assertFalse(signedInController.state.value.progress.stage1Verified)
            assertEquals(1, signedInController.state.value.progress.activeStage)
            assertTrue(signedInController.state.value.progress.unlockedEvidenceIds.isEmpty())
            assertTrue(signedInController.state.value.progress.notesAndEvidence.isEmpty())

            // Mutate signed-in user and switch back to Guest
            signedInController.updateProblemStatement("Signed-in user unique draft problem statement.")
            signedInController.switchUser("guest")
            assertTrue(signedInController.state.value.progress.stage1Verified)
            assertEquals(1, signedInController.state.value.progress.notesAndEvidence.size)
            assertEquals("Guest-only assumption note", signedInController.state.value.progress.notesAndEvidence.first().text)

            // Switch back to signed-in user: its own draft is intact
            signedInController.switchUser("google_uid_abc")
            assertEquals(
                "Signed-in user unique draft problem statement.",
                signedInController.state.value.progress.problemStatement
            )
            assertFalse(signedInController.state.value.progress.stage1Verified)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // --- 7. Project switching isolation & duplicate XP prevention ---

    @Test
    fun projectSwitchingIsolation_travelCaseWritesOnlyToDedicatedFile() {
        val tempDir = Files.createTempDirectory("travel_project_isolation").toFile()
        try {
            val pkg = loadRealTravelCase()
            val controller = createController(tempDir, userKey = "guest")
            completeStage1(controller, pkg)

            val files = tempDir.listFiles().orEmpty().map { it.name }
            assertEquals(listOf("guest_travel-booking-01.json"), files)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun duplicateXpPrevention_awardsStage1AndStage2XpOnceEvenAcrossRestart() {
        val tempDir = Files.createTempDirectory("travel_xp_once").toFile()
        try {
            val pkg = loadRealTravelCase()
            var totalXp = 0
            val controller = createController(tempDir, userKey = "xp_user", onAwardXp = { totalXp += it })

            // Stage 1 verified twice -> XP awarded once (30)
            completeStage1(controller, pkg)
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP, totalXp)
            controller.verifyStage1Discovery()
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP, totalXp)

            // Restart and verify Stage 1 again -> still 30
            val restarted = createController(tempDir, userKey = "xp_user", onAwardXp = { totalXp += it })
            restarted.verifyStage1Discovery()
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP, totalXp)

            // Complete Stage 2 and verify twice -> XP awarded once (+40 = 70)
            restarted.askStakeholderQuestion("S1", "What happens to the customer during the booking payment wait?")
            restarted.askStakeholderQuestion("S2", "When may we capture payment funds?")
            restarted.askStakeholderQuestion("S3", "What can the legacy supplier API lock?")
            restarted.askStakeholderQuestion("S4", "How much manual email work does Support handle?")
            restarted.addEvidenceNote(EvidenceEntryType.FACT, "Spinner blocks customer.", "Asha Patel", "Wait?", "E03")
            restarted.addEvidenceNote(EvidenceEntryType.FACT, "API cannot lock.", "Leo Brooks", "Lock?", "E05")
            restarted.updateStakeholderSummary("S1", "Customers drop when status is unclear.")
            restarted.updateStakeholderSummary("S2", "No capture before both allocations.")
            restarted.updateStakeholderSummary("S3", "Legacy API cannot lock resources.")
            restarted.updateStakeholderSummary("S4", "Retyping emails consumes support hours.")
            restarted.placeStakeholderOnGrid("S1", PowerInterestQuadrant.MANAGE_CLOSELY)
            restarted.placeStakeholderOnGrid("S2", PowerInterestQuadrant.KEEP_SATISFIED)
            restarted.placeStakeholderOnGrid("S3", PowerInterestQuadrant.MANAGE_CLOSELY)
            restarted.placeStakeholderOnGrid("S4", PowerInterestQuadrant.KEEP_INFORMED)

            restarted.verifyStage2Interviews()
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP + GuidedTravelDialogueEngine.STAGE2_XP, totalXp)
            restarted.verifyStage2Interviews()
            assertEquals(GuidedTravelDialogueEngine.STAGE1_XP + GuidedTravelDialogueEngine.STAGE2_XP, totalXp)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
