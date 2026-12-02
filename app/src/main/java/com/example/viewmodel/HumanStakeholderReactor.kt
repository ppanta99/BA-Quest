package com.example.viewmodel

import com.example.data.model.BAProject
import com.example.data.model.KanbanColumn
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.ui.voice.StakeholderMood
import java.util.Locale

data class HumanReaction(
    val replyText: String,
    val mood: StakeholderMood
)

/**
 * Gives every stakeholder realistic human conversational reactions — greetings, warmth,
 * empathy when a BA feels stuck, candid pushback against risky shortcuts, humor,
 * and natural peer-to-peer handoffs around the conference table.
 */
object HumanStakeholderReactor {

    private val technicalTopicKeywords = listOf(
        "kpi", "roi", "metric", "budget", "compliance", "constraint", "regulat", "deadline",
        "mvp", "scope", "priorit", "backlog", "roadmap", "slice", "story", "us-",
        "api", "architect", "legacy", "nfr", "latency", "security", "uptime", "fallback",
        "criteria", "given", "when", "then", "regression", "edge", "negative", "sign-off", "sign off",
        "uat", "definition of done", "in progress", "phase 2", "retro"
    )

    fun matchHumanReaction(
        project: BAProject,
        persona: StakeholderPersona,
        phase: ProjectPhase,
        rawUserMessage: String,
        cursor: Int
    ): HumanReaction? {
        val normalized = rawUserMessage.trim().lowercase(Locale.US)
        if (normalized.isEmpty()) return null

        val topStory = project.userStories.firstOrNull { it.priority == StoryPriority.HIGH }
            ?: project.userStories.firstOrNull()
        val topMetric = project.keyMetrics.firstOrNull() ?: "our launch target"
        val topConstraint = project.constraints.firstOrNull() ?: "our compliance boundary"
        val hasSubstantiveTopic = technicalTopicKeywords.any { normalized.contains(it) }

        // 1. Pushback against risky shortcuts (takes priority even if technical words appear)
        val riskyShortcutCues = listOf(
            "skip test", "skip qa", "skip testing", "no time for test", "cut corner",
            "ignore compliance", "skip compliance", "just ship", "rush it", "ship without",
            "build everything", "add everything"
        )
        if (riskyShortcutCues.any { normalized.contains(it) }) {
            return riskyShortcutReaction(persona, project, topStory?.code ?: "the core story", topConstraint, cursor)
        }

        // 2. Confusion, stress, or asking for plain English
        val confusionCues = listOf(
            "confused", "don't understand", "dont understand", "not sure", "i'm lost", "im lost",
            "plain english", "explain simply", "too complicated", "overwhelmed", "i'm stuck",
            "im stuck", "what do you mean", "help me understand"
        )
        if (confusionCues.any { normalized.contains(it) }) {
            return empatheticPlainEnglishReaction(persona, project, phase, topStory?.code ?: "our first story", topMetric, topConstraint)
        }

        // 3. Apology or mistake recovery
        val apologyCues = listOf("sorry", "my bad", "apologize", "oops", "i messed up", "missed that")
        if (apologyCues.any { normalized.contains(it) }) {
            return apologyRecoveryReaction(persona, project)
        }

        // 4. Pure greetings / small talk (when not combined with a specific BA technical question)
        val greetingCues = listOf(
            "hello", "hi ", "hi!", "hi?", "hey", "good morning", "good afternoon",
            "good evening", "how are you", "how's it going", "hows it going", "what's up", "nice to meet"
        )
        val isExactGreeting = normalized in setOf("hi", "hey", "hello", "yo", "morning", "sup")
        if (!hasSubstantiveTopic && (isExactGreeting || greetingCues.any { normalized.contains(it) })) {
            return greetingReaction(persona, project, phase, cursor)
        }

        // 5. Gratitude & appreciation
        val gratitudeCues = listOf(
            "thank", "thanks", "appreciate", "that helps", "super helpful", "very helpful",
            "awesome", "great job", "you're the best"
        )
        if (!hasSubstantiveTopic && gratitudeCues.any { normalized.contains(it) }) {
            return gratitudeReaction(persona, project, cursor)
        }

        // 6. Short conversational agreement / confirmation
        val agreementCues = listOf(
            "sounds good", "makes sense", "got it", "agreed", "let's do it", "lets do it",
            "perfect", "alright", "fair enough", "cool", "deal"
        )
        val isShortAck = normalized in setOf("ok", "okay", "sure", "yep", "yeah", "yes", "gotcha")
        if (!hasSubstantiveTopic && (isShortAck || agreementCues.any { normalized.contains(it) })) {
            return agreementReaction(persona, project, phase)
        }

        // 7. Candid open check-in ("what do you think?", "any concerns?", "did I miss anything?")
        val opinionCues = listOf(
            "what do you think", "your thoughts", "honest opinion", "how do you feel",
            "did i miss", "anything else", "any concerns", "anything worrying"
        )
        if (!hasSubstantiveTopic && opinionCues.any { normalized.contains(it) }) {
            return candidCheckInReaction(persona, project, phase, topStory?.code ?: "our top story", topConstraint, topMetric)
        }

        return null
    }

