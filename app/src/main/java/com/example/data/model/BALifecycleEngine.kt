package com.example.data.model

/**
 * Pure local domain engine powering the Scenario-Adaptive End-to-End Business Analyst Lifecycle:
 * - Core Phases 1–6: Problem Discovery -> Requirements Elicitation -> Strategic Analysis & Business Case ->
 *   Process Modelling -> Agile Scrum Execution -> Change Management & Value Realisation
 * - Phase 7 (Domain-Adaptive): Industry-specific Data, Risk & Compliance tailored to each generated scenario
 *   (Fintech, HealthTech, Logistics, E-Commerce, SaaS, EdTech)
 * - Phase 8 (Scale-Adaptive): Enterprise Integration, Vendor SLAs & Cutover Governance for Tier 3+ projects
 */
object BALifecycleEngine {

    const val STEP_COMPLETE_XP = 20
    const val BEST_DECISION_XP = 10

    /**
     * Determines which BA Lifecycle phases apply to [project] based on its generated scenario and tier.
     * Every generated project includes Phases 1–6 plus Domain-Adaptive Phase 7;
     * Professional, Enterprise, and Capstone projects (Tier 3+) automatically unlock Phase 8.
     */
    fun activePhasesForProject(project: BAProject?): List<BALifecyclePhase> {
        val base = listOf(
            BALifecyclePhase.PROBLEM_DISCOVERY,
            BALifecyclePhase.REQUIREMENTS_ELICITATION,
            BALifecyclePhase.STRATEGIC_BUSINESS_CASE,
            BALifecyclePhase.PROCESS_MODELLING,
            BALifecyclePhase.AGILE_SCRUM_EXECUTION,
            BALifecyclePhase.CHANGE_MANAGEMENT,
            BALifecyclePhase.DOMAIN_DATA_COMPLIANCE
        )
        return if ((project?.difficultyTier ?: 1) >= ProjectDifficulty.PROFESSIONAL.tier) {
            base + BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE
        } else {
            base
        }
    }

