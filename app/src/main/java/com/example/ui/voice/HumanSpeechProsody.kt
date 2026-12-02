package com.example.ui.voice

import com.example.data.model.StakeholderPersona
import java.util.Locale

enum class StakeholderMood(
    val label: String,
    val pitchDelta: Float,
    val rateDelta: Float,
    val leadPauseMs: Long
) {
    WARM(label = "Warm", pitchDelta = 0.02f, rateDelta = -0.02f, leadPauseMs = 150L),
    ENTHUSIASTIC(label = "Enthusiastic", pitchDelta = 0.04f, rateDelta = 0.04f, leadPauseMs = 120L),
    THOUGHTFUL(label = "Thoughtful", pitchDelta = -0.02f, rateDelta = -0.05f, leadPauseMs = 240L),
    CONCERNED(label = "Concerned", pitchDelta = -0.03f, rateDelta = -0.04f, leadPauseMs = 220L),
    CANDID(label = "Candid", pitchDelta = 0.00f, rateDelta = 0.01f, leadPauseMs = 160L),
    DIRECT(label = "Direct", pitchDelta = 0.01f, rateDelta = 0.02f, leadPauseMs = 140L),
    ENCOURAGING(label = "Encouraging", pitchDelta = 0.03f, rateDelta = -0.01f, leadPauseMs = 150L)
}

data class SpokenClause(
    val spokenText: String,
    val pitchDelta: Float,
    val rateDelta: Float,
    val pauseAfterMs: Long
)

/**
 * Transforms text replies into natural, human-sounding speech clauses with realistic cadence,
 * spoken pronunciation normalization, breath pauses, and HD neural voice quality scoring.
 */
object HumanSpeechProsody {

    private val storyCodeRegex = Regex("""\bUS-0*(\d+)\b""", RegexOption.IGNORE_CASE)
    private val qaReviewRegex = Regex("""\bQA\s*/\s*Review\b""", RegexOption.IGNORE_CASE)
    private val atLeastRegex = Regex("""≥\s*(\d+)""")
    private val percentileRegex = Regex("""\bp(\d{2})\b""", RegexOption.IGNORE_CASE)
    private val whitespaceRegex = Regex("""\s+""")

    private val conversationalOpeners = listOf(
        "hey", "hi", "hello", "honestly", "look", "hmm", "whoa", "wait",
        "hold on", "haha", "good question", "good catch", "fair point",
        "fair warning", "real talk", "yeah", "totally", "no worries",
        "love that", "glad you", "oh,", "alright", "actually", "frankly"
    )

    /**
     * Converts stiff written/technical symbols into natural spoken English so TTS engines
     * read acronyms, story codes, and punctuation like a real person in a meeting.
     */
    fun normalizeForHumanSpeech(rawText: String): String {
        var text = rawText.trim()
        if (text.isEmpty()) return ""

        text = storyCodeRegex.replace(text) { match ->
            "User Story ${match.groupValues[1]}"
        }
        text = qaReviewRegex.replace(text, "Q A review")
        text = atLeastRegex.replace(text) { match ->
            "at least ${match.groupValues[1]}"
        }
        text = percentileRegex.replace(text) { match ->
            val num = match.groupValues[1]
            "${num}th percentile"
        }

        val replacements = listOf(
            Regex("""\bNFRs\b""") to "non-functional requirements",
            Regex("""\bNFR\b""") to "non-functional requirement",
            Regex("""\bKPIs\b""") to "K P Is",
            Regex("""\bKPI\b""") to "K P I",
            Regex("""\bAPIs\b""") to "A P Is",
            Regex("""\bAPI\b""") to "A P I",
            Regex("""\bROI\b""") to "R O I",
            Regex("""\bMVP\b""") to "M V P",
            Regex("""\bUAT\b""") to "U A T",
            Regex("""\bSLA\b""") to "S L A",
            Regex("""\bWIP\b""") to "work in progress",
            Regex("""\bAC\b""") to "acceptance criteria",
            Regex("""\bUX\b""") to "U X",
            Regex("""\bUI\b""") to "U I",
            Regex("""\bSOC\s*2\b""", RegexOption.IGNORE_CASE) to "Sock 2",
            Regex("""\bHIPAA\b""", RegexOption.IGNORE_CASE) to "Hipaa",
            Regex("""\bGDPR\b""", RegexOption.IGNORE_CASE) to "G D P R",
            Regex("""\bPCI-DSS\b""", RegexOption.IGNORE_CASE) to "P C I D S S",
            Regex("""\bP1/P2\b""", RegexOption.IGNORE_CASE) to "priority one or two",
            Regex("""\bP1\b""") to "priority one",
            Regex("""\bQA\b""") to "Q A",
            Regex("""\bPO\b""") to "Product Owner",
            Regex("""\bBA\b""") to "B A",
            Regex("""\bvs\.\b""", RegexOption.IGNORE_CASE) to "versus",
            Regex("""\b(\d+)\s*pts\b""", RegexOption.IGNORE_CASE) to "$1 points",
            Regex("""(\d+)/(\d+)""") to "$1 of $2",
            Regex("""\s*→\s*""") to " to "
        )
        for ((pattern, replacement) in replacements) {
            text = pattern.replace(text, replacement)
        }

        // Clean formatting symbols that make TTS sound stilted
        text = text
            .replace("\"", "")
            .replace("**", "")
            .replace("`", "")
            .replace("•", ",")
            .replace("·", ",")
            .replace(" — ", " — ")
            .replace(" -- ", " — ")
            .replace(whitespaceRegex, " ")
            .trim()

        return text
    }