    private fun greetingReaction(
        persona: StakeholderPersona,
        project: BAProject,
        phase: ProjectPhase,
        cursor: Int
    ): HumanReaction = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Hey, good to see you! Grab a coffee — I've got a packed afternoon, so I love jumping straight in. Ready to talk through what actually matters for ${project.title}?"
            } else {
                "Hi there! Doing well, just juggling a few exec reviews today. We're in ${phase.displayName} on ${project.title} — what's top of mind for you?"
            },
            mood = StakeholderMood.WARM
        )
        StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Hey! Doing great, thanks for asking. Honestly, I'm really glad we're syncing up on ${project.title} — there's a lot we can make smoother for our users. Where do you want to start?"
            } else {
                "Hey there! Good to catch you. I just looked over our backlog for ${project.title} — tell me what you want to unpack first."
            },
            mood = StakeholderMood.ENTHUSIASTIC
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Hey! Just wrapped up a staging fix, so my brain's already warmed up. Shoot — what are you digging into on ${project.title}?"
            } else {
                "Hi! Glad you pinged me before things get locked in stone. What's on your mind for ${project.title}?"
            },
            mood = StakeholderMood.WARM
        )
        StakeholderPersona.QA_TESTER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Hey, good to catch up! I was just glancing through ${project.title} and already spotted a couple sneaky edge cases. Whenever you're ready, walk me through what you're thinking."
            } else {
                "Hello! Doing great over here — coffee's still hot and my test checklist is open. What do you want to sanity-check on ${project.title}?"
            },
            mood = StakeholderMood.WARM
        )
    }

    private fun gratitudeReaction(
        persona: StakeholderPersona,
        project: BAProject,
        cursor: Int
    ): HumanReaction = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Of course, anytime! Honestly, having a BA who asks sharp questions early saves everyone headaches later. Just ping me when you're ready for the next sign-off."
            } else {
                "Happy to help! You're steering ${project.title} cleanly — keep that momentum going."
            },
            mood = StakeholderMood.ENCOURAGING
        )
        StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Anytime! Seriously, you're asking all the right questions — it makes prioritizing ${project.title} way easier on my end. Want to tackle the next story?"
            } else {
                "You got it! Love how collaborative this is feeling. Let me know what you want to refine next."
            },
            mood = StakeholderMood.ENTHUSIASTIC
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "No problem at all! Trust me, clearing this up now saves engineering days of guesswork later. Sing out if anything else looks fuzzy."
            } else {
                "Anytime! Glad that helped — clear requirements are literally my favorite thing on a sprint."
            },
            mood = StakeholderMood.ENCOURAGING
        )
        StakeholderPersona.QA_TESTER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Happy to help! Honestly, most people wait until Friday afternoon to loop QA in, so chatting with you early already puts ${project.title} ahead of the game."
            } else {
                "Of course! Anytime you want another pair of eyes on acceptance criteria, just pull me in."
            },
            mood = StakeholderMood.WARM
        )
    }

    private fun empatheticPlainEnglishReaction(
        persona: StakeholderPersona,
        project: BAProject,
        phase: ProjectPhase,
        topStoryCode: String,
        topMetric: String,
        topConstraint: String
    ): HumanReaction = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
            replyText = "Hey, no worries at all — honestly, enterprise briefs throw a lot of jargon at you fast. In plain English, all I really need from ${project.title} is to hit $topMetric without breaking $topConstraint. Let's take it one piece at a time.",
            mood = StakeholderMood.ENCOURAGING
        )
        StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
            replyText = "Don't sweat it — this stuff gets tangled pretty quickly. Let's zoom out: forget the buzzwords and just picture a real user trying to finish $topStoryCode smoothly. If we make that one journey effortless, we're already winning.",
            mood = StakeholderMood.ENCOURAGING
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
            replyText = "Totally fair, let me drop the engineering jargon! Basically, $topConstraint just means we have to be careful how our app talks to existing systems so nothing breaks or slows down. Ask me about any single story and I'll walk through it simply.",
            mood = StakeholderMood.THOUGHTFUL
        )
        StakeholderPersona.QA_TESTER -> HumanReaction(
            replyText = "Hey, you're completely fine — nobody memorizes all of this on day one! Think of my side in plain English: for $topStoryCode, what should happen when everything goes right, and what should happen when something goes wrong? That's really all we need in ${phase.displayName}.",
            mood = StakeholderMood.ENCOURAGING
        )
    }

    private fun riskyShortcutReaction(
        persona: StakeholderPersona,
        project: BAProject,
        topStoryCode: String,
        topConstraint: String,
        cursor: Int
    ): HumanReaction = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
            replyText = "Whoa, hold on — I hear the time pressure, believe me, I feel it too. But if we cut corners on $topConstraint, compliance will shut ${project.title} down on launch day. Let's trim nice-to-have scope instead of taking that risk.",
            mood = StakeholderMood.CONCERNED
        )
        StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
            replyText = "Wait a second — I love the hustle, honestly, but cramming everything in or skipping quality always backfires with users. Let's protect $topStoryCode, ship a smaller slice cleanly, and move the extras to Phase 2.",
            mood = StakeholderMood.CONCERNED
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
            replyText = "Real talk? I've seen rushed launches before, and we always end up spending twice as long firefighting bugs in production. Give us a clean cut of scope instead of skipping checks on $topConstraint, and we'll ship faster overall.",
            mood = StakeholderMood.CANDID
        )
        StakeholderPersona.QA_TESTER -> HumanReaction(
            replyText = if (cursor % 2 == 0) {
                "Haha, I knew someone was going to ask if we can skip testing! Trust me, skipping QA now just means all of us are awake at 2 AM fixing a broken release. Give me even a tight verification pass on $topStoryCode and I'll keep it fast."
            } else {
                "Whoa, pump the brakes a little! I promise I'm not trying to slow us down — I just don't want ${project.companyName} customers finding bugs we could've caught in ten minutes."
            },
            mood = StakeholderMood.CONCERNED
        )
    }

    private fun apologyRecoveryReaction(
        persona: StakeholderPersona,
        project: BAProject
    ): HumanReaction = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
            replyText = "Hey, don't stress about it at all — catching things in conversation is literally why we have these meetings. Let's just adjust and keep ${project.title} moving forward.",
            mood = StakeholderMood.ENCOURAGING
        )
        StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
            replyText = "No worries whatsoever! Seriously, we're all iterating together here. Let's just update our notes and keep rolling.",
            mood = StakeholderMood.WARM
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
            replyText = "All good, happens to everyone! Honestly, I'd way rather catch a small mix-up in chat right now than after a pull request is merged.",
            mood = StakeholderMood.WARM
        )
        StakeholderPersona.QA_TESTER -> HumanReaction(
            replyText = "Don't even worry about it! My whole job is catching little misses before launch — we're a team on this.",
            mood = StakeholderMood.ENCOURAGING
        )
    }

    private fun agreementReaction(
        persona: StakeholderPersona,
        project: BAProject,
        phase: ProjectPhase
    ): HumanReaction = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
            replyText = "Awesome, glad we're on the same page. Go ahead and pin anything key in the Meeting Log so leadership can see our alignment — what's next?",
            mood = StakeholderMood.WARM
        )
        StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
            replyText = "Love it! Feels good having a clear call on ${project.title}. Ready to look at the next story or update the board?",
            mood = StakeholderMood.ENTHUSIASTIC
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
            replyText = "Sounds like a plan to me. Having that locked down during ${phase.displayName} takes a lot of guesswork off engineering's plate.",
            mood = StakeholderMood.WARM
        )
        StakeholderPersona.QA_TESTER -> HumanReaction(
            replyText = "Nice — I'm aligned too. I'll keep my test cases synced to that, just shout whenever you want me to review the next piece.",
            mood = StakeholderMood.WARM
        )
    }

    private fun candidCheckInReaction(
        persona: StakeholderPersona,
        project: BAProject,
        phase: ProjectPhase,
        topStoryCode: String,
        topConstraint: String,
        topMetric: String
    ): HumanReaction {
        val doneCount = project.userStories.count { it.column == KanbanColumn.DONE }
        val total = project.userStories.size
        return when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> HumanReaction(
                replyText = "Honestly? I think we're heading in the right direction on ${project.title}. My only real watch-out right now is making sure we don't lose sight of $topMetric while juggling $topConstraint.",
                mood = StakeholderMood.CANDID
            )
            StakeholderPersona.PRODUCT_OWNER -> HumanReaction(
                replyText = "Good question — candidly, with $doneCount of $total stories done in ${phase.displayName}, I feel good about our direction as long as we keep $topStoryCode razor sharp for users and resist creeping extra features in.",
                mood = StakeholderMood.THOUGHTFUL
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> HumanReaction(
                replyText = "Hmm, let me think for a second. Honestly, the main thing keeping me cautious is $topConstraint — if we nail the exact error handling and data contracts early, the rest of the build will be smooth.",
                mood = StakeholderMood.THOUGHTFUL
            )
            StakeholderPersona.QA_TESTER -> HumanReaction(
                replyText = "Glad you asked! Honestly, my biggest check right now is whether every story has clear failure scenarios written down, not just happy paths. Once we lock those in on $topStoryCode, I'll feel way better about release.",
                mood = StakeholderMood.THOUGHTFUL
            )
        }
    }

    /**
     * Natural peer-to-peer handoff phrases when multiple colleagues speak sequentially
     * at the same Roundtable so it sounds like a real live meeting instead of stitched scripts.
     */
    fun humanTableHandoff(
        current: StakeholderPersona,
        previous: StakeholderPersona,
        phase: ProjectPhase,
        seed: Int
    ): String {
        val prev = previous.personName.substringBefore(" ")
        val options = when (current) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "Yeah, jumping in right behind $prev —",
                "I'm glad $prev brought that up —",
                "Building on $prev's point from the business side —"
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "Totally with $prev on that —",
                "Yeah, building on what $prev just said —",
                "Love that point from $prev —"
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "Real talk, adding engineering's angle to what $prev raised —",
                "Yeah, $prev is spot on there —",
                "Quick technical note right behind $prev —"
            )
            StakeholderPersona.QA_TESTER -> if (phase == ProjectPhase.QA_VERIFICATION) {
                listOf(
                    "Jumping in from QA right behind $prev —",
                    "Yep, confirming right after $prev —",
                    "Backing $prev up on the testing side —"
                )
            } else {
                listOf(
                    "Fair point from $prev — from QA's side,",
                    "Glad $prev raised that — on the testing front,",
                    "Piggybacking on $prev's point from QA —"
                )
            }
        }
        return options[Math.abs(seed) % options.size]
    }
}
