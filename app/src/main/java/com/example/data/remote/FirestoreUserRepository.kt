package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.BAProject
import com.example.data.model.BAQuestStorageState
import com.example.data.model.BARank
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectDifficulty
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.RequirementHistoryEntry
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StoryPriority
import com.example.data.model.ThemePreference
import com.example.data.model.UserStory
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Typed Firestore document representation of `/users/{userId}`.
 * Owns personal Google account identity, XP, Level Badges (10..100), and preferences.
 */
@Keep
@IgnoreExtraProperties
data class UserProfileSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "BA Practitioner",
    val email: String? = null,
    val photoUrl: String? = null,
    val totalXp: Long = 0L,
    val unlockedMilestoneLevels: List<Long> = emptyList(),
    val questPassed: Boolean = false,
    val activeProjectId: String? = null,
    val mentorModeEnabled: Boolean = true,
    val autoSpeakEnabled: Boolean = true,
    val themePreference: String = ThemePreference.SYSTEM.name,
    val personaVoicePitchOverrides: Map<String, Double> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toThemePreference(): ThemePreference =
        ThemePreference.entries.firstOrNull { it.name == themePreference } ?: ThemePreference.SYSTEM

    fun toUnlockedLevelInts(): List<Int> =
        unlockedMilestoneLevels.map { it.toInt() }.distinct().sorted()

    fun toPitchOverrideFloats(): Map<String, Float> =
        personaVoicePitchOverrides.mapValues { (_, v) -> v.toFloat() }
}

/**
 * Multi-user isolated Firestore repository for BA Quest personal user profiles,
 * complete project history, and quiz attempt records.
 *
 * Always targets the provisioned named Firestore database (`R.string.firestore_database_id`).
 */
class FirestoreUserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun projectsCol(uid: String) = userDoc(uid).collection("projects")
    private fun quizAttemptsCol(uid: String) = userDoc(uid).collection("quizAttempts")

    // --- Real-time Streams ---

    fun observeUserProfile(userId: String): Flow<UserProfileSnapshot?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            UserProfileSnapshot::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProjects(userId: String): Flow<List<BAProject>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            projectsCol(userId)
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents.mapNotNull { doc ->
                        parseProjectDocument(doc)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeQuizAttempts(userId: String): Flow<List<QuizAttempt>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/quizAttempts"
        emitAll(
            quizAttemptsCol(userId)
                .orderBy("completedAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents.mapNotNull { doc ->
                        parseQuizAttemptDocument(doc)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile Bootstrap & Identity Sync ---

    /**
     * Ensures `/users/{uid}` exists before any subcollection writes.
     * On first-ever sign-in, optionally seeds from local pre-auth progress if present so
     * users never lose work when linking their Google account.
     */
    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        photoUrl: String?,
        localSeedState: BAQuestStorageState? = null
    ): Result<Boolean> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val safeDisplayName = displayName.trim().ifEmpty { "BA Practitioner" }.take(100)
            val safeEmail = email?.trim()?.takeIf { it.isNotEmpty() }?.take(254)
            val safePhotoUrl = photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)

            val existingSnap = ref.get().await()
            if (!existingSnap.exists()) {
                val seedXp = (localSeedState?.totalXp ?: 0).coerceIn(0, 10_000_000)
                val seedBadges = localSeedState?.unlockedMilestoneLevels
                    .orEmpty()
                    .distinct()
                    .sorted()
                    .take(20)
                    .map { it.toLong() }
                val seedQuestPassed = (localSeedState?.hasPassedBAQuest == true) ||
                    BARank.fromXp(seedXp).isQuestPassed
                val seedActiveId = localSeedState?.activeProjectId
                    ?.takeIf { isValidFirestoreId(it) }
                val seedPitches = localSeedState?.personaVoicePitchOverrides
                    .orEmpty()
                    .entries
                    .take(10)
                    .associate { (k, v) -> k to v.toDouble() }

                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeDisplayName)
                    if (safeEmail != null) put("email", safeEmail)
                    if (safePhotoUrl != null) put("photoUrl", safePhotoUrl)
                    put("totalXp", seedXp.toLong())
                    put("unlockedMilestoneLevels", seedBadges)
                    put("questPassed", seedQuestPassed)
                    if (seedActiveId != null) put("activeProjectId", seedActiveId)
                    put("mentorModeEnabled", localSeedState?.mentorModeEnabled ?: true)
                    put("autoSpeakEnabled", localSeedState?.autoSpeakEnabled ?: true)
                    put(
                        "themePreference",
                        (localSeedState?.themePreference ?: ThemePreference.SYSTEM).name
                    )
                    put("personaVoicePitchOverrides", seedPitches)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()

                // Migrate any local pre-sign-in projects & quiz attempts into the user's cloud history
                localSeedState?.projects.orEmpty().forEach { localProj ->
                    if (isValidFirestoreId(localProj.id)) {
                        createProject(localProj)
                    }
                }
                localSeedState?.quizAttempts.orEmpty().take(20).forEach { localAttempt ->
                    if (isValidFirestoreId(localAttempt.id) && isValidFirestoreId(localAttempt.projectId)) {
                        recordQuizAttempt(localAttempt)
                    }
                }
                Result.success(true)
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", safeDisplayName)
                    if (safeEmail != null) put("email", safeEmail)
                    if (safePhotoUrl != null) put("photoUrl", safePhotoUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updates).await()
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Profile Mutations (Level Badges & XP strictly on User Profile) ---

    suspend fun updateUserProgression(
        totalXp: Int,
        unlockedMilestoneLevels: List<Int>,
        questPassed: Boolean,
        activeProjectId: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val updates = buildMap<String, Any> {
                put("totalXp", totalXp.coerceIn(0, 10_000_000).toLong())
                put(
                    "unlockedMilestoneLevels",
                    unlockedMilestoneLevels.distinct().sorted().take(20).map { it.toLong() }
                )
                put("questPassed", questPassed)
                if (activeProjectId != null && isValidFirestoreId(activeProjectId)) {
                    put("activeProjectId", activeProjectId)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        activeProjectId: String? = null,
        mentorModeEnabled: Boolean? = null,
        autoSpeakEnabled: Boolean? = null,
        themePreference: ThemePreference? = null,
        personaVoicePitchOverrides: Map<String, Float>? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val updates = buildMap<String, Any> {
                if (activeProjectId != null && isValidFirestoreId(activeProjectId)) {
                    put("activeProjectId", activeProjectId)
                }
                if (mentorModeEnabled != null) put("mentorModeEnabled", mentorModeEnabled)
                if (autoSpeakEnabled != null) put("autoSpeakEnabled", autoSpeakEnabled)
                if (themePreference != null) put("themePreference", themePreference.name)
                if (personaVoicePitchOverrides != null) {
                    put(
                        "personaVoicePitchOverrides",
                        personaVoicePitchOverrides.entries
                            .take(10)
                            .associate { (k, v) -> k to v.toDouble() }
                    )
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (updates.size <= 1) return Result.success(Unit)
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Project History Mutations ---

    suspend fun createProject(project: BAProject): Result<Unit> {
        var path = "users/unauthenticated/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(isValidFirestoreId(project.id)) { "Invalid project ID: ${project.id}" }
            val ref = projectsCol(uid).document(project.id)
            path = ref.path
            val payload = serializeProjectForCreate(uid, project)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProjectWorkspace(project: BAProject): Result<Unit> {
        var path = "users/unauthenticated/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(isValidFirestoreId(project.id)) { "Invalid project ID: ${project.id}" }
            val ref = projectsCol(uid).document(project.id)
            path = ref.path
            val updates = mapOf(
                "userStories" to serializeUserStories(project.userStories),
                "chatsByPersona" to serializeChatsByPersona(project.chatsByPersona),
                "roundtableMessages" to serializeChatMessages(project.roundtableMessages.takeLast(200)),
                "analysisWorkspace" to serializeAnalysisWorkspace(project.analysisWorkspace),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/unauthenticated/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(isValidFirestoreId(projectId)) { "Invalid project ID: $projectId" }
            val ref = projectsCol(uid).document(projectId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Quiz Attempt Mutations ---

    suspend fun recordQuizAttempt(attempt: QuizAttempt): Result<Unit> {
        var path = "users/unauthenticated/quizAttempts/${attempt.id}"
        return try {
            val uid = requireUserId()
            require(isValidFirestoreId(attempt.id)) { "Invalid attempt ID: ${attempt.id}" }
            require(isValidFirestoreId(attempt.projectId)) { "Invalid project ID: ${attempt.projectId}" }
            val totalQuestions = attempt.totalQuestions.coerceIn(1, 50)
            val safeScore = attempt.score.coerceIn(0, totalQuestions)
            val ref = quizAttemptsCol(uid).document(attempt.id)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "projectId" to attempt.projectId,
                "projectTitle" to attempt.projectTitle.trim().ifEmpty { "BA Project" }.take(200),
                "score" to safeScore.toLong(),
                "totalQuestions" to totalQuestions.toLong(),
                "xpEarned" to attempt.xpEarned.coerceIn(0, 5000).toLong(),
                "completedAtMillis" to attempt.completedAtMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Native Map Serialization (Zero JSON strings, strict parity with firestore.rules) ---

    private fun serializeProjectForCreate(uid: String, project: BAProject): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "title" to project.title.trim().ifEmpty { "BA Project" }.take(200),
            "companyName" to project.companyName.trim().ifEmpty { "Client Org" }.take(150),
            "domain" to project.domain.trim().ifEmpty { "SaaS" }.take(80),
            "summary" to project.summary.trim().ifEmpty { "BA project simulation." }.take(2000),
            "businessGoal" to project.businessGoal.trim().ifEmpty { "Deliver business value." }.take(1500),
            "constraints" to project.constraints.take(20).map { it.take(300) },
            "keyMetrics" to project.keyMetrics.take(20).map { it.take(300) },
            "difficultyTier" to project.difficultyTier.coerceIn(1, 5).toLong(),
            "difficultyLabel" to project.difficultyLabel.trim().ifEmpty { "Starter" }.take(60),
            "userStories" to serializeUserStories(project.userStories),
            "chatsByPersona" to serializeChatsByPersona(project.chatsByPersona),
            "roundtableMessages" to serializeChatMessages(project.roundtableMessages.takeLast(200)),
            "stakeholderInsights" to project.stakeholderInsights.entries
                .take(10)
                .associate { (k, list) -> k to list.take(10).map { it.take(300) } },
            "bundledQuiz" to serializeQuizQuestions(project.bundledQuiz),
            "analysisWorkspace" to serializeAnalysisWorkspace(project.analysisWorkspace),
            "createdAtMillis" to project.createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun serializeUserStories(stories: List<UserStory>): List<Map<String, Any>> =
        stories.take(50).map { story ->
            mapOf(
                "id" to story.id,
                "code" to story.code,
                "title" to story.title.take(200),
                "description" to story.description.take(1000),
                "acceptanceCriteria" to story.acceptanceCriteria.take(20).map { it.take(300) },
                "priority" to story.priority.name,
                "storyPoints" to story.storyPoints.toLong(),
                "column" to story.column.name
            )
        }

    private fun serializeChatsByPersona(
        chatsByPersona: Map<String, List<ChatMessage>>
    ): Map<String, List<Map<String, Any>>> =
        chatsByPersona.entries.take(10).associate { (personaKey, messages) ->
            personaKey to serializeChatMessages(messages.takeLast(100))
        }

    private fun serializeChatMessages(messages: List<ChatMessage>): List<Map<String, Any>> =
        messages.map { msg ->
            buildMap {
                put("id", msg.id)
                put("sender", msg.sender.name)
                put("personaKey", msg.personaKey)
                put("text", msg.text.take(2000))
                if (!msg.mentorTip.isNullOrBlank()) put("mentorTip", msg.mentorTip.take(500))
                put("timestampMillis", msg.timestampMillis)
                put("decisionPinned", msg.isDecisionPinned)
                if (!msg.decisionNote.isNullOrBlank()) put("decisionNote", msg.decisionNote.take(500))
                if (!msg.moodTag.isNullOrBlank()) put("moodTag", msg.moodTag.take(60))
            }
        }

    private fun serializeQuizQuestions(questions: List<QuizQuestion>): List<Map<String, Any>> =
        questions.take(30).map { q ->
            mapOf(
                "id" to q.id,
                "question" to q.question.take(500),
                "options" to q.options.take(6).map { it.take(250) },
                "correctIndex" to q.correctIndex.toLong(),
                "explanation" to q.explanation.take(600),
                "baTopic" to q.baTopic.take(100)
            )
        }

    private fun serializeAnalysisWorkspace(ws: ProjectAnalysisWorkspace): Map<String, Any> =
        mapOf(
            "requirementStatuses" to ws.requirementStatuses.mapValues { (_, v) -> v.name },
            "storyMoscowRatings" to ws.storyMoscowRatings.mapValues { (_, v) -> v.name },
            "problemStatementNote" to ws.problemStatementNote.take(2000),
            "riskAndAssumptionNote" to ws.riskAndAssumptionNote.take(2000),
            "requirementsConfirmed" to ws.isRequirementsConfirmed,
            "confirmedAtMillis" to (ws.confirmedAtMillis ?: 0L),
            "completedLifecycleSteps" to ws.completedLifecycleSteps.distinct().take(40),
            "lifecycleDecisionAnswers" to ws.lifecycleDecisionAnswers.mapValues { (_, v) -> v.toLong() },
            "lifecycleUserNotes" to ws.lifecycleUserNotes.mapValues { (_, v) -> v.take(1000) },
            "lifecycleLabData" to ws.lifecycleLabData.mapValues { (_, v) -> v.take(500) },
            "awardedXpEventIds" to ws.awardedXpEventIds.distinct().takeLast(120).map { it.take(80) },
            "requirementHistory" to ws.requirementHistory.takeLast(60).map { entry ->
                mapOf(
                    "id" to entry.id.take(64),
                    "requirementId" to entry.requirementId.take(80),
                    "previousStatus" to entry.previousStatus.take(40),
                    "newStatus" to entry.newStatus.take(40),
                    "actor" to entry.actor.take(60),
                    "note" to entry.note.take(240),
                    "version" to entry.version.toLong(),
                    "timestampMillis" to entry.timestampMillis.coerceAtLeast(0L)
                )
            }
        )

    // --- Type-Safe Deserialization (Number coercion, enum fallback, ESTIMATE timestamps) ---

    @Suppress("UNCHECKED_CAST")
    private fun parseProjectDocument(doc: DocumentSnapshot): BAProject? {
        val data = doc.data ?: return null
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val companyName = (data["companyName"] as? String) ?: "Client Org"
        val domain = (data["domain"] as? String) ?: "SaaS"
        val summary = (data["summary"] as? String) ?: ""
        val businessGoal = (data["businessGoal"] as? String) ?: ""
        val constraints = (data["constraints"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val keyMetrics = (data["keyMetrics"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val difficultyTier = ((data["difficultyTier"] as? Number)?.toInt() ?: 1).coerceIn(1, 5)
        val difficultyLabel = (data["difficultyLabel"] as? String)
            ?: ProjectDifficulty.fromTier(difficultyTier).label
        val createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()
            ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time
            ?: System.currentTimeMillis()

        val stories = (data["userStories"] as? List<*>)
            ?.mapNotNull { raw -> parseUserStory(raw as? Map<String, Any?>) }
            .orEmpty()

        val rawChats = data["chatsByPersona"] as? Map<*, *>
        val chatsByPersona = rawChats?.entries?.mapNotNull { (key, value) ->
            val personaKey = key as? String ?: return@mapNotNull null
            val msgs = (value as? List<*>)
                ?.mapNotNull { parseChatMessage(it as? Map<String, Any?>) }
                .orEmpty()
            personaKey to msgs
        }?.toMap().orEmpty()

        val roundtableMessages = (data["roundtableMessages"] as? List<*>)
            ?.mapNotNull { parseChatMessage(it as? Map<String, Any?>) }
            .orEmpty()

        val rawInsights = data["stakeholderInsights"] as? Map<*, *>
        val stakeholderInsights = rawInsights?.entries?.mapNotNull { (key, value) ->
            val personaKey = key as? String ?: return@mapNotNull null
            val list = (value as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            personaKey to list
        }?.toMap().orEmpty()

        val bundledQuiz = (data["bundledQuiz"] as? List<*>)
            ?.mapNotNull { parseQuizQuestion(it as? Map<String, Any?>) }
            .orEmpty()

        val analysisWorkspace = parseAnalysisWorkspace(data["analysisWorkspace"] as? Map<String, Any?>)

        return BAProject(
            id = doc.id,
            title = title,
            companyName = companyName,
            domain = domain,
            summary = summary,
            businessGoal = businessGoal,
            constraints = constraints,
            keyMetrics = keyMetrics,
            createdAtMillis = createdAtMillis,
            userStories = stories,
            chatsByPersona = chatsByPersona,
            roundtableMessages = roundtableMessages,
            stakeholderInsights = stakeholderInsights,
            bundledQuiz = bundledQuiz,
            difficultyTier = difficultyTier,
            difficultyLabel = difficultyLabel,
            analysisWorkspace = analysisWorkspace
        )
    }

    private fun parseUserStory(map: Map<String, Any?>?): UserStory? {
        if (map == null) return null
        val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val code = (map["code"] as? String) ?: "US-01"
        val title = (map["title"] as? String) ?: return null
        val description = (map["description"] as? String) ?: ""
        val criteria = (map["acceptanceCriteria"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val priorityRaw = map["priority"] as? String
        val priority = StoryPriority.entries.firstOrNull { it.name == priorityRaw } ?: StoryPriority.MEDIUM
        val points = (map["storyPoints"] as? Number)?.toInt() ?: 3
        val columnRaw = map["column"] as? String
        val column = KanbanColumn.entries.firstOrNull { it.name == columnRaw } ?: KanbanColumn.BACKLOG
        return UserStory(
            id = id,
            code = code,
            title = title,
            description = description,
            acceptanceCriteria = criteria,
            priority = priority,
            storyPoints = points,
            column = column
        )
    }

    private fun parseChatMessage(map: Map<String, Any?>?): ChatMessage? {
        if (map == null) return null
        val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val senderRaw = map["sender"] as? String
        val sender = MessageSender.entries.firstOrNull { it.name == senderRaw } ?: MessageSender.STAKEHOLDER
        val personaKey = (map["personaKey"] as? String) ?: "BUSINESS_STAKEHOLDER"
        val text = (map["text"] as? String) ?: ""
        val mentorTip = map["mentorTip"] as? String
        val timestampMillis = (map["timestampMillis"] as? Number)?.toLong() ?: 0L
        val pinned = (map["decisionPinned"] as? Boolean)
            ?: (map["isDecisionPinned"] as? Boolean)
            ?: false
        val decisionNote = map["decisionNote"] as? String
        val moodTag = map["moodTag"] as? String
        return ChatMessage(
            id = id,
            sender = sender,
            personaKey = personaKey,
            text = text,
            mentorTip = mentorTip,
            timestampMillis = timestampMillis,
            isDecisionPinned = pinned,
            decisionNote = decisionNote,
            moodTag = moodTag
        )
    }

    private fun parseQuizQuestion(map: Map<String, Any?>?): QuizQuestion? {
        if (map == null) return null
        val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val question = (map["question"] as? String) ?: return null
        val options = (map["options"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        if (options.isEmpty()) return null
        val correctIndex = ((map["correctIndex"] as? Number)?.toInt() ?: 0)
            .coerceIn(0, options.lastIndex)
        val explanation = (map["explanation"] as? String) ?: ""
        val baTopic = (map["baTopic"] as? String) ?: "Business Analysis"
        return QuizQuestion(
            id = id,
            question = question,
            options = options,
            correctIndex = correctIndex,
            explanation = explanation,
            baTopic = baTopic
        )
    }

    private fun parseAnalysisWorkspace(map: Map<String, Any?>?): ProjectAnalysisWorkspace {
        if (map == null) return ProjectAnalysisWorkspace()
        val rawStatuses = map["requirementStatuses"] as? Map<*, *>
        val statuses = rawStatuses?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val raw = v as? String ?: return@mapNotNull null
            val status = RequirementReviewStatus.entries.firstOrNull { it.name == raw }
                ?: RequirementReviewStatus.PENDING
            key to status
        }?.toMap().orEmpty()

        val rawMoscow = map["storyMoscowRatings"] as? Map<*, *>
        val moscow = rawMoscow?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val raw = v as? String ?: return@mapNotNull null
            val priority = MoSCoWPriority.entries.firstOrNull { it.name == raw } ?: return@mapNotNull null
            key to priority
        }?.toMap().orEmpty()

        val problemNote = (map["problemStatementNote"] as? String) ?: ""
        val riskNote = (map["riskAndAssumptionNote"] as? String) ?: ""
        val confirmed = (map["requirementsConfirmed"] as? Boolean)
            ?: (map["isRequirementsConfirmed"] as? Boolean)
            ?: false
        val confirmedAtRaw = (map["confirmedAtMillis"] as? Number)?.toLong() ?: 0L
        val completedSteps = (map["completedLifecycleSteps"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.distinct()
            .orEmpty()
        val rawDecisions = map["lifecycleDecisionAnswers"] as? Map<*, *>
        val decisions = rawDecisions?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val idx = (v as? Number)?.toInt() ?: return@mapNotNull null
            key to idx
        }?.toMap().orEmpty()
        val rawNotes = map["lifecycleUserNotes"] as? Map<*, *>
        val notes = rawNotes?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val note = v as? String ?: return@mapNotNull null
            key to note
        }?.toMap().orEmpty()
        val rawLab = map["lifecycleLabData"] as? Map<*, *>
        val labData = rawLab?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val value = v as? String ?: return@mapNotNull null
            key to value
        }?.toMap().orEmpty()

        val awardedXpEventIds = (map["awardedXpEventIds"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.distinct()
            .orEmpty()
        @Suppress("UNCHECKED_CAST")
        val requirementHistory = (map["requirementHistory"] as? List<*>)
            ?.mapNotNull { raw ->
                val entryMap = raw as? Map<String, Any?> ?: return@mapNotNull null
                val reqId = (entryMap["requirementId"] as? String)?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                RequirementHistoryEntry(
                    id = (entryMap["id"] as? String)?.takeIf { it.isNotBlank() }
                        ?: java.util.UUID.randomUUID().toString(),
                    requirementId = reqId,
                    previousStatus = (entryMap["previousStatus"] as? String) ?: RequirementReviewStatus.PENDING.name,
                    newStatus = (entryMap["newStatus"] as? String) ?: RequirementReviewStatus.PENDING.name,
                    actor = (entryMap["actor"] as? String) ?: "Learner BA",
                    note = (entryMap["note"] as? String) ?: "",
                    version = ((entryMap["version"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                    timestampMillis = (entryMap["timestampMillis"] as? Number)?.toLong() ?: 0L
                )
            }
            .orEmpty()

        return ProjectAnalysisWorkspace(
            requirementStatuses = statuses,
            storyMoscowRatings = moscow,
            problemStatementNote = problemNote,
            riskAndAssumptionNote = riskNote,
            isRequirementsConfirmed = confirmed,
            confirmedAtMillis = confirmedAtRaw.takeIf { it > 0L },
            completedLifecycleSteps = completedSteps,
            lifecycleDecisionAnswers = decisions,
            lifecycleUserNotes = notes,
            lifecycleLabData = labData,
            awardedXpEventIds = awardedXpEventIds,
            requirementHistory = requirementHistory
        )
    }

    private fun parseQuizAttemptDocument(doc: DocumentSnapshot): QuizAttempt? {
        val data = doc.data ?: return null
        val projectId = (data["projectId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val projectTitle = (data["projectTitle"] as? String) ?: "BA Project"
        val score = (data["score"] as? Number)?.toInt() ?: 0
        val totalQuestions = ((data["totalQuestions"] as? Number)?.toInt() ?: 5).coerceAtLeast(1)
        val xpEarned = (data["xpEarned"] as? Number)?.toInt() ?: 0
        val completedAtMillis = (data["completedAtMillis"] as? Number)?.toLong()
            ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time
            ?: System.currentTimeMillis()
        return QuizAttempt(
            id = doc.id,
            projectId = projectId,
            projectTitle = projectTitle,
            score = score.coerceIn(0, totalQuestions),
            totalQuestions = totalQuestions,
            xpEarned = xpEarned,
            completedAtMillis = completedAtMillis
        )
    }

    private fun isValidFirestoreId(id: String): Boolean =
        id.isNotBlank() && id.length <= 128 && VALID_ID_REGEX.matches(id)

    private companion object {
        val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    }
}