    /**
     * Breaks a stakeholder's message into natural spoken phrases with micro-variations in pitch,
     * pace, and silent breath pauses so delivery sounds conversational instead of robotic.
     */
    fun buildHumanClauses(
        rawText: String,
        mood: StakeholderMood = StakeholderMood.WARM
    ): List<SpokenClause> {
        val normalized = normalizeForHumanSpeech(rawText)
        if (normalized.isEmpty()) return emptyList()

        // Split on sentence punctuation and em-dashes while retaining punctuation
        val rawSegments = splitIntoNaturalSegments(normalized)
        if (rawSegments.isEmpty()) {
            return listOf(
                SpokenClause(
                    spokenText = normalized,
                    pitchDelta = mood.pitchDelta,
                    rateDelta = mood.rateDelta,
                    pauseAfterMs = 0L
                )
            )
        }

        return rawSegments.mapIndexed { index, segment ->
            val trimmed = segment.trim()
            val lower = trimmed.lowercase(Locale.US)
            val isLast = index == rawSegments.lastIndex
            val isQuestion = trimmed.endsWith("?")
            val isExclamation = trimmed.endsWith("!")
            val isDashBreak = trimmed.endsWith("—") || trimmed.endsWith("...")
            val cleanForSpeech = trimmed.trimEnd('—').trim()

            val isOpener = index == 0 &&
                cleanForSpeech.length <= 48 &&
                conversationalOpeners.any { lower.startsWith(it) }

            // Subtle natural intonation wave so consecutive sentences never sound flatly identical
            val waveOffset = when (index % 3) {
                0 -> 0.01f
                1 -> -0.015f
                else -> 0.005f
            }

            val pitchDelta = when {
                isQuestion -> mood.pitchDelta + 0.03f
                isExclamation -> mood.pitchDelta + 0.025f
                isOpener -> mood.pitchDelta + 0.015f
                isLast -> mood.pitchDelta - 0.015f // Natural falling cadence at end of thought
                else -> mood.pitchDelta + waveOffset
            }

            val rateDelta = when {
                isOpener -> mood.rateDelta - 0.03f
                isQuestion -> mood.rateDelta - 0.02f
                isExclamation -> mood.rateDelta + 0.02f
                cleanForSpeech.length > 95 -> mood.rateDelta + 0.015f
                else -> mood.rateDelta
            }

            val pauseAfterMs = when {
                isLast -> 0L
                isOpener -> 210L
                isDashBreak -> 220L
                isQuestion -> 280L
                isExclamation -> 220L
                else -> 250L
            }

            SpokenClause(
                spokenText = cleanForSpeech,
                pitchDelta = pitchDelta.coerceIn(-0.08f, 0.08f),
                rateDelta = rateDelta.coerceIn(-0.10f, 0.10f),
                pauseAfterMs = pauseAfterMs
            )
        }.filter { it.spokenText.isNotBlank() }
    }

