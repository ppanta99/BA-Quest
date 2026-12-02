package com.example.ui.voice

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.model.StakeholderPersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "MeetingVoiceController"

const val MIN_VOICE_PITCH = 0.60f
const val MAX_VOICE_PITCH = 1.60f

val MAX_CONTRAST_VOICE_PITCHES: Map<String, Float> = mapOf(
    StakeholderPersona.BUSINESS_STAKEHOLDER.name to 1.18f,
    StakeholderPersona.PRODUCT_OWNER.name to 0.70f,
    StakeholderPersona.SOFTWARE_DEVELOPER.name to 1.42f,
    StakeholderPersona.QA_TESTER.name to 0.84f
)

fun clampVoicePitch(pitch: Float): Float {
    val clamped = pitch.coerceIn(MIN_VOICE_PITCH, MAX_VOICE_PITCH)
    return (clamped * 100f).roundToInt() / 100f
}

fun pitchToneLabel(pitch: Float): String = when {
    pitch < 0.80f -> "Deep"
    pitch < 0.95f -> "Warm"
    pitch <= 1.12f -> "Natural"
    pitch <= 1.30f -> "Bright"
    else -> "High"
}

fun formatPitchMultiplier(pitch: Float): String =
    String.format(Locale.US, "%.2fx", clampVoicePitch(pitch))

fun resolveEffectivePitch(
    persona: StakeholderPersona,
    customOverrides: Map<String, Float>,
    hasDistinctDeviceVoices: Boolean,
    sharedWithAnother: Boolean = false
): Float {
    val override = customOverrides[persona.name]
    if (override != null) {
        return clampVoicePitch(override)
    }
    val profile = voiceProfileFor(persona)
    return if (sharedWithAnother || !hasDistinctDeviceVoices) {
        profile.fallbackPitch
    } else {
        profile.distinctPitch
    }
}

data class StakeholderVoiceProfile(
    val voiceTag: String,
    val distinctPitch: Float,
    val fallbackPitch: Float,
    val speechRate: Float,
    val preferFemale: Boolean,
    val preferredCountries: List<String>,
    val sampleGreeting: String
)

fun voiceProfileFor(persona: StakeholderPersona): StakeholderVoiceProfile = when (persona) {
    StakeholderPersona.BUSINESS_STAKEHOLDER -> StakeholderVoiceProfile(
        voiceTag = "Executive · Warm",
        distinctPitch = 1.02f,
        fallbackPitch = 1.08f,
        speechRate = 0.99f,
        preferFemale = true,
        preferredCountries = listOf("US", "GB"),
        sampleGreeting = "Hey, I'm Elena Vance, VP of Operations. Glad we're sitting down — let's make sure this launch actually moves the needle for the business."
    )
    StakeholderPersona.PRODUCT_OWNER -> StakeholderVoiceProfile(
        voiceTag = "Friendly · Grounded",
        distinctPitch = 0.94f,
        fallbackPitch = 0.87f,
        speechRate = 0.95f,
        preferFemale = false,
        preferredCountries = listOf("US", "CA", "GB"),
        sampleGreeting = "Hey there, I'm Marcus Chen, your Product Owner. Honestly, I'm excited to shape a clean MVP with you — where do you want to kick off?"
    )
    StakeholderPersona.SOFTWARE_DEVELOPER -> StakeholderVoiceProfile(
        voiceTag = "Candid · Crisp",
        distinctPitch = 1.05f,
        fallbackPitch = 1.13f,
        speechRate = 1.02f,
        preferFemale = true,
        preferredCountries = listOf("IN", "GB", "AU", "US"),
        sampleGreeting = "Hey, I'm Priya Nair on the engineering side. Good to meet you — let's talk through the real technical trade-offs before we commit to code."
    )
    StakeholderPersona.QA_TESTER -> StakeholderVoiceProfile(
        voiceTag = "Calm · Observant",
        distinctPitch = 0.96f,
        fallbackPitch = 0.91f,
        speechRate = 0.92f,
        preferFemale = false,
        preferredCountries = listOf("GB", "AU", "US"),
        sampleGreeting = "Hello! Devon Brooks from QA here. I'm already looking out for the sneaky edge cases — walk me through what you're planning."
    )
}