    /**
     * Builds all interactive BA steps dynamically grounded in [project]'s company, domain,
     * difficulty tier, stories, constraints, and target KPIs.
     */
    fun buildStepsForProject(project: BAProject): List<BALifecycleStep> {
        val company = project.companyName
        val title = project.title
        val primaryStory = project.userStories.firstOrNull()
        val storyCode = primaryStory?.code ?: "US-01"
        val storyTitle = primaryStory?.title ?: "Core User Workflow"
        val topMetric = project.keyMetrics.firstOrNull() ?: project.businessGoal
        val topConstraint = project.constraints.firstOrNull() ?: "strict compliance and reliability guardrails"

        val coreSteps = listOf(
            // =========================================================================
            // PHASE 1: PROBLEM DISCOVERY ("What is wrong and why?")
            // =========================================================================
            BALifecycleStep(
                id = "p1_funnel",
                stepCode = "1.1",
                phase = BALifecyclePhase.PROBLEM_DISCOVERY,
                title = "Read the Funnel & Locate Drop-Off",
                skillTag = "Funnel & Data Analysis",
                whenToUse = "When leadership notices declining results and suspects a symptom before proving where users drop off.",
                companyMission = "At $company, stakeholders report workflow friction blocking \"$topMetric\" on $title. Before pitching any tool or redesign, inspect the ${project.domain} funnel to pinpoint WHERE users drop off.",
                deliverableOutput = "Funnel analysis report & drop-off findings log",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Your Project Sponsor says: 'Results are dropping—just recommend a new vendor/tool today!' What should you do first as a BA?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Recommend a new vendor immediately to look proactive",
                            isBestBaChoice = false,
                            mentorFeedback = "Careful! Jumping to a solution before proving the problem wastes budget and risks fixing the wrong stage.",
                            redirectHint = "Check the Funnel Inspector below first, then ask Elena for analytics & operational data access."
                        ),
                        StepDecisionOption(
                            label = "Inspect funnel metrics, segment by period/device, and locate the exact drop-off stage",
                            isBestBaChoice = true,
                            mentorFeedback = "Spot on! Senior BA Eva's Rule #1: A funnel proves WHERE the leak happens (e.g., 900/2,400 = 37.5% payment drop), before investigating WHY.",
                            redirectHint = "Tap the bottleneck bar in the Funnel Inspector below, then interview Elena to request data access."
                        ),
                        StepDecisionOption(
                            label = "Ask developers to rewrite the entire front-end immediately",
                            isBestBaChoice = false,
                            mentorFeedback = "Too early for a rebuild! Without funnel evidence, you might rebuild working screens while the real bottleneck stays broken.",
                            redirectHint = "Use the Funnel Inspector to narrow down the exact stage that needs investigation."
                        )
                    )
                ),
                labType = InteractiveLabType.FUNNEL_INSPECTOR,
                reflectionPrompt = "What did the funnel reveal, and what follow-up segmentation (device, peak hours, event tracking) would you verify?",
                reflectionStarter = "The sharpest drop occurs at the critical transaction stage on $title at $company. Next I will segment by device, channel, and peak hours and verify event tracking before concluding why.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Request Data Access from Elena",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, our early funnel shows a major drop-off blocking \"$topMetric\". Before recommending any solution, can we get access to analytics, technical logs, support tickets, and Finance data?"
                    ),
                    StepActionRedirect(
                        label = "Open Analysis Notes",
                        target = ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH
                    )
                )
            ),
            BALifecycleStep(
                id = "p1_five_whys",
                stepCode = "1.2",
                phase = BALifecyclePhase.PROBLEM_DISCOVERY,
                title = "The 5 Whys & Root-Cause Testing",
                skillTag = "Root Cause Hypothesis",
                whenToUse = "After locating WHERE the problem occurs, to trace symptoms down to testable underlying causes.",
                companyMission = "Support reports users click submit, wait, and see errors—worse during busy periods. Use 5 Whys to form a hypothesis, and remember how to prove whether it's a code bug or load timeout!",
                deliverableOutput = "5 Whys tree + evidence validation plan",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "You finish a 5 Whys chain pointing to a legacy synchronous timeout under heavy traffic. Is your root cause now proven?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Yes—5 Whys is formal proof so we can start coding right away",
                            isBestBaChoice = false,
                            mentorFeedback = "Trap! The 5 Whys is a reasoning aid, NOT proof. Without gateway logs and load patterns, it remains a hypothesis.",
                            redirectHint = "Ask Priya (Dev) to check logs: remember a code bug fails at all traffic levels, whereas overload failures spike with traffic."
                        ),
                        StepDecisionOption(
                            label = "No—treat it as a hypothesis until logs, error types, and traffic-load patterns confirm it",
                            isBestBaChoice = true,
                            mentorFeedback = "Exactly right! Testing bug vs. overload (constant failure vs. spikes under peak traffic) separates true Senior BAs from guessers.",
                            redirectHint = "Check off the evidence items below and verify technical logs with Priya."
                        ),
                        StepDecisionOption(
                            label = "Skip technical logs and rely solely on customer complaints",
                            isBestBaChoice = false,
                            mentorFeedback = "Complaints tell you customer pain, not technical cause—card declines, timeouts, and network drops need completely different fixes.",
                            redirectHint = "Combine support tickets with gateway/API telemetry before finalizing root cause."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Why 1 -> Locate drop-off via funnel analytics",
                    "Why 2 -> Review support complaints & error categories",
                    "Why 3 -> Inspect gateway/API logs for timeout spikes",
                    "Why 4 -> Compare low-traffic vs. peak-load failure rates (bug vs. overload test)",
                    "Why 5 -> Review status handling, resilience & reconciliation gaps"
                ),
                reflectionPrompt = "Write your root-cause hypothesis and the exact log/metric evidence needed to prove it:",
                reflectionStarter = "Hypothesis: Synchronous external calls time out under peak traffic, leaving status inconsistent. Evidence needed: peak vs. off-peak timeout logs and error-code breakdown.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Verify Logs with Priya (Dev)",
                        target = ConfusionActionTarget.ASK_DEVELOPER,
                        prefillQuestion = "Priya, our 5 Whys points to timeouts under peak load on $title. Do our logs show failures rising with traffic (overload) or failing steadily (code bug), and how are error types broken down?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p1_regression",
                stepCode = "1.3",
                phase = BALifecyclePhase.PROBLEM_DISCOVERY,
                title = "Question Data & Statistical Models",
                skillTag = "Critical Data Literacy",
                whenToUse = "When a Data Analyst shares a regression or predictive model to support a business decision.",
                companyMission = "An analyst shares a logistic regression showing each extra gateway error drops booking success odds by ~77.5% (coeff -1.493, odds ratio 0.225), based on 4 sample rows. How should a BA respond?",
                deliverableOutput = "Data model review & validation questions",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "You're handed a strong regression result built on a tiny 4-row sample showing errors strongly correlate with failed bookings. What's the smartest BA reaction?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Present it to executives immediately as mathematical proof of causation",
                            isBestBaChoice = false,
                            mentorFeedback = "Watch out! Correlation is not causation—heavy traffic could drive BOTH errors and failures—and 4 rows cannot validate a model.",
                            redirectHint = "Ask for full sample size, confidence intervals, missing-data rules, and error-type definitions."
                        ),
                        StepDecisionOption(
                            label = "Question sample size, confounding traffic effects, diagnostics, and what counts as an 'error'",
                            isBestBaChoice = true,
                            mentorFeedback = "Brilliant BA instinct! Remember: A Data Analyst builds the model; a BA reads and critically questions it so leadership never makes decisions on shaky evidence.",
                            redirectHint = "Complete the model-audit checklist below."
                        ),
                        StepDecisionOption(
                            label = "Rebuild the logistic regression model yourself in Python instead of interviewing stakeholders",
                            isBestBaChoice = false,
                            mentorFeedback = "Know your role boundary: partner with the Data Analyst on definitions and validation rather than duplicating specialist work.",
                            redirectHint = "Ask sharp diagnostic questions and clarify error definitions (timeouts vs. card declines)."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Verify full dataset & statistically valid sample size (never rely on 4 sample rows)",
                    "Check confounding variables (e.g., peak traffic driving both latency and drop-off)",
                    "Clarify exact variable definitions (separate timeouts, card declines & connection drops)",
                    "Request diagnostics, confidence intervals, and validation split results"
                ),
                reflectionPrompt = "What critical question would you ask the Data Analyst before citing this model in your Business Case?",
                reflectionStarter = "Before citing this model, please share full sample size, validation diagnostics, and confirm whether 'gateway errors' separates timeouts from customer card declines.",
                recommendedPersona = StakeholderPersona.QA_TESTER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Review Error Types with Devon",
                        target = ConfusionActionTarget.ASK_QA_TESTER,
                        prefillQuestion = "Devon, when analyzing failure data on $title, how should we categorize timeouts vs. validation errors vs. upstream declines so our diagnostics stay accurate?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p1_problem_statement",
                stepCode = "1.4",
                phase = BALifecyclePhase.PROBLEM_DISCOVERY,
                title = "Problem Statement: Fact vs. Hypothesis",
                skillTag = "Problem Framing",
                whenToUse = "At the close of Discovery, to align executives on the problem without smuggling unverified assumptions in as facts.",
                companyMission = "Draft a crisp 5-part Problem Statement (Current Situation, Identified Problem, Business Impact, Desired Future State, Business Objective) while strictly separating Facts, Hypotheses, and Assumptions.",
                deliverableOutput = "5-part Problem Statement & Sponsor Alignment Brief",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "In your Problem Statement, you write: '900 customers dropped at payment, caused by gateway timeouts, costing $50,000/day.' What is wrong with presenting all three as facts?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Nothing—executives prefer confident single-sentence summaries",
                            isBestBaChoice = false,
                            mentorFeedback = "Dangerous! If Finance later finds the real daily loss is $12k or logs show another root cause, you lose credibility.",
                            redirectHint = "Sort each claim into Fact, Hypothesis, or Assumption in the interactive lab below!"
                        ),
                        StepDecisionOption(
                            label = "900 drops is a Fact, timeout cause is a Hypothesis, and $50k/day is an Assumption for Finance to validate",
                            isBestBaChoice = true,
                            mentorFeedback = "Gold-standard BA discipline! Keeping facts, hypotheses, and financial assumptions visibly separated protects trust with Sponsors and Finance.",
                            redirectHint = "Try the Fact vs. Hypothesis Sorter lab below to lock in this skill!"
                        ),
                        StepDecisionOption(
                            label = "Delete all numbers until the project launches",
                            isBestBaChoice = false,
                            mentorFeedback = "Sponsors need quantified impact to prioritize work—just label unverified figures clearly as assumptions pending Finance validation.",
                            redirectHint = "Practice classifying each statement accurately in the interactive sorter."
                        )
                    )
                ),
                labType = InteractiveLabType.FACT_VS_HYPOTHESIS,
                reflectionPrompt = "Write your 1-paragraph Problem Statement for $title (keep facts & hypotheses clearly labeled):",
                reflectionStarter = "Situation: $company faces measurable friction on $title ($topMetric). Hypothesis: legacy workflow bottlenecks cause drop-offs under load. Objective: deliver a reliable, compliant future state.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Align Sponsor Elena on Problem Statement",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, before I finalize our Problem Statement for $title, let's confirm which numbers are verified facts vs. financial assumptions Finance still needs to validate."
                    ),
                    StepActionRedirect(
                        label = "Save in Analysis Workbench",
                        target = ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH
                    )
                )
            ),

            // =========================================================================
            // PHASE 2: REQUIREMENTS ELICITATION ("What do stakeholders need?")
            // =========================================================================
            BALifecycleStep(
                id = "p2_stakeholders_raci",
                stepCode = "2.1",
                phase = BALifecyclePhase.REQUIREMENTS_ELICITATION,
                title = "Stakeholder Power-Interest Grid & RACI",
                skillTag = "Stakeholder Governance",
                whenToUse = "Before scheduling interviews or workshops so nobody critical is missed and decision ownership is unambiguous.",
                companyMission = "Map who can affect or is affected by $title onto a Power-Interest Grid (Manage Closely, Keep Satisfied, Keep Informed, Monitor) and verify RACI rules.",
                deliverableOutput = "Stakeholder Register, Power-Interest Grid & RACI Matrix",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "In your RACI matrix for 'Business Acceptance', both the Project Sponsor AND the BA are marked 'A' (Accountable). What must you fix?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Keep two Accountables so responsibility is shared",
                            isBestBaChoice = false,
                            mentorFeedback = "Classic RACI violation! When two people are Accountable, nobody truly owns the decision.",
                            redirectHint = "Remember: strictly ONE 'A' per activity, and the BA supports acceptance—the BA does NOT sign it off!"
                        ),
                        StepDecisionOption(
                            label = "Make only the Sponsor/PO Accountable (A), and mark the BA as Responsible/Support (R)",
                            isBestBaChoice = true,
                            mentorFeedback = "Spot on! Strictly ONE Accountable person per activity. The BA facilitates and supports business acceptance, never signs off for the business.",
                            redirectHint = "Check the interactive Power-Interest & RACI lab below, then interview your key stakeholders."
                        ),
                        StepDecisionOption(
                            label = "Mark Legal & Compliance as 'Monitor (Low/Low)' to speed up the project",
                            isBestBaChoice = false,
                            mentorFeedback = "Legal & Compliance have High Power! Put them in 'Keep Satisfied' so they never block launch at the last minute.",
                            redirectHint = "Review the Power-Interest quadrants below before inviting stakeholders."
                        )
                    )
                ),
                labType = InteractiveLabType.POWER_INTEREST_RACI,
                reflectionPrompt = "Who must you 'Manage Closely' vs. 'Keep Satisfied' on $title, and who is the single Accountable owner for sign-off?",
                reflectionStarter = "Manage Closely: Sponsor (Elena), Product Owner (Marcus), Lead Dev (Priya). Keep Satisfied: Legal/Compliance & Finance. Single Accountable for business acceptance: Sponsor.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Hold All-Hands Roundtable",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Team, let's confirm our RACI ownership on $title—who is Accountable for business sign-off, backlog order, technical design, and QA quality?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p2_interviews_workshops",
                stepCode = "2.2",
                phase = BALifecyclePhase.REQUIREMENTS_ELICITATION,
                title = "1:1 Interviews -> Alignment Workshop",
                skillTag = "Elicitation Technique",
                whenToUse = "When eliciting detailed needs across operational, business, and technical teams with competing perspectives.",
                companyMission = "For high-stakes problems like $title, interview stakeholders 1:1 first for candid operational truth, then host a cross-functional Roundtable workshop to resolve conflicts.",
                deliverableOutput = "Structured interview transcripts & pinned workshop decisions",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "You need honest detail from Support, Ops, and Engineering—and you suspect they blame each other for checkout failures. What elicitation sequence works best?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Run 1:1 interviews first with open, neutral questions, then run a joint workshop to align",
                            isBestBaChoice = true,
                            mentorFeedback = "Textbook Senior BA mastery! 1:1 interviews uncover candid reality without politics; then the Roundtable aligns everyone on shared requirements.",
                            redirectHint = "Use 1:1 Chat first, then bring everyone together in the All-Hands Roundtable!"
                        ),
                        StepDecisionOption(
                            label = "Put everyone in a big room immediately and ask leading yes/no questions",
                            isBestBaChoice = false,
                            mentorFeedback = "Loud voices dominate cold group meetings, and leading questions bias answers.",
                            redirectHint = "Switch to open, neutral, one-at-a-time questions like 'Walk me through what happens when a failure occurs.'"
                        ),
                        StepDecisionOption(
                            label = "Skip interviews and guess requirements from the project summary",
                            isBestBaChoice = false,
                            mentorFeedback = "Requirements are discovered through evidence and stakeholders—never guessed!",
                            redirectHint = "Launch a 1:1 interview right below with a neutral walkthrough question."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Ask open, neutral, specific questions—one question at a time",
                    "Interview Business & Operations 1:1 to capture frontline workflow pain",
                    "Interview Engineering & QA 1:1 to surface hidden constraints & edge cases",
                    "Run a joint Roundtable workshop to resolve trade-offs and pin decisions"
                ),
                reflectionPrompt = "Write one open, neutral, non-leading question you want to ask in your next stakeholder interview:",
                reflectionStarter = "Walk me through step by step what happens today when a customer hits an error on $storyCode, and how your team investigates it.",
                recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Run 1:1 Interview (Marcus)",
                        target = ConfusionActionTarget.ASK_PRODUCT_OWNER,
                        prefillQuestion = "Marcus, walk me through what happens today on $storyCode when users hit friction, and what status visibility they actually need?"
                    ),
                    StepActionRedirect(
                        label = "Run Alignment Workshop",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Team, let's align across Business, Product, Dev, and QA on the exact requirements and status boundaries for $title."
                    )
                )
            ),
            BALifecycleStep(
                id = "p2_fr_nfr",
                stepCode = "2.3",
                phase = BALifecyclePhase.REQUIREMENTS_ELICITATION,
                title = "Functional (FR) & Non-Functional (NFR) Specs",
                skillTag = "FR / NFR Precision",
                whenToUse = "When translating raw stakeholder pain into clear, verifiable system behaviors (FR) and measurable quality targets (NFR).",
                companyMission = "Separate WHAT the system must do (FR) from HOW WELL it performs (NFR)—ensuring every NFR has an objective number or clear test (e.g., 200 ms acknowledgement, 99.9% uptime).",
                deliverableOutput = "FR & NFR Requirements Catalogue",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "A stakeholder says: 'The payment page should be fast and super secure.' How do you rewrite this as a proper Non-Functional Requirement (NFR)?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Record 'System must be fast and secure' verbatim so everyone agrees",
                            isBestBaChoice = false,
                            mentorFeedback = "Vague adjectives like 'fast' and 'secure' are untestable and guarantee disputes during QA and UAT!",
                            redirectHint = "Practice distinguishing FR vs. measurable NFR in the interactive classifier below."
                        ),
                        StepDecisionOption(
                            label = "Specify measurable targets: 'Acknowledge accepted requests within 200 ms at p95 peak load' & PCI/privacy controls",
                            isBestBaChoice = true,
                            mentorFeedback = "Crystal clear! Notice the crucial distinction: a 200 ms acknowledgement NFR confirms fast receipt while async processing continues—it does not mean an external bank or third-party service settled in 200 ms!",
                            redirectHint = "Test your eye with the interactive FR vs. NFR Classifier lab below."
                        ),
                        StepDecisionOption(
                            label = "Skip NFRs because Engineering handles performance automatically",
                            isBestBaChoice = false,
                            mentorFeedback = "Missing NFRs are the #1 cause of production outages and late architectural rewrites!",
                            redirectHint = "Ask Priya (Dev) which latency, throughput, security, and uptime thresholds to lock."
                        )
                    )
                ),
                labType = InteractiveLabType.FR_NFR_CLASSIFIER,
                reflectionPrompt = "Write one Functional Requirement (FR) and one measurable Non-Functional Requirement (NFR) for $title:",
                reflectionStarter = "FR: System generates a unique transaction reference and prevents duplicate submissions. NFR: System acknowledges valid requests within 200 ms (p95) and enforces \"$topConstraint\".",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Validate NFRs with Priya",
                        target = ConfusionActionTarget.ASK_DEVELOPER,
                        prefillQuestion = "Priya, what specific NFR thresholds (latency percentile, peak volume, security/compliance, availability, logging) must we lock in our NFR catalogue for $title?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p2_moscow_rtm",
                stepCode = "2.4",
                phase = BALifecyclePhase.REQUIREMENTS_ELICITATION,
                title = "MoSCoW Prioritisation & RTM Traceability",
                skillTag = "Prioritisation & RTM",
                whenToUse = "When scope exceeds release capacity and you need end-to-end traceability from Business Need -> Requirement -> Test Case.",
                companyMission = "Apply MoSCoW (keeping Must-Haves near the ~60% effort guideline) and link every Business Need -> Requirement -> Test Case in a Requirements Traceability Matrix (RTM).",
                deliverableOutput = "MoSCoW Priority Matrix & Bidirectional RTM",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "During Requirements Review, a stakeholder demands an 'Advanced Analytics Dashboard' in Release 1 alongside core checkout fixes, pushing Must-Haves to 95% of sprint effort. What do you do?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Mark it Must-Have too so the stakeholder stays happy",
                            isBestBaChoice = false,
                            mentorFeedback = "When everything is Must-Have, nothing is! Exceeding ~60% Must-Have effort leaves zero buffer for surprises.",
                            redirectHint = "Use MoSCoW in the Workbench to park non-essential features in Could/Won't Have."
                        ),
                        StepDecisionOption(
                            label = "Use MoSCoW (~60% Must guideline) to negotiate it into Could/Phase 2 and verify every Must links to a Business Need & Test in RTM",
                            isBestBaChoice = true,
                            mentorFeedback = "Pro-level BA facilitation! MoSCoW protects MVP viability, and the RTM catches both orphan requirements (gold-plating) and untested needs.",
                            redirectHint = "Inspect the RTM Traceability Check below, then rate your stories in the Workbench."
                        ),
                        StepDecisionOption(
                            label = "Quietly leave it off the backlog without telling anyone",
                            isBestBaChoice = false,
                            mentorFeedback = "Never hide exclusions—make 'Won't Have This Release' explicit and agreed with stakeholders!",
                            redirectHint = "Document explicit Won't-Have decisions with Marcus (PO) and pin them in the Meeting Log."
                        )
                    )
                ),
                labType = InteractiveLabType.RTM_TRACEABILITY_CHECK,
                reflectionPrompt = "Which items are true Must-Haves vs. explicitly Won't-Have for Release 1 of $title?",
                reflectionStarter = "Must-Have (~60% effort): $storyCode and core guardrails around \"$topConstraint\". Won't-Have (Phase 2): non-essential dashboards and full platform redesign.",
                recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Open MoSCoW Workbench",
                        target = ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH
                    ),
                    StepActionRedirect(
                        label = "Align Scope with Marcus",
                        target = ConfusionActionTarget.ASK_PRODUCT_OWNER,
                        prefillQuestion = "Marcus, let's check our MoSCoW balance on $title so Must-Haves stay near ~60% of capacity and every requirement traces cleanly in our RTM."
                    )
                )
            ),
            BALifecycleStep(
                id = "p2_scope_raid_added",
                stepCode = "2.5",
                phase = BALifecyclePhase.REQUIREMENTS_ELICITATION,
                title = "Scope Boundaries & RAID Log",
                skillTag = "Added BA Essential",
                isAddedEnhancement = true,
                whenToUse = "Added enhancement: Lock explicit In-Scope vs. Out-of-Scope boundaries and capture Risks, Assumptions, Issues & Dependencies (RAID) before entering Strategy & Design.",
                companyMission = "Prevent mid-project scope creep on $title by explicitly documenting what is OUT of scope and logging your top Assumptions & Dependencies in a living RAID register.",
                deliverableOutput = "In-Scope / Out-of-Scope Charter & Initial RAID Log",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Why do experienced Senior BAs explicitly write an 'Out-of-Scope' list and RAID log right at the end of Requirements Elicitation?",
                    options = listOf(
                        StepDecisionOption(
                            label = "So everyone shares one written contract on exclusions, unverified assumptions, and external dependencies before funding",
                            isBestBaChoice = true,
                            mentorFeedback = "Spot on! Making 'Out-of-Scope' and dependencies explicit stops silent scope creep and protects both budget and delivery dates.",
                            redirectHint = "Complete the Scope & RAID guardrails checklist below."
                        ),
                        StepDecisionOption(
                            label = "Only Project Managers care about risks and dependencies, not BAs",
                            isBestBaChoice = false,
                            mentorFeedback = "BAs uncover requirement, data, and integration dependencies every day—logging them early saves sprints!",
                            redirectHint = "Capture key assumptions & dependencies in your Analysis Workbench Risk notes."
                        ),
                        StepDecisionOption(
                            label = "Keep boundaries vague so stakeholders feel flexible",
                            isBestBaChoice = false,
                            mentorFeedback = "Ambiguous scope creates endless mid-sprint conflict between Business and Engineering.",
                            redirectHint = "Write explicit In-Scope and Out-of-Scope boundaries below."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "In-Scope: Core workflow ($storyCode) & agreed FR/NFR baseline",
                    "Out-of-Scope: Full UI/brand overhaul & unrelated Phase 2 features",
                    "Assumptions logged: Finance validation & third-party SLA behavior",
                    "Dependencies logged: External gateway sandbox, Security/Legal review"
                ),
                reflectionPrompt = "List 1 explicit Out-of-Scope boundary and 1 critical Dependency for $title:",
                reflectionStarter = "Out-of-Scope: Rebuilding unrelated screens. Dependency: Upstream third-party sandbox availability and Finance cost validation.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Log Risks in Workbench",
                        target = ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH
                    )
                )
            ),

            // =========================================================================
            // PHASE 3: STRATEGIC ANALYSIS & BUSINESS CASE ("Is the change worth doing?")
            // =========================================================================
            BALifecycleStep(
                id = "p3_pestel_swot",
                stepCode = "3.1",
                phase = BALifecyclePhase.STRATEGIC_BUSINESS_CASE,
                title = "PESTEL & SWOT Context Scan",
                skillTag = "Strategic Analysis",
                whenToUse = "Before asking executives for funding, to prove you understand external market/legal forces and internal strengths/weaknesses.",
                companyMission = "Scan external macro factors (PESTEL: Political, Economic, Social, Technological, Environmental, Legal) and internal vs. external SWOT for $company's $title initiative.",
                deliverableOutput = "PESTEL External Scan & 2x2 SWOT Matrix",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "You're classifying 'PCI payment privacy regulations' and 'our legacy synchronous API' into SWOT/PESTEL. Where does each belong?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Privacy regulations = External Legal (PESTEL) / Threat constraint; Legacy API = Internal Weakness (SWOT)",
                            isBestBaChoice = true,
                            mentorFeedback = "Sharp strategic thinking! Separating internal capabilities (Strengths/Weaknesses) from external environment (PESTEL/Opportunities/Threats) keeps strategy grounded.",
                            redirectHint = "Complete the PESTEL & SWOT review checklist below."
                        ),
                        StepDecisionOption(
                            label = "Both are Internal Weaknesses because our team deals with them",
                            isBestBaChoice = false,
                            mentorFeedback = "Regulations come from outside the company—they belong in PESTEL (Legal) and external context, not internal weaknesses.",
                            redirectHint = "Remember: Internal = inside the company; External = outside forces you must adapt to."
                        ),
                        StepDecisionOption(
                            label = "Skip PESTEL & SWOT on IT software projects—they are only for MBA exams",
                            isBestBaChoice = false,
                            mentorFeedback = "Ignoring Legal/Regulatory or Competitor threats gets IT projects cancelled mid-flight!",
                            redirectHint = "Check the 6 PESTEL lenses below and note the #1 external pressure on $title."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Political & Legal: Regulatory, privacy & consumer protection rules ($topConstraint)",
                    "Economic & Social: Budget pressure & customer demand for fast, reliable self-service",
                    "Technological & Environmental: Modern async APIs, observability & sustainable architecture",
                    "SWOT Balance: Leverage brand/team Strengths to eliminate legacy Weaknesses & capture conversion Opportunities"
                ),
                reflectionPrompt = "What is the #1 Internal Weakness and #1 External Threat/Legal factor shaping $title?",
                reflectionStarter = "Internal Weakness: legacy synchronous bottlenecks and manual support workarounds. External Legal/Threat: strict compliance obligations ($topConstraint) and faster competitors.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Test Strategy with Elena",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, from a PESTEL and SWOT standpoint on $title, which external legal or competitive threats make acting now urgent?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p3_force_field",
                stepCode = "3.2",
                phase = BALifecyclePhase.STRATEGIC_BUSINESS_CASE,
                title = "Interactive Force Field Analysis",
                skillTag = "Change Force Scoring",
                whenToUse = "To visually compare Driving Forces pushing for change against Restraining Forces resisting it—and decide how to reduce friction.",
                companyMission = "Score the Driving Forces (revenue loss, customer pain, tech debt) vs. Restraining Forces (budget, integration risk, downtime) from 1–5 to inspect the net change momentum.",
                deliverableOutput = "Force Field Scoreboard & Assumption Notes",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Your Force Field Analysis yields Driving = 13 vs. Restraining = 11 (Net +2). Does a positive net score equal formal project approval?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Yes—any net positive score means Steering Committee approval is automatic",
                            isBestBaChoice = false,
                            mentorFeedback = "Careful! Force Field scores are illustrative judgement aids—not formal approval or proof of feasibility.",
                            redirectHint = "Play with the interactive Force Field Sliders below and record the assumptions behind your scores!"
                        ),
                        StepDecisionOption(
                            label = "No—it shows directional balance and highlights which restraining forces to mitigate, with assumptions documented",
                            isBestBaChoice = true,
                            mentorFeedback = "Exactly! Great BAs use Force Field to ask: 'How do we lower the restraining forces (e.g., staged rollout to cut downtime risk)?'",
                            redirectHint = "Adjust the live Force Field Sliders below and watch the tug-of-war meter update!"
                        ),
                        StepDecisionOption(
                            label = "Inflate Driving scores to 5/5 so leadership says yes faster",
                            isBestBaChoice = false,
                            mentorFeedback = "Never cook scores—objective honesty builds executive trust and prevents painful delivery surprises.",
                            redirectHint = "Score each force realistically below."
                        )
                    )
                ),
                labType = InteractiveLabType.FORCE_FIELD_SLIDERS,
                reflectionPrompt = "Which Restraining Force is biggest on $title, and how can your plan reduce it?",
                reflectionStarter = "Biggest restraining force: deployment downtime & third-party integration risk. Mitigation: staged rollout with monitoring and rollback safeguards.",
                recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Weigh Trade-Offs in Roundtable",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Team, in our Force Field analysis for $title, how can we shrink restraining forces like integration risk and deployment downtime?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p3_roi",
                stepCode = "3.3",
                phase = BALifecyclePhase.STRATEGIC_BUSINESS_CASE,
                title = "ROI Model & Financial Caution Check",
                skillTag = "Financial Validation",
                whenToUse = "When estimating financial value for a Business Case alongside Finance.",
                companyMission = "Run the interactive ROI model below—and apply the critical BA financial caution: recovered revenue is NOT pure profit, and a single sprint cost is NOT total cost of ownership!",
                deliverableOutput = "Finance-validated ROI & Sensitivity Assumptions",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "A simplified calculation shows $50k/day x 30 days = $1.5M against a $15k sprint cost (9,900% ROI!). What must you flag before presenting this to the Board?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Flag that revenue != profit, validate true recoverable margin, include full ongoing/TCO costs, ramp-up, and Finance sign-off",
                            isBestBaChoice = true,
                            mentorFeedback = "Outstanding financial acumen! Finance managers respect BAs who highlight margin, ongoing run costs, attribution, and sensitivity instead of hype.",
                            redirectHint = "Experiment with the interactive ROI Calculator Lab below to see how realistic margin & TCO change the payback!"
                        ),
                        StepDecisionOption(
                            label = "Put '9,900% Guaranteed ROI!' in giant bold text on Slide 1",
                            isBestBaChoice = false,
                            mentorFeedback = "The CFO will tear that apart in 10 seconds! Never confuse illustrative revenue math with audited net profit.",
                            redirectHint = "Test a conservative margin & full implementation cost in the ROI Lab below."
                        ),
                        StepDecisionOption(
                            label = "Exclude all financial estimates from the Business Case",
                            isBestBaChoice = false,
                            mentorFeedback = "Decision-makers need financial framing—just show transparent assumptions and conservative/base/optimistic sensitivity.",
                            redirectHint = "Use the ROI Lab below to model realistic costs and recoverable benefits."
                        )
                    )
                ),
                labType = InteractiveLabType.ROI_FINANCE_LAB,
                reflectionPrompt = "List 2 financial assumptions you must validate with Finance before locking the Business Case:",
                reflectionStarter = "1) True net contribution margin on recovered conversions (not gross revenue). 2) Full total cost including QA, monitoring, training, and ongoing cloud run costs.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Validate ROI Assumptions with Elena",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, before putting our ROI model in the Business Case for $title, what margin, ongoing operational cost, and payback horizon will Finance require?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p3_business_case",
                stepCode = "3.4",
                phase = BALifecyclePhase.STRATEGIC_BUSINESS_CASE,
                title = "Steering Committee Business Case & Go/No-Go",
                skillTag = "Executive Decision Pack",
                whenToUse = "To secure formal Go/No-Go funding approval from the Sponsor and Steering Committee.",
                companyMission = "Assemble the 9-part Steering Committee pack for $title—always comparing options including 'Do Nothing', surfacing risks & rollback plans, and requesting a clear Go/No-Go decision.",
                deliverableOutput = "Executive Business Case & Go/No-Go Recommendation",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Why should every credible BA Business Case include 'Option 0: Do Nothing' alongside the recommended solution?",
                    options = listOf(
                        StepDecisionOption(
                            label = "It quantifies the baseline cost of inaction so executives can compare risk, cost, and ROI objectively",
                            isBestBaChoice = true,
                            mentorFeedback = "Spot on! Comparing 'Do Nothing' vs. 'Staged Modernisation' vs. 'Full Rebuild' shows balanced judgement and wins Steering Committee trust.",
                            redirectHint = "Verify all key Business Case components below before moving to Phase 4 Process Modelling."
                        ),
                        StepDecisionOption(
                            label = "Only to pad the slide deck length",
                            isBestBaChoice = false,
                            mentorFeedback = "Executives value concise options analysis—'Do Nothing' is the real baseline every investment must beat.",
                            redirectHint = "Review the Steering Committee checklist below."
                        ),
                        StepDecisionOption(
                            label = "Skip options—only present the one solution Engineering prefers",
                            isBestBaChoice = false,
                            mentorFeedback = "Presenting only one option looks biased and leaves leadership asking 'What else did you consider?'",
                            redirectHint = "Compare at least 3 options: Do Nothing, Phased Modernisation, and Full Replacement."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Executive summary & explicit Go / No-Go decision requested",
                    "Current problem, verified evidence & root-cause summary",
                    "Options compared (including Option 0: Do Nothing)",
                    "Recommended staged scope, measurable KPIs & financial sensitivity",
                    "Technical, operational & security risks + rollback & governance plan"
                ),
                reflectionPrompt = "Write your 2-sentence Steering Committee recommendation for $title:",
                reflectionStarter = "Recommend Go for staged modernisation of $title targeting \"$topMetric\", delivered with monitoring, rollback safeguards, and Finance validation of benefit assumptions.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Pitch Go/No-Go to Elena",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, we've compared Do Nothing vs. staged modernisation for $title with rollback safeguards and KPIs. Are you ready to give Go/No-Go backing so we can pin it in the Meeting Log?"
                    ),
                    StepActionRedirect(
                        label = "Pin Decision in Meeting Log",
                        target = ConfusionActionTarget.OPEN_MEETING_LOG
                    )
                )
            ),

            // =========================================================================
            // PHASE 4: PROCESS MODELLING ("How should the process work?")
            // =========================================================================
            BALifecycleStep(
                id = "p4_as_is_bottleneck",
                stepCode = "4.1",
                phase = BALifecyclePhase.PROCESS_MODELLING,
                title = "As-Is Process Map & Bottleneck Detection",
                skillTag = "As-Is BPMN Analysis",
                whenToUse = "After Go approval, to create a shared visual blueprint of how work actually flows today—and prove where it breaks.",
                companyMission = "Walk through the As-Is steps of $title below and tap the exact bottleneck node where synchronous waiting or manual handoffs cause failure!",
                deliverableOutput = "Validated As-Is BPMN 2.0 & Bottleneck Highlight",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Is a BPMN process model meant only for Software Engineers as a technical architecture diagram?",
                    options = listOf(
                        StepDecisionOption(
                            label = "No—it is a shared blueprint aligning Business, Support, Product, and Engineering on steps, handoffs, and bottlenecks",
                            isBestBaChoice = true,
                            mentorFeedback = "Yes! BPMN pools, lanes, gateways, and message flows bridge business operations and software systems so everyone speaks the same language.",
                            redirectHint = "Tap the bottleneck step in the interactive BPMN Flow Inspector below!"
                        ),
                        StepDecisionOption(
                            label = "Yes—only architects should ever read or review BPMN diagrams",
                            isBestBaChoice = false,
                            mentorFeedback = "If Business and Support can't read the process model, operational handoffs and customer communications get missed!",
                            redirectHint = "Explore the As-Is -> To-Be BPMN Map below."
                        ),
                        StepDecisionOption(
                            label = "Skip As-Is mapping and jump straight to To-Be screens",
                            isBestBaChoice = false,
                            mentorFeedback = "Skipping As-Is means you risk carrying hidden legacy bottlenecks or manual compliance steps straight into the new system.",
                            redirectHint = "Pinpoint the exact As-Is bottleneck step in the lab below."
                        )
                    )
                ),
                labType = InteractiveLabType.BPMN_BOTTLENECK_MAP,
                reflectionPrompt = "Where is the single biggest As-Is bottleneck on $title, and what happens to the customer when it fails?",
                reflectionStarter = "Bottleneck: synchronous external wait that can time out, leaving the user with a generic error while backend state remains unknown.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Walk Through As-Is with Priya",
                        target = ConfusionActionTarget.ASK_DEVELOPER,
                        prefillQuestion = "Priya, looking at our As-Is flow for $title, can you confirm the exact timeout threshold and what happens to state when the external call delays?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p4_to_be_safeguards",
                stepCode = "4.2",
                phase = BALifecyclePhase.PROCESS_MODELLING,
                title = "To-Be BPMN 2.0 & Design Safeguards",
                skillTag = "To-Be Process Design",
                whenToUse = "To design the improved future workflow using BPMN events, gateways, message flows, and built-in operational safeguards.",
                companyMission = "Design the To-Be flow with fast receipt acknowledgement, unique transaction references, reliable async processing, idempotency, controlled retries, and reconciliation.",
                deliverableOutput = "To-Be BPMN 2.0 Model with Safeguards",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "In your To-Be checkout process, a payment fails. Should the system automatically retry EVERY failed payment 5 times?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Yes—retrying every failure maximizes conversion",
                            isBestBaChoice = false,
                            mentorFeedback = "Big trap! Blindly retrying insufficient funds, stolen cards, or non-idempotent requests causes duplicate charges and gateway blocks.",
                            redirectHint = "Check the Design Safeguards checklist below—only eligible transient errors should follow controlled retry rules."
                        ),
                        StepDecisionOption(
                            label = "No—only retry eligible transient errors with idempotency keys, max attempts, backoff, and dead-letter reconciliation",
                            isBestBaChoice = true,
                            mentorFeedback = "Senior-level systems awareness! Separating retryable transient timeouts from permanent card declines protects both customers and Finance.",
                            redirectHint = "Review the BPMN element & safeguard checklist below."
                        ),
                        StepDecisionOption(
                            label = "Never retry anything—always force the customer to re-enter their card",
                            isBestBaChoice = false,
                            mentorFeedback = "Forcing manual re-entry on a brief blip hurts conversion AND risks duplicate charges if the first attempt was still processing.",
                            redirectHint = "Balance controlled retries for transient blips with clear Pending status visibility."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "BPMN Elements mapped: Start Event, Tasks, Gateways ('Is payment confirmed?'), Message Flows, Intermediate & End Events",
                    "Idempotency key prevents duplicate charges across retries/refreshes",
                    "Controlled retry policy: retryable error list, max attempts, backoff & stopping rules",
                    "Dead-letter queue, observability alerts & Finance/Support reconciliation path"
                ),
                reflectionPrompt = "Which 2 To-Be design safeguards are most critical to protect customers on $title?",
                reflectionStarter = "1) Unique transaction reference + idempotency key to stop duplicate charges. 2) Clear Pending/Successful/Failed status updates with dead-letter escalation.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Validate To-Be with Priya (Dev)",
                        target = ConfusionActionTarget.ASK_DEVELOPER,
                        prefillQuestion = "Priya, for our To-Be BPMN on $title, let's confirm idempotency, retryable vs. non-retryable failures, and dead-letter reconciliation rules."
                    )
                )
            ),
            BALifecycleStep(
                id = "p4_dual_validation",
                stepCode = "4.3",
                phase = BALifecyclePhase.PROCESS_MODELLING,
                title = "Engineering & Business Dual Validation",
                skillTag = "Cross-Functional Sign-Off",
                whenToUse = "After drafting the To-Be BPMN, before slicing Sprint stories—so Engineering validates feasibility and Business validates operational fit.",
                companyMission = "Validate the To-Be model with Engineering first (remember: BA facilitates & records; Engineering owns technical design!), then revisit with Business stakeholders.",
                deliverableOutput = "Validated To-Be Blueprint & Open Design Decisions Log",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "During To-Be validation, Lead Dev flags 4 edge cases (delayed provider responses, duplicate prevention, failed messages, reconciliation). Who owns the technical architecture solution?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Engineering owns technical design; the BA facilitates business rules, records design decisions, and updates requirements/models",
                            isBestBaChoice = true,
                            mentorFeedback = "Spot-on role clarity! Respecting Engineering ownership while driving business-rule clarity makes developers LOVE working with you.",
                            redirectHint = "Bring Dev and Business together in the Roundtable to lock the final process changes."
                        ),
                        StepDecisionOption(
                            label = "The BA dictates exact database tables and message-broker code to Engineering",
                            isBestBaChoice = false,
                            mentorFeedback = "Overstepping into technical design creates friction and brittle specs. Focus on the WHAT, business rules, and NFRs!",
                            redirectHint = "Ask Priya for feasible technical options, then confirm business impact with Elena."
                        ),
                        StepDecisionOption(
                            label = "Ignore delayed responses until after Go-Live",
                            isBestBaChoice = false,
                            mentorFeedback = "Unresolved delayed responses are exactly what caused the manual support nightmare in the first place!",
                            redirectHint = "Log every open design question and resolve it before Sprint 1."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Walked To-Be BPMN with Engineering and recorded all technical edge-case questions",
                    "Kept role boundaries clear: BA defines business rules/outcomes; Engineering owns tech design",
                    "Revisited updated To-Be process with Business & Support stakeholders",
                    "Pinned final process agreement in the Meeting Log"
                ),
                reflectionPrompt = "What design question did Engineering raise, and how will Business & Support handle the agreed outcome?",
                reflectionStarter = "Engineering flagged delayed provider callbacks; Business agreed to show Pending status and never ask customers to pay twice before checking authoritative status.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Run Dual Validation Roundtable",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Elena and Priya, let's confirm our To-Be process for $title works both technically and operationally so we can pin this process sign-off."
                    )
                )
            ),
            BALifecycleStep(
                id = "p4_exception_paths_added",
                stepCode = "4.4",
                phase = BALifecyclePhase.PROCESS_MODELLING,
                title = "Exception & Non-Happy-Path Matrix",
                skillTag = "Added BA Essential",
                isAddedEnhancement = true,
                whenToUse = "Added enhancement: Explicitly map timeout, partial-failure, permission-denied, and manual-escalation paths so nothing falls through the cracks.",
                companyMission = "Most junior BAs only model the happy path. Document the 4 failure/exception triggers for $title, the exact user message, and the support escalation rule.",
                deliverableOutput = "Exception & Error-State Handling Matrix",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Why do Senior BAs build an explicit Exception Path Matrix right alongside the To-Be BPMN?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Because 80% of production incidents and QA defects live in timeout, invalid-state, and partial-failure paths",
                            isBestBaChoice = true,
                            mentorFeedback = "Truth! Mapping exceptions upfront eliminates generic 'Something went wrong' errors and gives QA exact negative test scenarios.",
                            redirectHint = "Confirm your top exception paths with Devon (QA)!"
                        ),
                        StepDecisionOption(
                            label = "Exceptions are rare, so one generic error popup is fine",
                            isBestBaChoice = false,
                            mentorFeedback = "Watch out! In real production UAT failures, showing a generic 'Something went wrong' error causes confused users to retry blindly and trigger duplicate records or double charges!",
                            redirectHint = "Specify distinct messages for Pending, Declined, Validation Error, and System Timeout."
                        ),
                        StepDecisionOption(
                            label = "Let Customer Support improvise how to handle failures after launch",
                            isBestBaChoice = false,
                            mentorFeedback = "Improvised support handling creates inconsistent customer outcomes and audit gaps.",
                            redirectHint = "Define clear exception paths and feed them straight into Phase 6 SOPs."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Invalid Input Exception -> inline validation message, zero submission",
                    "Gateway Timeout / Delayed Callback -> show Processing + unique reference, never generic fail",
                    "Duplicate Submission -> return existing transaction state via idempotency",
                    "Permanent Failure / Unresolved Dead-Letter -> clear customer guidance + Support/Finance escalation"
                ),
                reflectionPrompt = "Describe one non-happy-path failure on $storyCode and the exact user-visible behavior required:",
                reflectionStarter = "If the upstream provider delays >5s on $storyCode, show 'Processing' with the transaction ID and poll/notify asynchronously instead of showing a generic failure.",
                recommendedPersona = StakeholderPersona.QA_TESTER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Review Exceptions with Devon (QA)",
                        target = ConfusionActionTarget.ASK_QA_TESTER,
                        prefillQuestion = "Devon, which exception or negative-flow scenarios on $storyCode still need explicit error messages and fallback rules?"
                    )
                )
            ),

            // =========================================================================
            // PHASE 5: AGILE SCRUM EXECUTION ("How will we deliver it?")
            // =========================================================================
            BALifecycleStep(
                id = "p5_scrum_stories",
                stepCode = "5.1",
                phase = BALifecyclePhase.AGILE_SCRUM_EXECUTION,
                title = "Epics, User Stories (4 Cs) & Scrum Roles",
                skillTag = "Agile Story Crafting",
                whenToUse = "When breaking approved scope into deliverable Sprint increments while collaborating cleanly with PO, Scrum Master, and Developers.",
                companyMission = "Slice Epics into crisp User Stories ('As a role, I want a capability, so that a benefit') applying the 4 Cs: Card, Conversation, Confirmation, and Context.",
                deliverableOutput = "Ordered Product Backlog with 4 Cs User Stories",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "During Daily Scrum, a developer says the external provider's test sandbox is down. What is the BA's right move?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Turn Daily Scrum into a 45-minute management status interrogation",
                            isBestBaChoice = false,
                            mentorFeedback = "No! Daily Scrum is <=15 minutes for the team's daily plan—never turn it into a management status meeting.",
                            redirectHint = "Help clarify provider test requirements offline while the Scrum Master escalates the blocker."
                        ),
                        StepDecisionOption(
                            label = "Confirm the provider's test requirements offline and partner with the Scrum Master to escalate the impediment",
                            isBestBaChoice = true,
                            mentorFeedback = "A+ Agile teamwork! Respecting the 15-minute Daily Scrum box and collaborating with the Scrum Master keeps velocity flowing.",
                            redirectHint = "Check your Kanban Backlog stories and verify each follows the 4 Cs."
                        ),
                        StepDecisionOption(
                            label = "Re-assign developers' tasks yourself and convert Story Points into exact hours",
                            isBestBaChoice = false,
                            mentorFeedback = "Developers self-select by capacity, and Story Points measure relative effort, complexity & uncertainty—never exact hours!",
                            redirectHint = "Support backlog clarity and let PO own priority while Dev owns estimates."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Card: Crisp 'As a [role], I want [capability], so that [benefit]' format",
                    "Conversation: Clarified edge cases with PO, Dev & QA before Sprint Planning",
                    "Confirmation: Objective, testable Acceptance Criteria attached",
                    "Context: Linked back to Business Need / RTM & relative Story Points (not hours)"
                ),
                reflectionPrompt = "Draft or refine a crisp User Story for $title using 'As a..., I want..., so that...':",
                reflectionStarter = "As a customer of $company, I want clear real-time status tracking on $storyCode so that I never worry about duplicate submissions or lost requests.",
                recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Open Agile Kanban Board",
                        target = ConfusionActionTarget.OPEN_KANBAN
                    ),
                    StepActionRedirect(
                        label = "Refine Backlog with Marcus",
                        target = ConfusionActionTarget.ASK_PRODUCT_OWNER,
                        prefillQuestion = "Marcus, let's check if $storyCode satisfies the 4 Cs and Definition of Ready before Sprint 1 kickoff."
                    )
                )
            ),
            BALifecycleStep(
                id = "p5_gwt_ac",
                stepCode = "5.2",
                phase = BALifecyclePhase.AGILE_SCRUM_EXECUTION,
                title = "Given/When/Then Acceptance Criteria & DoR/DoD",
                skillTag = "Testable AC Mastery",
                whenToUse = "During Backlog Refinement so every story meets Definition of Ready (DoR) and has an unambiguous Definition of Done (DoD).",
                companyMission = "Ensure stories cover Valid Request, Invalid Request, and Still-Processing/Edge states in Given/When/Then format—agreed with Business, Dev, and QA.",
                deliverableOutput = "Testable Given/When/Then AC & DoR/DoD Alignment",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Lead Dev asks mid-sprint: 'How many automatic retries should we allow on a failed payment?' What should the BA do?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Pick a random number like '3 retries' on the spot so coding continues",
                            isBestBaChoice = false,
                            mentorFeedback = "Never guess business rules! Retrying the wrong error type creates compliance and customer billing incidents.",
                            redirectHint = "Clarify retryable error rules with Business & Engineering and document exact testable criteria."
                        ),
                        StepDecisionOption(
                            label = "Clarify with Business which failures are retryable, then define a safe, testable rule with Engineering (max attempts, backoff, stopping & status)",
                            isBestBaChoice = true,
                            mentorFeedback = "Textbook Senior BA execution! Turning a vague question into a safe, documented, testable rule prevents production disasters.",
                            redirectHint = "Open Kanban to add or tighten Given/When/Then acceptance criteria on your stories!"
                        ),
                        StepDecisionOption(
                            label = "Tell Dev to decide business policy themselves",
                            isBestBaChoice = false,
                            mentorFeedback = "Engineering owns technical mechanism, but Business + BA must define which customer/payment scenarios are eligible!",
                            redirectHint = "Facilitate a fast Business + Dev alignment check."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Valid path AC: Given valid input, When submitted, Then fast acknowledgement & accurate state",
                    "Invalid path AC: Given invalid data, When submitted, Then clear validation message & zero backend call",
                    "In-Progress / Edge AC: Given pending result, When user views screen, Then accurate Processing state shown",
                    "DoR & DoD confirmed across Product Owner, Developer & QA"
                ),
                reflectionPrompt = "Write one Given / When / Then acceptance criterion for $storyCode:",
                reflectionStarter = "Given an accepted request with no final gateway response yet, when the customer views $storyCode, then the UI displays Processing with the transaction reference rather than a failure.",
                recommendedPersona = StakeholderPersona.QA_TESTER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Edit AC on Kanban Board",
                        target = ConfusionActionTarget.OPEN_KANBAN
                    ),
                    StepActionRedirect(
                        label = "Audit AC with Devon (QA)",
                        target = ConfusionActionTarget.ASK_QA_TESTER,
                        prefillQuestion = "Devon, can you review our Given/When/Then acceptance criteria on $storyCode and point out any vague wording or missing negative flows?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p5_uat_defects",
                stepCode = "5.3",
                phase = BALifecyclePhase.AGILE_SCRUM_EXECUTION,
                title = "UAT Execution, Defect Triage & Sprint Review",
                skillTag = "UAT & Defect Governance",
                whenToUse = "Once features pass technical QA and need business User Acceptance Testing (UAT) against agreed acceptance criteria.",
                companyMission = "Run the interactive UAT Triage Simulator below! Spot the failing scenario, log a defect linked to the exact acceptance criterion, and understand QA vs. UAT ownership.",
                deliverableOutput = "UAT Test Results, Defect Log & Sprint Review/Retro Actions",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "QA passed automated tests, and now UAT finds that a failed payment displays 'Generic Error 500' instead of the agreed support guidance. What happens next?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Report the mismatch against the exact AC, QA logs a defect & retests the fix, and the authorised Business/PO gives final acceptance",
                            isBestBaChoice = true,
                            mentorFeedback = "Flawless UAT governance! Remember: QA verifies software quality; UAT supports business acceptance—and the BA supports UAT without signing off for the business.",
                            redirectHint = "Complete the interactive UAT Pass/Fail Defect Triage Lab below!"
                        ),
                        StepDecisionOption(
                            label = "The BA signs off UAT anyway so the sprint looks green on the burndown chart",
                            isBestBaChoice = false,
                            mentorFeedback = "Two big no-nos: never waive broken AC for vanity metrics, and the BA never signs off business acceptance!",
                            redirectHint = "Practice spotting and triaging the UAT defect in the lab below."
                        ),
                        StepDecisionOption(
                            label = "Close the project—QA already verified it so UAT is optional",
                            isBestBaChoice = false,
                            mentorFeedback = "QA and UAT serve different purposes! UAT proves the solution actually satisfies real business needs.",
                            redirectHint = "Run every UAT case in the interactive triage lab below."
                        )
                    )
                ),
                labType = InteractiveLabType.UAT_DEFECT_TRIAGE,
                reflectionPrompt = "Note the UAT defect you caught and how you will verify the fix before Sprint Review:",
                reflectionStarter = "Logged UAT defect on failed-payment messaging (generic error shown instead of agreed support path). Linked to AC; retest required before PO/Sponsor sign-off.",
                recommendedPersona = StakeholderPersona.QA_TESTER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Review UAT with Devon (QA)",
                        target = ConfusionActionTarget.ASK_QA_TESTER,
                        prefillQuestion = "Devon, let's walk through our UAT scenarios and defect retest checklist on $title before asking Business for final acceptance."
                    ),
                    StepActionRedirect(
                        label = "Move Verified Stories on Kanban",
                        target = ConfusionActionTarget.OPEN_KANBAN
                    )
                )
            ),
            BALifecycleStep(
                id = "p5_release_rollback_added",
                stepCode = "5.4",
                phase = BALifecyclePhase.AGILE_SCRUM_EXECUTION,
                title = "Release Readiness & Rollback Gate",
                skillTag = "Added BA Essential",
                isAddedEnhancement = true,
                whenToUse = "Added enhancement: Confirm operational Go-Live readiness, feature flags, telemetry alerts, and rollback triggers before releasing to customers.",
                companyMission = "Before flipping the launch switch on $title, verify monitoring alerts, canary rollout plan, and instant rollback criteria with Dev, QA, and Business.",
                deliverableOutput = "Go-Live Readiness Checklist & Rollback Trigger Plan",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "All UAT cases just passed! Why do top-performing teams run a Release Readiness & Rollback Gate before full Go-Live?",
                    options = listOf(
                        StepDecisionOption(
                            label = "To verify live alerts, staged rollout, and clear rollback triggers so any unexpected traffic spike can be reversed safely in minutes",
                            isBestBaChoice = true,
                            mentorFeedback = "Real-company readiness! Staged rollout + live monitoring + pre-agreed rollback thresholds turn stressful launches into calm operations.",
                            redirectHint = "Complete the Release Readiness checklist below, then advance to Phase 6 Change Management!"
                        ),
                        StepDecisionOption(
                            label = "Rollback plans show lack of confidence in the team",
                            isBestBaChoice = false,
                            mentorFeedback = "High-trust engineering organizations ALWAYS prepare rollback plans—hope is not a deployment strategy!",
                            redirectHint = "Verify every readiness safeguard below."
                        ),
                        StepDecisionOption(
                            label = "Skip monitoring dashboards until a month after launch",
                            isBestBaChoice = false,
                            mentorFeedback = "Without Day-1 telemetry, you can't detect silent failures OR measure your post-launch KPIs!",
                            redirectHint = "Confirm live KPI & error telemetry is active before Go-Live."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Staged rollout / feature flag configured for low-risk ramp-up",
                    "Live telemetry alerts active for timeouts, error rates & queue depth",
                    "Clear rollback trigger thresholds & incident owner agreed",
                    "Business acceptance formally signed by Sponsor / Product Owner"
                ),
                reflectionPrompt = "Define one clear rollback trigger metric for launching $title:",
                reflectionStarter = "Trigger immediate rollback if timeout rate exceeds 5% or duplicate transaction alerts spike during the first 30 minutes of staged rollout.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Confirm Go-Live Gate in Roundtable",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Team, before Go-Live on $title, can Dev, QA, PO, and Business confirm our telemetry alerts, staged rollout, and rollback triggers?"
                    )
                )
            ),

            // =========================================================================
            // PHASE 6: CHANGE MANAGEMENT & VALUE ("How will people adopt & measure value?")
            // =========================================================================
            BALifecycleStep(
                id = "p6_impact_adkar_sop",
                stepCode = "6.1",
                phase = BALifecyclePhase.CHANGE_MANAGEMENT,
                title = "Impact Assessment, ADKAR & Updated SOPs",
                skillTag = "Adoption & Enablement",
                whenToUse = "Before and during Go-Live—because a deployed software feature is NOT automatically a successful business change!",
                companyMission = "Assess impact across Support, Finance, IT Ops, Dev, Customers & Management; execute all 5 ADKAR stages; and replace outdated SOPs with the new Pending / Successful / Failed workflow.",
                deliverableOutput = "Change Impact Assessment, ADKAR Plan, Training Guide & Updated SOPs",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "The new async checkout is live in production, but Customer Support is still telling callers with 'Pending' payments to pay again! What phase was missed?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Change Management—Support needed ADKAR enablement, a Pending/Successful/Failed status guide, and updated SOPs",
                            isBestBaChoice = true,
                            mentorFeedback = "Bullseye! 'A deployed system is not automatically a successful change.' Without updated SOPs and ADKAR training, human habits undo technical fixes!",
                            redirectHint = "Toggle through all 5 ADKAR stages & Old vs. New SOPs in the interactive lab below!"
                        ),
                        StepDecisionOption(
                            label = "Engineering wrote buggy code—roll back the whole release",
                            isBestBaChoice = false,
                            mentorFeedback = "The code worked as designed! The gap was human adoption, training, and outdated support procedures.",
                            redirectHint = "Compare Old vs. New SOP procedures in the interactive switcher below."
                        ),
                        StepDecisionOption(
                            label = "Send one long email on launch morning and consider training complete",
                            isBestBaChoice = false,
                            mentorFeedback = "An email creates Awareness at best—real adoption requires Desire, Knowledge, Ability (staging practice), and Reinforcement (ADKAR)!",
                            redirectHint = "Walk through all 5 ADKAR stages in the lab below."
                        )
                    )
                ),
                labType = InteractiveLabType.ADKAR_SOP_SWITCHER,
                reflectionPrompt = "Which operational team is most impacted by $title, and what single SOP rule must change first?",
                reflectionStarter = "Customer Support is most impacted: replace 'check booking & ask customer to retry' with 'search by transaction reference, verify authoritative Pending/Successful/Failed status first'.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Align Rollout SOPs with Elena",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, for Change Management on $title, are Customer Support, Finance, and IT Ops trained on our updated SOPs and ADKAR rollout plan?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p6_kpis_closure",
                stepCode = "6.2",
                phase = BALifecyclePhase.CHANGE_MANAGEMENT,
                title = "Post-Launch KPIs & Benefits Realisation",
                skillTag = "Value Measurement",
                whenToUse = "After launch over a statistically comparable period to verify whether the original business objective was actually achieved.",
                companyMission = "Inspect the animated Before vs. After KPI dashboard below—check for seasonality and comparable timeframes—and compile the Closure & Benefits Realisation Report.",
                deliverableOutput = "Post-Launch KPI Report, Benefits Owner Plan & Closure Summary",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "One week after launch, checkout conversion jumps from 62.5% to 80% (+17.5 percentage points / +28% relative). Should you declare permanent victory after 7 days?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Celebrate the strong early signal, but check seasonality, campaigns, traffic mix, and track over comparable periods with an assigned Benefits Owner",
                            isBestBaChoice = true,
                            mentorFeedback = "True Principal BA wisdom! One week can be skewed by promotions or seasonality. Assigning a Benefits Owner & 30/60/90-day review proves lasting value.",
                            redirectHint = "Inspect the animated Before vs. After KPI Impact bars below!"
                        ),
                        StepDecisionOption(
                            label = "Close the project on Day 7 and archive all dashboards immediately",
                            isBestBaChoice = false,
                            mentorFeedback = "One week is too short to confirm sustained benefit or catch delayed edge-case regressions.",
                            redirectHint = "Set up comparable-period tracking and document lessons learned."
                        ),
                        StepDecisionOption(
                            label = "Change the KPI definition after launch so the numbers look even higher",
                            isBestBaChoice = false,
                            mentorFeedback = "Always use consistent KPI definitions between baseline and post-launch so comparisons stay honest!",
                            redirectHint = "Inspect the consistent Before vs. After metrics below."
                        )
                    )
                ),
                labType = InteractiveLabType.POST_LAUNCH_KPI_DELTA,
                reflectionPrompt = "Summarize the verified post-launch value and who should own ongoing 30/60/90-day benefits tracking for $title:",
                reflectionStarter = "Conversion rose +17.5 pts (62.5% -> 80%) and timeouts fell from 12% to 2%. Benefits Owner: Director of Operations, reviewing monthly over comparable periods.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Present Value Review in Roundtable",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Team, let's review our post-launch KPI outcomes vs. baseline on $title, assign our Benefits Owner, and capture lessons learned for Phase 2."
                    )
                )
            ),
            BALifecycleStep(
                id = "p6_hypercare_added",
                stepCode = "6.3",
                phase = BALifecyclePhase.CHANGE_MANAGEMENT,
                title = "Post-Launch Hypercare & Phase 2 Loop",
                skillTag = "Added BA Essential",
                isAddedEnhancement = true,
                whenToUse = "Added enhancement: Bridge launch day into BAU operations with a structured 2-week hypercare window and feed real user insights into Phase 2.",
                companyMission = "Complete the final real-company BA loop: define your 14-day hypercare triage channel, confirm zero-orphan defect handover to BAU, and prioritize the top Phase 2 opportunity.",
                deliverableOutput = "Hypercare Runbook, BAU Handover & Phase 2 Backlog Seed",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "During the first 10 days after Go-Live, Support logs 3 minor UX confusions and Finance requests a new reconciliation export. How should the BA handle them?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Triage urgent usability defects in Hypercare immediately, and route new feature wishes into the prioritized Phase 2 Backlog",
                            isBestBaChoice = true,
                            mentorFeedback = "Master-level BA closure! Separating live Hypercare stabilization from Phase 2 enhancements protects BAU stability while fueling continuous product value.",
                            redirectHint = "Complete the Hypercare & Closure checklist below to graduate all 6 BA Phases!"
                        ),
                        StepDecisionOption(
                            label = "Tell stakeholders the project is closed so no feedback will be recorded",
                            isBestBaChoice = false,
                            mentorFeedback = "Closing your ears post-launch destroys trust and misses high-ROI Phase 2 opportunities!",
                            redirectHint = "Capture real user feedback cleanly for the PO's Phase 2 roadmap."
                        ),
                        StepDecisionOption(
                            label = "Push all new feature wishes straight into production without testing",
                            isBestBaChoice = false,
                            mentorFeedback = "Unplanned changes during Hypercare risk destabilizing your newly launched release!",
                            redirectHint = "Stabilize first, then feed validated enhancements into Backlog Refinement."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "14-day Hypercare triage channel active across BA, Support, Dev & QA",
                    "Known minor limitations & owners formally handed over to BAU Operations",
                    "Post-launch user feedback captured & ranked for Phase 2 Backlog",
                    "Project Closure Report & Lessons Learned shared with Steering Committee"
                ),
                reflectionPrompt = "What is your #1 Lesson Learned and top Phase 2 recommendation for $title?",
                reflectionStarter = "Lesson learned: separating facts from hypotheses and mapping exception paths upfront prevented costly rework. Phase 2 top item: automated analytics & proactive notifications.",
                recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Plan Phase 2 with Marcus",
                        target = ConfusionActionTarget.ASK_PRODUCT_OWNER,
                        prefillQuestion = "Marcus, now that we've stabilized $title in Hypercare, which deferred Should/Could items should top our Phase 2 roadmap?"
                    ),
                    StepActionRedirect(
                        label = "Test Knowledge in BA Quiz",
                        target = ConfusionActionTarget.OPEN_QUIZ
                    )
                )
            )
        )

        val domainSteps = buildDomainComplianceSteps(project, storyCode, topConstraint, topMetric)
        val scaleSteps = if (project.difficultyTier >= ProjectDifficulty.PROFESSIONAL.tier) {
            buildEnterpriseScaleSteps(project, storyCode, topConstraint)
        } else {
            emptyList()
        }
        return coreSteps + domainSteps + scaleSteps
    }

    // --- Phase 7: Scenario-Adaptive Domain Data, Risk & Compliance Steps ---

    private fun buildDomainComplianceSteps(
        project: BAProject,
        storyCode: String,
        topConstraint: String,
        topMetric: String
    ): List<BALifecycleStep> {
        val domainKey = project.domain.trim().lowercase()
        val company = project.companyName
        val title = project.title

        val (step1Title, step1Tag, step1Mission, step1Deliverable, step1Prompt, step1Best, step1Trap, step1Checklist) = when {
            domainKey.contains("fintech") || domainKey.contains("finance") -> DomainStepBlueprint(
                title = "Financial Compliance, Audit Trail & Ledger Integrity",
                skillTag = "Fintech Governance",
                mission = "On $title at $company, financial errors create regulatory and trust risk. Lock down PCI-DSS/KYC rules, immutable audit logs, and ledger reconciliation controls before launch.",
                deliverable = "Fintech Compliance Matrix & Immutable Audit Spec",
                prompt = "A developer suggests storing only the latest invoice/payout balance and overwriting past states to save database space. What is the right BA call?",
                bestOption = "Require an append-only immutable audit trail with timestamps, actor IDs, and idempotency keys for full reconciliation",
                trapOption = "Allow overwriting balances to keep the schema simple and ship faster",
                checklist = listOf(
                    "Immutable audit log captures who, when, amount, status transition & reason",
                    "Idempotency key prevents duplicate charges, double payouts, or double invoicing",
                    "Daily automated Finance reconciliation flags mismatches between internal ledger & gateway",
                    "Sensitive PII & payment tokens masked in logs and support dashboards"
                )
            )
            domainKey.contains("health") -> DomainStepBlueprint(
                title = "Patient Privacy, Consent & Clinical Safety (HIPAA/GDPR)",
                skillTag = "HealthTech Safety",
                mission = "On $title at $company, patient data is strictly protected. Define role-based minimum-necessary access, explicit patient consent logs, and clinical fail-safe alerts.",
                deliverable = "PHI Privacy Spec, Consent Rules & Clinical Safety Gate",
                prompt = "Operations asks to email full patient appointment & medical notes in plain text to reduce support calls. How should the BA respond?",
                bestOption = "Block plain-text PHI emails; specify secure portal notifications with minimal metadata, consent checks, and audit logging",
                trapOption = "Approve plain-text medical emails since it improves short-term user convenience",
                checklist = listOf(
                    "Role-Based Access Control (RBAC) enforces minimum-necessary PHI visibility",
                    "Explicit timestamped patient consent captured before data sharing or reminders",
                    "Clinical safety escalations defined if automated sync or triage fails",
                    "Zero unmasked PHI in crash logs, analytics events, or SMS/email previews"
                )
            )
            domainKey.contains("logistics") -> DomainStepBlueprint(
                title = "Real-Time Telemetry SLAs & Offline Field Fallbacks",
                skillTag = "Logistics Resilience",
                mission = "On $title at $company, drivers and warehouse teams operate in patchy signal zones. Specify offline queueing, scan reconciliation, and SLA breach escalation rules.",
                deliverable = "Field Offline Sync Spec & Carrier SLA Escalation Matrix",
                prompt = "A warehouse scan fails to sync because a driver loses mobile signal mid-route. What should the BA specify?",
                bestOption = "Define local offline capture with unique event IDs, automatic background sync on reconnect, and conflict-resolution rules",
                trapOption = "Show an error and require drivers to re-scan every package manually at the depot",
                checklist = listOf(
                    "Offline-capable event queue preserves timestamps, GPS coordinates & unique scan IDs",
                    "Idempotent sync prevents duplicate delivery confirmations after reconnect",
                    "Automated SLA breach alerts notify Dispatch before customer promise windows slip",
                    "Fallback exception codes cover damaged, refused, or address-not-found handoffs"
                )
            )
            domainKey.contains("e-commerce") || domainKey.contains("ecommerce") || domainKey.contains("retail") -> DomainStepBlueprint(
                title = "Checkout Reliability, Inventory Lock & Refund Rules",
                skillTag = "E-Commerce Controls",
                mission = "On $title at $company, flash sales and peak traffic expose race conditions. Specify inventory reservation windows, async payment status separation, and clear refund rules.",
                deliverable = "Inventory Reservation, Payment-Order State & Refund Matrix",
                prompt = "During a holiday flash sale, two shoppers click Buy on the last item simultaneously while payment takes 4 seconds. What must the BA specify?",
                bestOption = "Separate payment status from order status, enforce a timed inventory lock, and handle expired-lock refunds automatically",
                trapOption = "Let both checkouts proceed and ask Support to manually cancel one order later",
                checklist = listOf(
                    "Timed inventory reservation prevents overselling during checkout processing",
                    "Payment status (Pending/Success/Failed) tracked independently from Order status",
                    "Idempotency key stops double charges on refresh or slow mobile networks",
                    "Automated refund & customer notification paths defined for out-of-stock edge cases"
                )
            )
            domainKey.contains("saas") -> DomainStepBlueprint(
                title = "Multi-Tenant Isolation, RBAC & Usage Metering",
                skillTag = "SaaS Architecture",
                mission = "On $title at $company, B2B customers share infrastructure while demanding strict tenant privacy. Define tenant isolation boundaries, admin roles, and auditable usage metering.",
                deliverable = "Multi-Tenant RBAC Matrix & Billing Metering Contract",
                prompt = "An enterprise prospect asks how we guarantee their workspace data never leaks into another customer's export or search index. What should the BA specify?",
                bestOption = "Require explicit tenant-ID scoping on every query, export, and webhook plus automated cross-tenant negative QA tests",
                trapOption = "Assume backend engineers will filter by company name automatically without writing NFRs",
                checklist = listOf(
                    "Every API, search query, and export strictly scoped by authenticated tenant ID",
                    "Granular RBAC roles (Owner, Admin, Member, Viewer) documented per action",
                    "Billable usage events logged idempotently so plan upgrades & invoices stay exact",
                    "Backwards-compatible API/webhook versioning policy protects existing integrations"
                )
            )
            domainKey.contains("edtech") -> DomainStepBlueprint(
                title = "Learner Accessibility (WCAG), Privacy & Assessment Integrity",
                skillTag = "EdTech Standards",
                mission = "On $title at $company, every learner must be able to access lessons equitably while safeguarding student records and quiz integrity.",
                deliverable = "WCAG 2.1 AA Accessibility Spec & Student Data Governance",
                prompt = "Designers propose an interactive quiz widget that only works with drag-and-drop gestures and low-contrast colors. What is the BA's duty?",
                bestOption = "Enforce WCAG 2.1 AA contrast, keyboard/screen-reader alternatives, and student privacy guardrails in the Acceptance Criteria",
                trapOption = "Defer accessibility to a future phase after all courses are already live",
                checklist = listOf(
                    "WCAG 2.1 AA color contrast, scalable text & screen-reader labels included in DoD",
                    "Student PII and grades protected under FERPA/GDPR role visibility rules",
                    "Auto-save & offline-tolerant progress capture prevents lost student submissions",
                    "Educator & cohort analytics clearly distinguish participation vs. mastery metrics"
                )
            )
            else -> DomainStepBlueprint(
                title = "Domain Data Contracts, Privacy & Audit Controls",
                skillTag = "Data Governance",
                mission = "On $title at $company, clean data contracts prevent silent failures between services. Define mandatory fields, privacy rules, and audit logs tailored to ${project.domain}.",
                deliverable = "Data Contract & Compliance Control Checklist",
                prompt = "Two teams interpret the 'Completed' status differently in reporting and operations. How should the BA resolve this?",
                bestOption = "Publish a shared Data Dictionary & canonical state-transition diagram signed off by Business, Engineering, and Analytics",
                trapOption = "Let each team define its own status label and reconcile spreadsheets monthly",
                checklist = listOf(
                    "Shared Data Dictionary locks field formats, mandatory rules & canonical statuses",
                    "Privacy & retention rules documented for all user and operational records",
                    "Audit trail logs critical state transitions with actor and timestamp",
                    "Constraint \"$topConstraint\" verified with Engineering & QA"
                )
            )
        }

        return listOf(
            BALifecycleStep(
                id = "p7_domain_compliance",
                stepCode = "7.1",
                phase = BALifecyclePhase.DOMAIN_DATA_COMPLIANCE,
                title = step1Title,
                skillTag = step1Tag,
                isAddedEnhancement = true,
                whenToUse = "Adapted for ${project.domain} scenarios: lock industry-specific regulations, data integrity, and safety controls before engineering sign-off.",
                companyMission = step1Mission,
                deliverableOutput = step1Deliverable,
                decisionChallenge = StepDecisionChallenge(
                    prompt = step1Prompt,
                    options = listOf(
                        StepDecisionOption(
                            label = step1Best,
                            isBestBaChoice = true,
                            mentorFeedback = "Outstanding ${project.domain} BA leadership! Catching domain-specific regulatory and data-integrity risks early prevents costly late-stage rework.",
                            redirectHint = "Complete the domain control checklist below and validate it with Priya (Dev) and Devon (QA)."
                        ),
                        StepDecisionOption(
                            label = step1Trap,
                            isBestBaChoice = false,
                            mentorFeedback = "High risk! Cutting corners on ${project.domain} data integrity, privacy, or compliance can halt launch or expose the company to legal penalties.",
                            redirectHint = "Review the checklist items below and ask Priya which technical guardrails are non-negotiable."
                        ),
                        StepDecisionOption(
                            label = "Leave ${project.domain} rules undocumented until Legal reviews after UAT",
                            isBestBaChoice = false,
                            mentorFeedback = "Waiting until post-UAT for Legal or Compliance review causes emergency launch delays!",
                            redirectHint = "Keep Legal/Compliance in 'Keep Satisfied' and validate these rules right now."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = step1Checklist,
                reflectionPrompt = "List the #1 ${project.domain} compliance or data-integrity guardrail you must protect on $title:",
                reflectionStarter = "For $title (${project.domain}), our mandatory guardrail is \"$topConstraint\" paired with full audit traceability and negative QA coverage on $storyCode.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Verify ${project.domain} Guardrails with Priya",
                        target = ConfusionActionTarget.ASK_DEVELOPER,
                        prefillQuestion = "Priya, for our ${project.domain} scenario ($title), how do we enforce \"$topConstraint\", immutable audit logging, and domain edge-case safety on $storyCode?"
                    ),
                    StepActionRedirect(
                        label = "Align Domain Tests with Devon (QA)",
                        target = ConfusionActionTarget.ASK_QA_TESTER,
                        prefillQuestion = "Devon, what ${project.domain}-specific negative and compliance test cases must pass before we sign off $title?"
                    )
                )
            ),
            BALifecycleStep(
                id = "p7_data_migration_quality",
                stepCode = "7.2",
                phase = BALifecyclePhase.DOMAIN_DATA_COMPLIANCE,
                title = "Data Dictionary, Migration & Analytics Instrumentation",
                skillTag = "Data & Events",
                isAddedEnhancement = true,
                whenToUse = "Whenever a scenario upgrades a legacy process or promises measurable KPIs—so historical data migrates cleanly and dashboards stay trustworthy.",
                companyMission = "Ensure legacy records at $company map cleanly to the new schema on $title, and verify that exact analytics events are instrumented to measure \"$topMetric\".",
                deliverableOutput = "Data Mapping Sheet & KPI Event Tracking Spec",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Launch is next week and you realize nobody defined the exact analytics events needed to measure \"$topMetric\" after go-live. What should you do?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Write an explicit event-tracking & data-mapping spec now and verify event firing in UAT before launch",
                            isBestBaChoice = true,
                            mentorFeedback = "Sharp BA ownership! If you don't specify analytics events and legacy data-mapping rules before launch, you can never prove your Business Case succeeded.",
                            redirectHint = "Check off the data & tracking checkpoints below and confirm with Marcus (PO)."
                        ),
                        StepDecisionOption(
                            label = "Launch without tracking and estimate KPI improvements later from anecdotes",
                            isBestBaChoice = false,
                            mentorFeedback = "Anecdotes never satisfy Sponsors or Finance during post-launch Benefits Realisation!",
                            redirectHint = "Instrument every funnel and KPI event cleanly before go-live."
                        ),
                        StepDecisionOption(
                            label = "Copy raw legacy database tables directly without cleaning duplicates or null values",
                            isBestBaChoice = false,
                            mentorFeedback = "Garbage in, garbage out! Uncleaned legacy records immediately break new validation rules and dashboards.",
                            redirectHint = "Define clear field-mapping, deduplication, and null-handling rules."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Legacy-to-new field mapping covers format conversions, defaults & null handling",
                    "Duplicate/corrupt historical records identified with a clear cleanup rule",
                    "Analytics events mapped 1:1 to funnel stages & \"$topMetric\"",
                    "Data migration dry-run & reconciliation count verified in staging before cutover"
                ),
                reflectionPrompt = "Which legacy data field or KPI tracking event poses the biggest risk on $title?",
                reflectionStarter = "Key data risk: legacy status codes on $title must map cleanly to our canonical statuses, and funnel/KPI events for \"$topMetric\" must be verified in staging UAT.",
                recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Confirm KPI Events with Marcus (PO)",
                        target = ConfusionActionTarget.ASK_PRODUCT_OWNER,
                        prefillQuestion = "Marcus, which exact analytics events and legacy data migration rules must be included in Release 1 so we can prove \"$topMetric\" after launch?"
                    )
                )
            )
        )
    }

    // --- Phase 8: Scale-Adaptive Enterprise Integration & Cutover Steps (Tier 3+) ---

    private fun buildEnterpriseScaleSteps(
        project: BAProject,
        storyCode: String,
        topConstraint: String
    ): List<BALifecycleStep> {
        val company = project.companyName
        val title = project.title
        return listOf(
            BALifecycleStep(
                id = "p8_dependencies_vendor_sla",
                stepCode = "8.1",
                phase = BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE,
                title = "Cross-Team Dependencies & Vendor SLA Matrix",
                skillTag = "Program Scale",
                isAddedEnhancement = true,
                whenToUse = "Unlocked on ${project.difficultyLabel} projects: when multiple squads, legacy platforms, or external vendors must coordinate delivery.",
                companyMission = "At $company, $title spans multiple teams and systems. Map upstream/downstream API contracts, third-party vendor SLAs, and escalation owners so one blocked team never stalls launch.",
                deliverableOutput = "Cross-Team Dependency Map & Vendor SLA Contract",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "An external vendor API needed for $storyCode has a 99.0% uptime SLA, while your project promises 99.9% availability. What must you flag as a BA?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Flag the SLA mismatch immediately, log it in RAID, and specify async buffering / graceful fallback architecture",
                            isBestBaChoice = true,
                            mentorFeedback = "Enterprise Principal BA thinking! Your system cannot promise 99.9% end-to-end synchronous availability on top of a 99.0% vendor without async decoupling or fallback rules.",
                            redirectHint = "Raise this SLA mismatch in an All-Hands Roundtable with Elena, Marcus, and Priya."
                        ),
                        StepDecisionOption(
                            label = "Ignore the vendor's SLA—99.0% and 99.9% sound basically the same",
                            isBestBaChoice = false,
                            mentorFeedback = "Huge difference! 99.0% allows ~7.2 hours/month of downtime vs. ~43 minutes/month at 99.9%.",
                            redirectHint = "Align on async decoupling, circuit breakers, and clear customer fallback states."
                        ),
                        StepDecisionOption(
                            label = "Wait until production goes down to renegotiate with the vendor",
                            isBestBaChoice = false,
                            mentorFeedback = "Catching SLA mismatches before engineering saves outages and executive escalations.",
                            redirectHint = "Document vendor SLA caps and fallback rules in your dependency register now."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "All upstream/downstream teams & API contract freeze dates mapped with named owners",
                    "External vendor rate limits, timeouts & uptime SLAs compared against project NFRs",
                    "Graceful degradation / circuit-breaker behavior defined if a dependency slows down",
                    "Weekly cross-squad dependency check-in scheduled until production cutover"
                ),
                reflectionPrompt = "Which cross-team or external dependency creates the highest schedule or uptime risk on $title?",
                reflectionStarter = "Top dependency risk: coordinating external integration SLAs around \"$topConstraint\" on $storyCode with a graceful async fallback if upstream latency spikes.",
                recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Align Cross-Team Risks in Roundtable",
                        target = ConfusionActionTarget.OPEN_ROUNDTABLE,
                        prefillQuestion = "Team, since $title is a ${project.difficultyLabel} initiative, let's verify our cross-team API dependencies, vendor SLAs, and fallback rules around \"$topConstraint\"."
                    )
                )
            ),
            BALifecycleStep(
                id = "p8_cutover_continuity",
                stepCode = "8.2",
                phase = BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE,
                title = "Phased Cutover, Canary Ramp & Business Continuity",
                skillTag = "Cutover Governance",
                isAddedEnhancement = true,
                whenToUse = "Unlocked on ${project.difficultyLabel} projects: plan zero-downtime migration, canary rollout percentages, and disaster-recovery continuity.",
                companyMission = "Big-bang launches on complex systems risk company-wide disruption. Design a phased cutover (5% -> 25% -> 100%), freeze windows, and a business continuity playbook for $company.",
                deliverableOutput = "Phased Cutover Runbook & Business Continuity Plan",
                decisionChallenge = StepDecisionChallenge(
                    prompt = "Leadership asks to switch 100% of users on $title over during peak Monday morning traffic in one big-bang cutover. What should you advise?",
                    options = listOf(
                        StepDecisionOption(
                            label = "Recommend an off-peak staged canary rollout (5% -> 25% -> 100%) with live health gates and an instant rollback switch",
                            isBestBaChoice = true,
                            mentorFeedback = "Master-level BA risk management! Staged cutover limits blast radius, proves real production metrics safely, and gives Operations total confidence.",
                            redirectHint = "Confirm cutover gates and monitoring thresholds with Elena and Priya."
                        ),
                        StepDecisionOption(
                            label = "Agree to 100% peak-hour big-bang cutover to get it over with quickly",
                            isBestBaChoice = false,
                            mentorFeedback = "Big-bang cutovers at peak traffic maximize customer impact if any hidden integration issue appears!",
                            redirectHint = "Propose a phased canary ramp with clear go/no-go checkpoints."
                        ),
                        StepDecisionOption(
                            label = "Skip a business continuity plan because UAT passed in staging",
                            isBestBaChoice = false,
                            mentorFeedback = "Staging rarely replicates every real production load spike or vendor outage—always keep a continuity plan ready!",
                            redirectHint = "Complete the cutover readiness checklist below."
                        )
                    )
                ),
                labType = InteractiveLabType.CHECKLIST_ARTIFACT,
                labChecklistItems = listOf(
                    "Phased canary ramp defined (5% -> 25% -> 50% -> 100%) with explicit metric gates",
                    "Off-peak cutover window agreed with Operations, Support & Engineering",
                    "Instant feature-flag rollback tested in staging with zero data loss",
                    "Business Continuity manual fallback procedure shared with Support & Ops leads"
                ),
                reflectionPrompt = "Describe your staged cutover plan and exact go/no-go health gate for $title:",
                reflectionStarter = "Cutover plan for $title: off-peak launch at 5% traffic, monitor latency/errors for 24h, ramp to 25% then 100%, with instant feature-flag rollback if error rate exceeds 2%.",
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                redirectActions = listOf(
                    StepActionRedirect(
                        label = "Approve Cutover Plan with Elena",
                        target = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                        prefillQuestion = "Elena, for our ${project.difficultyLabel} launch of $title, do you approve a phased off-peak canary rollout (5% -> 25% -> 100%) with clear go/no-go health gates?"
                    )
                )
            )
        )
    }

    private data class DomainStepBlueprint(
        val title: String,
        val skillTag: String,
        val mission: String,
        val deliverable: String,
        val prompt: String,
        val bestOption: String,
        val trapOption: String,
        val checklist: List<String>
    )

    // --- Pure Funnel Analysis & Domain Validation (Phase 1) ---

    /**
     * Computes exact absolute and 1-decimal percentage drop-offs between consecutive funnel stages.
     * Supports ties for both largest percentage drop and largest absolute drop.
     */
    fun analyzeFunnel(stages: List<FunnelStageMetric>): FunnelComparisonSummary {
        val transitions = buildList {
            for (i in 1 until stages.size) {
                val prev = stages[i - 1]
                val curr = stages[i]
                val loss = (prev.usersCount - curr.usersCount).coerceAtLeast(0)
                val tenths = if (prev.usersCount > 0) {
                    ((loss.toLong() * 1000L + (prev.usersCount / 2)) / prev.usersCount).toInt()
                } else {
                    0
                }
                add(
                    FunnelStageTransition(
                        stageIndex = i,
                        fromStageName = prev.stageName,
                        toStageName = curr.stageName,
                        previousCount = prev.usersCount,
                        currentCount = curr.usersCount,
                        absoluteLoss = loss,
                        dropPercentTenths = tenths
                    )
                )
            }
        }
        val maxPercent = transitions.maxOfOrNull { it.dropPercentTenths } ?: 0
        val maxAbs = transitions.maxOfOrNull { it.absoluteLoss } ?: 0
        return FunnelComparisonSummary(
            transitions = transitions,
            highestPercentDropIndices = transitions.filter { it.dropPercentTenths == maxPercent && maxPercent > 0 }
                .map { it.stageIndex },
            highestAbsoluteDropIndices = transitions.filter { it.absoluteLoss == maxAbs && maxAbs > 0 }
                .map { it.stageIndex },
            maxPercentDropTenths = maxPercent,
            maxAbsoluteLoss = maxAbs
        )
    }

    private fun hasMeaningfulWords(text: String, minWords: Int, minAlphanumericChars: Int): Boolean {
        val cleaned = text.trim()
        val words = cleaned.split(Regex("\\s+"))
            .map { token -> token.filter { it.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }
        val totalChars = words.sumOf { it.length }
        return words.size >= minWords && totalChars >= minAlphanumericChars
    }

    /**
     * Validates the learner's funnel discovery attempt in the domain layer.
     * On wrong attempts, returns a guiding question without revealing the answer.
     */
    fun validateFunnelSubmission(
        stages: List<FunnelStageMetric>,
        selectedStageIndex: Int?,
        observation: String,
        evidenceRequest: String,
        timingAnswer: FunnelTimingAnswer?
    ): FunnelValidationResult {
        val comparison = analyzeFunnel(stages)
        val hasValidStageSelection = selectedStageIndex != null && selectedStageIndex in 1 until stages.size
        val isStageCorrect = hasValidStageSelection && selectedStageIndex in comparison.highestPercentDropIndices
        val isTimingCorrect = timingAnswer == FunnelTimingAnswer.ONLY_SHOWS_DROP_OFF_NOT_DURATION
        val isObsOk = hasMeaningfulWords(observation, minWords = 3, minAlphanumericChars = 12)
        val isEvidenceOk = hasMeaningfulWords(evidenceRequest, minWords = 2, minAlphanumericChars = 8)

        val feedback = when {
            selectedStageIndex == null ->
                "Select the stage transition where you think the biggest share of users leaves before checking your finding."
            selectedStageIndex == 0 ->
                "Stage 1 is the entry baseline—no users have moved between steps yet. Which later transition shows the steepest proportional drop?"
            !isObsOk ->
                "Describe what you noticed in the counts in your own words (at least 3 real words explaining the drop-off you see)."
            !isEvidenceOk ->
                "Specify what evidence, logs, or stakeholder input you would request next to find out WHY users leave."
            timingAnswer == null ->
                "Answer the timing question: do these user counts tell you how long each step takes?"
            !isStageCorrect ->
                "Compare the loss against the users who ENTERED that step, not just the raw headcount. Which transition loses the largest fraction of its incoming users?"
            !isTimingCorrect ->
                "Look closely at what units appear in this table. Are there any timestamps or durations recorded—or only user counts?"
            else ->
                "Sound BA analysis: you isolated the steepest proportional drop-off, requested further evidence before naming a root cause, and recognized that funnel counts do not measure step duration."
        }

        val isValid = isStageCorrect && isTimingCorrect && isObsOk && isEvidenceOk
        return FunnelValidationResult(
            isValid = isValid,
            isStageCorrect = isStageCorrect,
            isTimingCorrect = isTimingCorrect,
            isObservationMeaningful = isObsOk,
            isEvidenceRequestMeaningful = isEvidenceOk,
            guidingFeedback = feedback,
            comparison = comparison
        )
    }

    /**
     * Domain-level completion gate for step p1_funnel using persisted lifecycleLabData.
     */
    fun validateFunnelCompletion(project: BAProject): FunnelValidationResult {
        val data = project.analysisWorkspace.lifecycleLabData
        return validateFunnelSubmission(
            stages = funnelStagesFor(project),
            selectedStageIndex = data[FunnelLabKeys.SELECTED_STAGE]?.toIntOrNull(),
            observation = data[FunnelLabKeys.OBSERVATION].orEmpty(),
            evidenceRequest = data[FunnelLabKeys.EVIDENCE_REQUEST].orEmpty(),
            timingAnswer = FunnelTimingAnswer.fromKey(data[FunnelLabKeys.TIMING_ANSWER])
        )
    }

    // --- Scenario-Adaptive Interactive Micro-Lab Data Generators ---

    fun funnelStagesFor(project: BAProject): List<FunnelStageMetric> {
        val domainKey = project.domain.trim().lowercase()
        val scale = (project.difficultyTier.coerceIn(1, 5) * 0.45f + 0.55f)
        fun scaled(base: Int): Int = ((base * scale) / 100).toInt().coerceAtLeast(1) * 100

        return when {
            domainKey.contains("fintech") || domainKey.contains("finance") -> listOf(
                FunnelStageMetric("Open ${project.companyName} dashboard", scaled(8_000), 0, false),
                FunnelStageMetric("Create invoice / payout request", scaled(6_200), 23, false),
                FunnelStageMetric("Attach & validate financial details", scaled(4_900), 21, false),
                FunnelStageMetric("Reach verification & authorization", scaled(3_200), 35, false),
                FunnelStageMetric("Complete settlement / dispatch", scaled(2_000), 38, true)
            )
            domainKey.contains("health") -> listOf(
                FunnelStageMetric("Visit patient / clinician portal", scaled(7_500), 0, false),
                FunnelStageMetric("Select service or appointment slot", scaled(5_700), 24, false),
                FunnelStageMetric("Enter intake & consent details", scaled(4_300), 25, false),
                FunnelStageMetric("Submit clinical verification", scaled(2_900), 33, false),
                FunnelStageMetric("Confirm booking / care handoff", scaled(1_800), 38, true)
            )
            domainKey.contains("logistics") -> listOf(
                FunnelStageMetric("Receive shipment / dispatch order", scaled(9_000), 0, false),
                FunnelStageMetric("Assign carrier & route window", scaled(7_200), 20, false),
                FunnelStageMetric("Complete warehouse scan & load", scaled(5_800), 19, false),
                FunnelStageMetric("Reach last-mile status sync", scaled(4_000), 31, false),
                FunnelStageMetric("Confirm on-time proof of delivery", scaled(2_500), 38, true)
            )
            domainKey.contains("e-commerce") || domainKey.contains("ecommerce") || domainKey.contains("retail") -> listOf(
                FunnelStageMetric("Browse storefront & catalogue", scaled(10_000), 0, false),
                FunnelStageMetric("Search & compare items", scaled(7_500), 25, false),
                FunnelStageMetric("Add to cart & start checkout", scaled(4_800), 36, false),
                FunnelStageMetric("Reach payment & confirmation", scaled(2_400), 50, false),
                FunnelStageMetric("Complete verified order", scaled(1_500), 38, true)
            )
            domainKey.contains("saas") -> listOf(
                FunnelStageMetric("Sign up for workspace", scaled(6_000), 0, false),
                FunnelStageMetric("Configure team & permissions", scaled(4_500), 25, false),
                FunnelStageMetric("Connect core data / integration", scaled(3_200), 29, false),
                FunnelStageMetric("Trigger first automated workflow", scaled(2_200), 31, false),
                FunnelStageMetric("Reach active team adoption", scaled(1_300), 41, true)
            )
            domainKey.contains("edtech") -> listOf(
                FunnelStageMetric("Browse learning catalogue", scaled(8_500), 0, false),
                FunnelStageMetric("Enroll in target course / module", scaled(6_400), 25, false),
                FunnelStageMetric("Start first interactive lesson", scaled(4_800), 25, false),
                FunnelStageMetric("Submit milestone assessment", scaled(3_000), 38, false),
                FunnelStageMetric("Complete module & earn credit", scaled(1_800), 40, true)
            )
            else -> listOf(
                FunnelStageMetric("Enter ${project.domain} portal", scaled(8_000), 0, false),
                FunnelStageMetric("Start core workflow", scaled(6_200), 23, false),
                FunnelStageMetric("Validate details", scaled(4_800), 23, false),
                FunnelStageMetric("Submit request", scaled(3_200), 33, false),
                FunnelStageMetric("Complete transaction", scaled(1_900), 41, true)
            )
        }
    }

    fun factHypothesisItemsFor(project: BAProject): List<FactHypothesisItem> {
        val topMetric = project.keyMetrics.firstOrNull() ?: project.businessGoal
        val tierImpact = (15 + project.difficultyTier.coerceIn(1, 5) * 10)
        return listOf(
            FactHypothesisItem(
                id = "fh_1",
                statement = "Analytics at ${project.companyName} shows a 38% drop at the final completion stage of ${project.title}.",
                expectedCategory = "Fact",
                explanation = "Directly measured from product funnel analytics—this is an observed Fact."
            ),
            FactHypothesisItem(
                id = "fh_2",
                statement = "Legacy synchronous processing bottlenecks under peak load drive those ${project.domain} errors.",
                expectedCategory = "Hypothesis",
                explanation = "Plausible explanation from 5 Whys, but stays a Hypothesis until technical logs & load tests prove it."
            ),
            FactHypothesisItem(
                id = "fh_3",
                statement = "Delivering \"$topMetric\" will recover \$${tierImpact},000/day in net business value.",
                expectedCategory = "Assumption",
                explanation = "Unverified financial Assumption that Finance must validate with real profit margin and attribution data."
            )
        )
    }

    fun frNfrQuizItemsFor(project: BAProject): List<FrNfrQuizItem> {
        val storyTitle = project.userStories.firstOrNull()?.title ?: "core workflow submission"
        val topConstraint = project.constraints.firstOrNull()?.take(56) ?: "privacy, audit & compliance rules"
        return listOf(
            FrNfrQuizItem(
                id = "req_1",
                code = "REQ-01",
                requirementText = "Generate a unique reference for \"$storyTitle\" and prevent duplicate submissions.",
                isNonFunctional = false,
                reason = "Functional (FR): describes WHAT the system does."
            ),
            FrNfrQuizItem(
                id = "req_2",
                code = "REQ-02",
                requirementText = "Acknowledge accepted ${project.domain} requests within 200 ms at p95 under agreed peak load.",
                isNonFunctional = true,
                reason = "Non-Functional (NFR): measurable performance target (HOW WELL it responds)."
            ),
            FrNfrQuizItem(
                id = "req_3",
                code = "REQ-03",
                requirementText = "Trigger user confirmation automatically only after verified successful processing.",
                isNonFunctional = false,
                reason = "Functional (FR): specifies a core business workflow behavior."
            ),
            FrNfrQuizItem(
                id = "req_4",
                code = "REQ-04",
                requirementText = "Maintain 99.9% monthly availability while enforcing: $topConstraint.",
                isNonFunctional = true,
                reason = "Non-Functional (NFR): defines availability, security, and compliance quality thresholds."
            )
        )
    }

    fun bpmnNodesFor(project: BAProject): List<BpmnProcessNode> {
        val firstStory = project.userStories.firstOrNull()?.title ?: "core ${project.domain} request"
        val domainKey = project.domain.trim().lowercase()
        val legacySystem = when {
            domainKey.contains("fintech") || domainKey.contains("finance") -> "legacy billing/ledger gateway"
            domainKey.contains("health") -> "legacy EHR/scheduling service"
            domainKey.contains("logistics") -> "legacy dispatch/carrier API"
            domainKey.contains("e-commerce") || domainKey.contains("retail") -> "legacy payment & inventory API"
            domainKey.contains("saas") -> "legacy tenant provisioning service"
            domainKey.contains("edtech") -> "legacy LMS grading engine"
            else -> "legacy synchronous backend"
        }
        return listOf(
            BpmnProcessNode(
                stepNumber = 1,
                asIsTitle = "User initiates \"$firstStory\" on ${project.companyName}",
                isBottleneck = false,
                bottleneckNote = "Start Event: user triggers the workflow.",
                toBeUpgrade = "User submits request with instant inline validation (Start Event)."
            ),
            BpmnProcessNode(
                stepNumber = 2,
                asIsTitle = "UI sends blocking synchronous call to $legacySystem",
                isBottleneck = false,
                bottleneckNote = "Tight coupling exposes the user directly to downstream delays.",
                toBeUpgrade = "API validates input, assigns unique reference & idempotency key."
            ),
            BpmnProcessNode(
                stepNumber = 3,
                asIsTitle = "Screen blocks & times out under peak ${project.domain} traffic",
                isBottleneck = true,
                bottleneckNote = "PRIMARY BOTTLENECK! Blocking wait causes timeouts while backend state may finish asynchronously.",
                toBeUpgrade = "Acknowledge in <=200 ms, show 'Processing', and execute via durable async queue."
            ),
            BpmnProcessNode(
                stepNumber = 4,
                asIsTitle = "Generic error popup -> user retries blindly & Support investigates manually",
                isBottleneck = true,
                bottleneckNote = "EXCEPTION GAP! Missing idempotency and separate Pending/Success/Failed states.",
                toBeUpgrade = "Controlled retry for transient errors + dead-letter reconciliation + clear final status."
            )
        )
    }

    fun uatCasesFor(project: BAProject): List<UatCaseItem> {
        val storyRef = project.userStories.firstOrNull()?.let { "${it.code} (${it.title})" } ?: "Core workflow"
        return listOf(
            UatCaseItem(
                id = "uat_1",
                scenario = "Valid flow — $storyRef",
                expectedOutcome = "Request succeeds, authoritative status updates to Successful, and confirmation is issued.",
                observedOutcome = "Acknowledged in 180 ms with unique reference; final confirmation recorded cleanly.",
                shouldFailAndLogDefect = false,
                defectGuidance = "Matches acceptance criteria cleanly -> Mark PASS."
            ),
            UatCaseItem(
                id = "uat_2",
                scenario = "Duplicate submit (same idempotency key)",
                expectedOutcome = "Zero duplicate record/charge created; existing transaction status returned.",
                observedOutcome = "Second click returned existing reference & status; zero duplicate created.",
                shouldFailAndLogDefect = false,
                defectGuidance = "Idempotency protection verified -> Mark PASS."
            ),
            UatCaseItem(
                id = "uat_3",
                scenario = "Failed / rejected ${project.domain} transaction path",
                expectedOutcome = "Displays clear Failed status with approved user recovery & support guidance.",
                observedOutcome = "Screen displayed generic 'Error 500: Please try again' instead of agreed AC message!",
                shouldFailAndLogDefect = true,
                defectGuidance = "DEFECT CAUGHT! Link this failure to the exact AC, log a defect for Dev/QA retest, and hold business sign-off until fixed."
            )
        )
    }

    fun kpiDeltasFor(project: BAProject): List<KpiDeltaItem> {
        val domainKey = project.domain.trim().lowercase()
        return when {
            domainKey.contains("fintech") || domainKey.contains("finance") -> listOf(
                KpiDeltaItem("On-Time Settlement / Invoicing", "63%", "86%", 0.63f, 0.86f, "+23 pts"),
                KpiDeltaItem("Gateway / Ledger Timeouts", "11.5%", "1.5%", 0.78f, 0.12f, "-87% timeouts"),
                KpiDeltaItem("Acknowledgement Speed", "4.8 s", "0.18 s", 0.94f, 0.06f, "26x faster"),
                KpiDeltaItem("Duplicate Billing Incidents", "18 / mo", "1 / mo", 0.84f, 0.08f, "-94% duplicates"),
                KpiDeltaItem("Finance Support Escalations", "260 / mo", "70 / mo", 0.88f, 0.24f, "-73% tickets")
            )
            domainKey.contains("health") -> listOf(
                KpiDeltaItem("Completed Patient Bookings", "65%", "88%", 0.65f, 0.88f, "+23 pts"),
                KpiDeltaItem("Intake Sync Failure Rate", "10.0%", "1.4%", 0.76f, 0.12f, "-86% errors"),
                KpiDeltaItem("Portal Confirmation Speed", "4.4 s", "0.19 s", 0.90f, 0.07f, "23x faster"),
                KpiDeltaItem("Manual Clinic Callbacks", "290 / mo", "80 / mo", 0.88f, 0.25f, "-72% calls")
            )
            domainKey.contains("logistics") -> listOf(
                KpiDeltaItem("On-Time Verified Deliveries", "72%", "92%", 0.72f, 0.92f, "+20 pts"),
                KpiDeltaItem("Scan Sync Drop Rate", "12.0%", "1.8%", 0.80f, 0.14f, "-85% drops"),
                KpiDeltaItem("Dispatch Status Latency", "5.0 s", "0.20 s", 0.95f, 0.07f, "25x faster"),
                KpiDeltaItem("Where-Is-My-Order Tickets", "310 / mo", "95 / mo", 0.90f, 0.28f, "-69% tickets")
            )
            else -> listOf(
                KpiDeltaItem("${project.domain} Completion Rate", "64%", "84%", 0.64f, 0.84f, "+20 pts"),
                KpiDeltaItem("Timeout / Error Rate", "11.0%", "1.8%", 0.78f, 0.15f, "-84% errors"),
                KpiDeltaItem("Response Acknowledgement", "4.5 s", "0.19 s", 0.92f, 0.08f, "23x faster"),
                KpiDeltaItem("Manual Support Escalations", "240 / mo", "65 / mo", 0.85f, 0.24f, "-73% tickets")
            )
        }
    }

    /**
     * Evaluates overall and per-phase completion, best-decision streak, and next recommended step
     * across all active phases adapted to [project].
     */
    fun evaluateLifecycleProgress(project: BAProject?): BALifecycleProgressSnapshot {
        val activePhases = activePhasesForProject(project)
        if (project == null) {
            return BALifecycleProgressSnapshot(
                activePhases = activePhases,
                totalSteps = 0,
                completedStepsCount = 0,
                answeredChallengesCount = 0,
                bestDecisionsCount = 0,
                baStreak = 0,
                phaseCompletionMap = activePhases.associateWith { 0 to 0 },
                activeRecommendedPhase = BALifecyclePhase.PROBLEM_DISCOVERY,
                nextStep = null
            )
        }

        val steps = buildStepsForProject(project)
        val ws = project.analysisWorkspace
        val completedSet = ws.completedLifecycleSteps.toSet()

        val phaseMap = linkedMapOf<BALifecyclePhase, Pair<Int, Int>>()
        activePhases.forEach { phase ->
            val phaseSteps = steps.filter { it.phase == phase }
            val done = phaseSteps.count { it.id in completedSet }
            phaseMap[phase] = done to phaseSteps.size
        }

        var bestCount = 0
        var streak = 0
        steps.forEach { step ->
            val chosenIdx = ws.lifecycleDecisionAnswers[step.id]
            if (chosenIdx != null) {
                val isBest = step.decisionChallenge.options.getOrNull(chosenIdx)?.isBestBaChoice == true
                if (isBest) {
                    bestCount++
                    streak++
                } else {
                    streak = 0
                }
            }
        }

        val nextStep = steps.firstOrNull { it.id !in completedSet } ?: steps.lastOrNull()
        val activePhase = nextStep?.phase ?: activePhases.last()

        return BALifecycleProgressSnapshot(
            activePhases = activePhases,
            totalSteps = steps.size,
            completedStepsCount = steps.count { it.id in completedSet },
            answeredChallengesCount = ws.lifecycleDecisionAnswers.size,
            bestDecisionsCount = bestCount,
            baStreak = streak,
            phaseCompletionMap = phaseMap,
            activeRecommendedPhase = activePhase,
            nextStep = nextStep
        )
    }
}