    private fun splitIntoNaturalSegments(text: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            current.append(ch)
            val atEnd = i == text.lastIndex
            val nextChar = if (!atEnd) text[i + 1] else ' '

            val isSentenceEnd = (ch == '.' || ch == '?' || ch == '!') &&
                (atEnd || nextChar == ' ') &&
                !(ch == '.' && current.length >= 2 && current[current.length - 2].isDigit() && !atEnd && nextChar.isDigit())

            val isEmDashBreak = ch == '—' && current.length >= 12

            if (isSentenceEnd || isEmDashBreak) {
                val segment = current.toString().trim()
                if (segment.isNotEmpty()) {
                    result.add(segment)
                }
                current.clear()
            }
            i++
        }
        val tail = current.toString().trim()
        if (tail.isNotEmpty()) {
            result.add(tail)
        }
        return result
    }

    /**
     * Infers the stakeholder's emotional tone from the response wording so speech prosody
     * and UI reaction badges match how a normal human delivers the line.
     */
    fun inferMoodFromText(text: String, persona: StakeholderPersona): StakeholderMood {
        val lower = text.lowercase(Locale.US)
        return when {
            listOf("whoa", "hold on", "careful", "shut the whole", "awake at 2", "breaks", "risk", "worried", "tricky")
                .any { lower.contains(it) } -> StakeholderMood.CONCERNED
            listOf("haha", "love that", "awesome", "outstanding", "nailed it", "huge win", "excited", "green light")
                .any { lower.contains(it) } -> StakeholderMood.ENTHUSIASTIC
            listOf("no worries", "don't stress", "glad", "you're asking the right", "anytime", "happy to help", "got your back")
                .any { lower.contains(it) } -> StakeholderMood.ENCOURAGING
            listOf("hmm", "fair point", "plain english", "let me think", "good question", "think about")
                .any { lower.contains(it) } -> StakeholderMood.THOUGHTFUL
            listOf("real talk", "honestly", "frankly", "bottom line", "to be blunt")
                .any { lower.contains(it) } -> StakeholderMood.CANDID
            else -> when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER -> StakeholderMood.DIRECT
                StakeholderPersona.PRODUCT_OWNER -> StakeholderMood.WARM
                StakeholderPersona.SOFTWARE_DEVELOPER -> StakeholderMood.CANDID
                StakeholderPersona.QA_TESTER -> StakeholderMood.THOUGHTFUL
            }
        }
    }

    /**
     * Scores an installed TTS voice to strongly favor Google's lifelike neural/HD human voices
     * over robotic legacy/compact voices while matching each stakeholder's gender & accent.
     */
    fun scoreHumanVoiceQuality(
        voiceName: String,
        localeCountry: String,
        quality: Int,
        isNetwork: Boolean,
        preferFemale: Boolean,
        preferredCountries: List<String>,
        hasInternet: Boolean
    ): Int {
        var score = 0
        val nameLower = voiceName.lowercase(Locale.US)
        val country = localeCountry.uppercase(Locale.US)

        // 1. Heavily reward high-definition neural / natural human voices
        when {
            quality >= 500 -> score += 65 // Voice.QUALITY_VERY_HIGH (typically Neural/WaveNet HD)
            quality >= 400 -> score += 45 // Voice.QUALITY_HIGH
            quality >= 300 -> score += 20 // Voice.QUALITY_NORMAL
            else -> score -= 40           // Low / robotic legacy voice
        }

        val neuralHints = listOf(
            "neural", "wavenet", "studio", "chirp", "journey", "natural", "hd",
            "-x-tpf", "-x-tpd", "-x-iob", "-x-iol", "-x-iom", "-x-sfg", "-x-sfb",
            "-x-gba", "-x-gbb", "-x-gbc", "-x-gbd", "-x-ena", "-x-enc", "-x-aub", "-x-aud"
        )
        if (neuralHints.any { nameLower.contains(it) }) {
            score += 35
        }

        // Network HD voices on Android Google TTS are dramatically more human when online;
        // when offline, prefer high-quality local voices so speech works instantaneously.
        if (isNetwork) {
            score += if (hasInternet) 25 else -60
        } else {
            score += if (hasInternet) 5 else 30
        }

        // Strongly penalize robotic legacy engines
        val roboticHints = listOf("compact", "espeak", "pico", "low", "eloquence", "svox")
        if (roboticHints.any { nameLower.contains(it) }) {
            score -= 60
        }

        // 2. Country / accent preference order
        val countryIndex = preferredCountries.indexOf(country)
        if (countryIndex >= 0) {
            score += (28 - countryIndex * 6)
        }

        // 3. Female vs Male human voice match
        val femaleHints = listOf(
            "female", "woman", "-f-", "_f_", "sfg", "tpf", "sfb", "iob",
            "gba", "gbc", "ena", "enc", "aua", "auc", "tpc", "afg"
        )
        val maleHints = listOf(
            "male", "man", "-m-", "_m_", "iom", "tpd", "iol",
            "gbb", "gbd", "enb", "end", "aub", "aud", "rjs", "fis"
        )
        val looksFemale = femaleHints.any { nameLower.contains(it) }
        val looksMale = maleHints.any { nameLower.contains(it) } && !looksFemale

        if (preferFemale && looksFemale) score += 45
        if (!preferFemale && looksMale) score += 45
        if (preferFemale && looksMale) score -= 30
        if (!preferFemale && looksFemale) score -= 30

        return score
    }

    fun friendlyVoiceLabel(
        voiceName: String,
        localeCountry: String,
        quality: Int,
        isNetwork: Boolean
    ): String {
        val lower = voiceName.lowercase(Locale.US)
        val tier = when {
            lower.contains("studio") || lower.contains("chirp") || lower.contains("journey") -> "Studio Human"
            lower.contains("neural") || lower.contains("wavenet") || quality >= 500 || isNetwork -> "HD Neural"
            quality >= 400 || lower.contains("-x-") -> "Natural HD"
            else -> "Standard"
        }
        val region = when (localeCountry.uppercase(Locale.US)) {
            "US" -> "US"
            "GB" -> "UK"
            "AU" -> "AU"
            "IN" -> "IN"
            "CA" -> "CA"
            else -> localeCountry.uppercase(Locale.US).ifBlank { "EN" }
        }
        return "$tier · $region"
    }
}