data class SpokenTurn(
    val messageId: String,
    val persona: StakeholderPersona,
    val text: String,
    val mood: StakeholderMood? = null
)

data class VoiceUiState(
    val isTtsReady: Boolean = false,
    val speakingMessageId: String? = null,
    val speakingPersona: StakeholderPersona? = null,
    val speakingMoodLabel: String? = null,
    val queuePosition: Int = 0,
    val queueTotal: Int = 0,
    val distinctVoicesAssignedCount: Int = 0,
    val totalAvailableVoices: Int = 0,
    val hasDistinctDeviceVoices: Boolean = false,
    val assignedVoiceLabels: Map<String, String> = emptyMap(),
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val voiceStatusError: String? = null
)

private data class QueuedClauseStep(
    val turnMessageId: String,
    val persona: StakeholderPersona,
    val utteranceId: String,
    val clause: SpokenClause,
    val isLastClauseOfTurn: Boolean
)

class MeetingVoiceController(private val context: Context) {

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingTurns = ArrayDeque<SpokenTurn>()
    private val pendingClauses = ArrayDeque<QueuedClauseStep>()
    private val assignedVoices = mutableMapOf<StakeholderPersona, Voice>()
    private var rankedEnglishVoices: List<Voice> = emptyList()
    private var customPitchOverrides: Map<String, Float> = emptyMap()
    private var hasDistinctDeviceVoices = false
    private var activeScheduledRunnable: Runnable? = null
    private var activeClauseUtteranceId: String? = null
    private var activeClausePauseAfterMs: Long = 0L
    private var activeClauseIsLastOfTurn: Boolean = true
    private var activeTurnBasePitch: Float = 1.0f
    private var activeTurnBaseRate: Float = 1.0f

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var onFinalTranscriptCallback: ((String) -> Unit)? = null
    private var onPartialTranscriptCallback: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun hasActiveInternet(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val result = engine.setLanguage(Locale.US)
                    val ok = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    if (ok) {
                        assignDistinctHumanVoices(engine)
                    }
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                handleClauseFinished(utteranceId)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                handleClauseFinished(utteranceId)
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post {
                                handleClauseFinished(utteranceId)
                            }
                        }
                    })
                    publishVoiceMetadata(isTtsReady = ok)
                } else {
                    Log.w(TAG, "TextToSpeech initialization failed with status $status")
                    _state.value = _state.value.copy(isTtsReady = false)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    private fun publishVoiceMetadata(isTtsReady: Boolean = _state.value.isTtsReady) {
        val uniqueVoices = assignedVoices.values.map { it.name }.toSet().size
        val labels = StakeholderPersona.entries.associate { persona ->
            val v = assignedVoices[persona]
            val label = if (v != null) {
                HumanSpeechProsody.friendlyVoiceLabel(
                    voiceName = v.name,
                    localeCountry = v.locale?.country.orEmpty(),
                    quality = v.quality,
                    isNetwork = v.isNetworkConnectionRequired
                )
            } else {
                voiceProfileFor(persona).voiceTag
            }
            persona.name to label
        }
        _state.value = _state.value.copy(
            isTtsReady = isTtsReady,
            distinctVoicesAssignedCount = uniqueVoices,
            totalAvailableVoices = rankedEnglishVoices.size,
            hasDistinctDeviceVoices = uniqueVoices >= 2,
            assignedVoiceLabels = labels
        )
    }

    /**
     * Scans installed English voices on the device and assigns each stakeholder persona
     * the highest-naturalness human/neural [Voice] matching their gender & accent profile.
     */
    private fun assignDistinctHumanVoices(engine: TextToSpeech) {
        assignedVoices.clear()
        val online = hasActiveInternet()
        val allVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val englishVoices = allVoices
            .filter { voice ->
                voice.locale?.language.equals("en", ignoreCase = true) &&
                    !voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) &&
                    (online || !voice.isNetworkConnectionRequired)
            }
            .sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenByDescending { online && it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )

        rankedEnglishVoices = englishVoices
        if (englishVoices.isEmpty()) {
            hasDistinctDeviceVoices = false
            return
        }

        val usedVoiceNames = mutableSetOf<String>()

        for (persona in StakeholderPersona.entries) {
            val profile = voiceProfileFor(persona)
            val unusedPool = englishVoices.filterNot { it.name in usedVoiceNames }
            val candidatePool = unusedPool.ifEmpty { englishVoices }

            val bestVoice = candidatePool.maxByOrNull { voice ->
                HumanSpeechProsody.scoreHumanVoiceQuality(
                    voiceName = voice.name,
                    localeCountry = voice.locale?.country.orEmpty(),
                    quality = voice.quality,
                    isNetwork = voice.isNetworkConnectionRequired,
                    preferFemale = profile.preferFemale,
                    preferredCountries = profile.preferredCountries,
                    hasInternet = online
                )
            }
            if (bestVoice != null) {
                assignedVoices[persona] = bestVoice
                usedVoiceNames.add(bestVoice.name)
            }
        }

        hasDistinctDeviceVoices = usedVoiceNames.size >= 2
    }

    /**
     * Lets the user cycle to the next natural human voice installed on their device for
     * a specific stakeholder and immediately hear a live sample.
     */
    fun cyclePersonaVoice(persona: StakeholderPersona) {
        if (rankedEnglishVoices.size <= 1) {
            previewPersonaVoice(persona, forceRestart = true)
            return
        }
        val profile = voiceProfileFor(persona)
        val online = hasActiveInternet()
        val sortedForPersona = rankedEnglishVoices.sortedByDescending { voice ->
            HumanSpeechProsody.scoreHumanVoiceQuality(
                voiceName = voice.name,
                localeCountry = voice.locale?.country.orEmpty(),
                quality = voice.quality,
                isNetwork = voice.isNetworkConnectionRequired,
                preferFemale = profile.preferFemale,
                preferredCountries = profile.preferredCountries,
                hasInternet = online
            )
        }
        val currentVoice = assignedVoices[persona]
        val currentIdx = sortedForPersona.indexOfFirst { it.name == currentVoice?.name }
        val nextVoice = sortedForPersona[(currentIdx + 1) % sortedForPersona.size]
        assignedVoices[persona] = nextVoice
        hasDistinctDeviceVoices = assignedVoices.values.map { it.name }.toSet().size >= 2
        publishVoiceMetadata()
        previewPersonaVoice(persona, forceRestart = true)
    }

    fun createInstallVoicesIntent(): Intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)

    fun updateCustomPitchOverrides(overrides: Map<String, Float>) {
        customPitchOverrides = overrides.mapValues { (_, v) -> clampVoicePitch(v) }
    }

    fun effectivePitchFor(persona: StakeholderPersona): Float {
        val assigned = assignedVoices[persona]
        val sharedWithAnother = assigned == null ||
            assignedVoices.count { it.value.name == assigned.name } > 1
        return resolveEffectivePitch(
            persona = persona,
            customOverrides = customPitchOverrides,
            hasDistinctDeviceVoices = hasDistinctDeviceVoices,
            sharedWithAnother = sharedWithAnother
        )
    }

    private fun prepareVoiceProfileForTurn(engine: TextToSpeech, persona: StakeholderPersona) {
        val profile = voiceProfileFor(persona)
        val assigned = assignedVoices[persona]
        val sharedWithAnother = assigned == null ||
            assignedVoices.count { it.value.name == assigned.name } > 1

        if (assigned != null) {
            runCatching { engine.voice = assigned }
        } else {
            val fallbackLocale = when (profile.preferredCountries.firstOrNull()) {
                "GB" -> Locale.UK
                "IN" -> Locale("en", "IN")
                "AU" -> Locale("en", "AU")
                else -> Locale.US
            }
            runCatching { engine.language = fallbackLocale }
        }

        activeTurnBasePitch = resolveEffectivePitch(
            persona = persona,
            customOverrides = customPitchOverrides,
            hasDistinctDeviceVoices = hasDistinctDeviceVoices,
            sharedWithAnother = sharedWithAnother
        )
        activeTurnBaseRate = profile.speechRate
    }

    fun speakStakeholderReply(
        messageId: String,
        text: String,
        persona: StakeholderPersona,
        mood: StakeholderMood? = null
    ) {
        if (_state.value.speakingMessageId == messageId) {
            stopSpeaking()
            return
        }
        speakRoundtableSequence(
            turns = listOf(
                SpokenTurn(
                    messageId = messageId,
                    persona = persona,
                    text = text,
                    mood = mood
                )
            ),
            announceSpeakerPrefix = false
        )
    }

    fun previewPersonaVoice(
        persona: StakeholderPersona,
        customPitchOverride: Float? = null,
        forceRestart: Boolean = false
    ) {
        if (customPitchOverride != null) {
            customPitchOverrides = customPitchOverrides + (persona.name to clampVoicePitch(customPitchOverride))
        }
        val previewId = "voice_preview_${persona.name}"
        if (!forceRestart && _state.value.speakingMessageId == previewId) {
            stopSpeaking()
            return
        }
        val profile = voiceProfileFor(persona)
        speakRoundtableSequence(
            turns = listOf(
                SpokenTurn(
                    messageId = previewId,
                    persona = persona,
                    text = profile.sampleGreeting,
                    mood = StakeholderMood.WARM
                )
            ),
            announceSpeakerPrefix = false
        )
    }

    /**
     * Speaks a multi-stakeholder Roundtable sequence one human speaker at a time, using each
     * stakeholder's assigned HD neural voice plus clause-level prosody and natural breath pauses.
     */
    fun speakRoundtableSequence(
        turns: List<SpokenTurn>,
        announceSpeakerPrefix: Boolean = true
    ) {
        val engine = tts
        if (engine == null || !_state.value.isTtsReady) {
            _state.value = _state.value.copy(
                voiceStatusError = "Text-to-speech engine is not ready on this device."
            )
            return
        }
        if (turns.isEmpty()) return

        cancelScheduledCallback()
        runCatching { engine.stop() }
        pendingTurns.clear()
        pendingClauses.clear()
        activeClauseUtteranceId = null

        val multiSpeaker = announceSpeakerPrefix && turns.size > 1
        turns.forEachIndexed { idx, turn ->
            val spokenText = if (multiSpeaker && idx == 0) {
                val firstName = turn.persona.personName.substringBefore(" ")
                "$firstName here. ${turn.text}"
            } else {
                turn.text
            }
            pendingTurns.addLast(turn.copy(text = spokenText))
        }

        _state.value = _state.value.copy(
            queuePosition = 0,
            queueTotal = turns.size,
            voiceStatusError = null
        )
        startNextTurn()
    }

    private fun startNextTurn() {
        val engine = tts ?: return
        val nextTurn = pendingTurns.pollFirst()
        if (nextTurn == null) {
            clearSpeakingUiState()
            return
        }

        val currentPos = (_state.value.queueTotal - pendingTurns.size).coerceAtLeast(1)
        val resolvedMood = nextTurn.mood ?: HumanSpeechProsody.inferMoodFromText(nextTurn.text, nextTurn.persona)
        val clauses = HumanSpeechProsody.buildHumanClauses(nextTurn.text, resolvedMood)
        if (clauses.isEmpty()) {
            startNextTurn()
            return
        }

        prepareVoiceProfileForTurn(engine, nextTurn.persona)
        pendingClauses.clear()
        clauses.forEachIndexed { index, clause ->
            pendingClauses.addLast(
                QueuedClauseStep(
                    turnMessageId = nextTurn.messageId,
                    persona = nextTurn.persona,
                    utteranceId = "${nextTurn.messageId}#c$index",
                    clause = clause,
                    isLastClauseOfTurn = index == clauses.lastIndex
                )
            )
        }

        _state.value = _state.value.copy(
            speakingMessageId = nextTurn.messageId,
            speakingPersona = nextTurn.persona,
            speakingMoodLabel = resolvedMood.label,
            queuePosition = currentPos,
            voiceStatusError = null
        )
        playNextClause()
    }

    private fun playNextClause() {
        val engine = tts ?: return
        val step = pendingClauses.pollFirst()
        if (step == null) {
            if (pendingTurns.isNotEmpty()) {
                scheduleDelayed(320L) { startNextTurn() }
            } else {
                clearSpeakingUiState()
            }
            return
        }

        activeClauseUtteranceId = step.utteranceId
        activeClausePauseAfterMs = step.clause.pauseAfterMs
        activeClauseIsLastOfTurn = step.isLastClauseOfTurn

        val dynamicPitch = clampVoicePitch(activeTurnBasePitch + step.clause.pitchDelta)
        val dynamicRate = (activeTurnBaseRate + step.clause.rateDelta).coerceIn(0.78f, 1.20f)
        engine.setPitch(dynamicPitch)
        engine.setSpeechRate(dynamicRate)
        engine.speak(step.clause.spokenText, TextToSpeech.QUEUE_FLUSH, null, step.utteranceId)
    }

    private fun handleClauseFinished(utteranceId: String?) {
        if (utteranceId == null || activeClauseUtteranceId != utteranceId) return
        activeClauseUtteranceId = null

        if (!activeClauseIsLastOfTurn && pendingClauses.isNotEmpty()) {
            val breathPause = activeClausePauseAfterMs.coerceIn(80L, 420L)
            scheduleDelayed(breathPause) { playNextClause() }
        } else if (pendingTurns.isNotEmpty()) {
            // Natural conference handoff beat before the next colleague jumps in
            scheduleDelayed(340L) { startNextTurn() }
        } else {
            clearSpeakingUiState()
        }
    }

    private fun scheduleDelayed(delayMs: Long, action: () -> Unit) {
        cancelScheduledCallback()
        val runnable = Runnable { action() }
        activeScheduledRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelScheduledCallback() {
        activeScheduledRunnable?.let { mainHandler.removeCallbacks(it) }
        activeScheduledRunnable = null
    }

    private fun clearSpeakingUiState() {
        activeClauseUtteranceId = null
        _state.value = _state.value.copy(
            speakingMessageId = null,
            speakingPersona = null,
            speakingMoodLabel = null,
            queuePosition = 0,
            queueTotal = 0
        )
    }

    fun stopSpeaking() {
        cancelScheduledCallback()
        pendingTurns.clear()
        pendingClauses.clear()
        activeClauseUtteranceId = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        clearSpeakingUiState()
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun createFallbackRecognizerIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your Business Analyst question...")
        }
    }

    fun startListening(
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit
    ): Boolean {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            return false
        }

        onPartialTranscriptCallback = onPartial
        onFinalTranscriptCallback = onFinal

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            partialTranscript = "",
                            voiceStatusError = null
                        )
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(isListening = false)
                    }

                    override fun onError(error: Int) {
                        val errorText = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap the mic and try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap the mic to speak again."
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Check device audio settings."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition requires a network connection."
                            else -> "Voice input couldn't start (code $error). Try again."
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            partialTranscript = "",
                            voiceStatusError = errorText
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        val bestMatch = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        _state.value = _state.value.copy(
                            isListening = false,
                            partialTranscript = ""
                        )
                        if (bestMatch.isNotEmpty()) {
                            onFinalTranscriptCallback?.invoke(bestMatch)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            _state.value = _state.value.copy(partialTranscript = partial)
                            onPartialTranscriptCallback?.invoke(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
            _state.value = _state.value.copy(isListening = true, voiceStatusError = null)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "SpeechRecognizer startListening failed", e)
            _state.value = _state.value.copy(
                isListening = false,
                voiceStatusError = "Unable to start microphone input."
            )
            return false
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping SpeechRecognizer", e)
        }
        _state.value = _state.value.copy(isListening = false, partialTranscript = "")
    }

    fun reportError(message: String) {
        _state.value = _state.value.copy(voiceStatusError = message)
    }

    fun clearError() {
        _state.value = _state.value.copy(voiceStatusError = null)
    }

    fun release() {
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
        tts = null
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error destroying SpeechRecognizer", e)
        }
        speechRecognizer = null
    }
}
