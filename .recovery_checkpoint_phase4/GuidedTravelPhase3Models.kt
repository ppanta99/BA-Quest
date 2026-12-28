package com.example.data.model

/**
 * Additional optional DTOs parsed from the unchanged `travel_booking_v1.json` asset for Phase 3.
 * Keeping `pilot`, `tests`, `outcome`, and Stage 5 `E10` strictly hidden from UI & engines.
 */
data class TravelModelTask(
    val goal: String,
    val fits: List<String> = emptyList(),
    val reason: String
)

data class TravelRequirementExercise(
    val statement: String,
    val issue: String,
    val exampleId: String
)

data class TravelBusinessOption(
    val id: String,
    val title: String,
    val risk: String
)

data class TravelBusinessCase(
    val options: List<TravelBusinessOption> = emptyList(),
    val expectedBenefit: String = ""
)

/**
 * Editable process step used in both As-Is (current) and To-Be (improved) process builders.
 */
data class TravelEditableProcessStep(
    val id: String,
    val label: String,
    val owner: String = "",
    val isDelay: Boolean = false,
    val isDuplicateEntry: Boolean = false,
    val missingPathNote: String = "",
    val isCustom: Boolean = false
)

enum class TravelProcessModelChoice(val label: String, val bestFor: String) {
    SWIMLANE("Swimlane", "Shows ownership across teams and where handoff queues form."),
    BPMN_WITH_LANES("BPMN with lanes", "Combines role ownership with explicit events, parallel paths, and exceptions."),
    BPMN("BPMN", "Models exception paths, timeouts, and parallel supplier responses explicitly."),
    VALUE_STREAM_MAP("Value stream map", "Separates elapsed waiting time from actual staff handling time."),
    SIPOC("SIPOC", "Defines high-level service boundaries (inputs, outputs, parties) without every exception."),
    FLOWCHART("Flowchart", "Explains a simple linear flow or single yes/no rule cleanly."),
    DECISION_TREE("Decision tree", "Clarifies branching rules and outcomes without extra notation.")
}

enum class PaymentCaptureRule(val label: String) {
    UNDECIDED("Choose when payment is captured..."),
    CAPTURE_AT_PAYMENT("Capture payment immediately when the customer submits"),
    CAPTURE_AFTER_ONE_RESOURCE("Capture once either vehicle or guide responds"),
    CAPTURE_AFTER_BOTH_ALLOCATED("Authorise now; capture ONLY after both vehicle and guide are allocated")
}

enum class SupplierLockAssumption(val label: String) {
    UNDECIDED("Choose how double booking is prevented..."),
    REALTIME_API_LOCK("Use a real-time lock in the legacy supplier API"),
    SERIALISED_DESK_REGISTER("Allocate both resources one request at a time in the shared desk register")
}

enum class TraceInterpretationChoice(val label: String) {
    UNDECIDED("Select answer..."),
    WAITING_AND_WORK_SAME("18 min is total staff work time"),
    WAITING_NOT_WORK("18 min is supplier waiting; 5 min is staff work")
}

enum class TraceSampleChoice(val label: String) {
    UNDECIDED("Select answer..."),
    IS_AVERAGE("This proves the average wait is 18 minutes"),
    SINGLE_EXAMPLE_ONLY("This is one observed booking, not an average")
}

/**
 * Stage 4 — Requirement classification, modelling, prioritisation, capacity & delivery models.
 */
enum class RequirementClassification(val label: String) {
    UNDECIDED("Select type..."),
    FUNCTIONAL("Functional"),
    NON_FUNCTIONAL("Non-functional"),
    BUSINESS_RULE("Business rule"),
    CONSTRAINT("Constraint"),
    SOLUTION_OUT_OF_SCOPE("Solution / Out of scope")
}

data class TravelStatementAttempt(
    val statementIndex: Int = 0,
    val classification: String = RequirementClassification.UNDECIDED.name,
    val ambiguityIdentified: String = "",
    val ownerId: String = "",
    val citedEvidenceIds: List<String> = emptyList(),
    val measurableRequirement: String = "",
    val normalCase: String = "",
    val exceptionCase: String = "",
    val workedExampleShown: Boolean = false
)

enum class RequirementModelType(val label: String, val whenToUse: String) {
    USER_STORY_GWT("User Story (Given / When / Then)", "Best for verifiable behaviour and exceptions from a user or staff perspective."),
    USE_CASE("Use Case", "Best for step-by-step interactions with main flow and alternate/exception flows."),
    STATE_TRANSITIONS("State Transitions", "Best for lifecycle statuses like Pending, Allocated, Confirmed, Released, Declined."),
    DATA_AND_PERMISSIONS("Data Relationships & Permissions", "Best for who can view, hold, release, or capture booking and payment records."),
    DECISION_TABLE("Decision Table", "Best for combinations of conditions (vehicle, guide, payment) and exact actions.")
}

data class TravelTraceabilityLink(
    val id: String,
    val businessNeedOrEvidenceId: String,
    val requirementId: String,
    val acceptanceCriterion: String,
    val learnerTestCheck: String
)

enum class MoscowPriority(val label: String) {
    MUST("Must"),
    SHOULD("Should"),
    COULD("Could"),
    WONT("Won't")
}

enum class ValueEffortQuadrant(val label: String) {
    QUICK_WIN("High Value · Low Effort"),
    BIG_BET("High Value · High Effort"),
    FILL_IN("Low Value · Low Effort"),
    AVOID("Low Value · High Effort")
}

enum class KanoCategory(val label: String) {
    MUST_BE("Must-be (Basic)"),
    PERFORMANCE("Performance"),
    ATTRACTIVE("Attractive (Delighter)"),
    INDIFFERENT("Indifferent")
}

enum class DeliveryApproachChoice(val label: String, val summary: String) {
    UNDECIDED("Choose delivery approach...", "Compare Agile, Predictive, and Hybrid against your case constraints."),
    AGILE("Agile", "Short iterations for rapid learning with lightweight rolling approvals."),
    PREDICTIVE("Predictive", "Upfront fixed scope and sequential stage-gate approvals before build."),
    HYBRID("Hybrid", "Short iterations for workflow testing paired with formal financial and supplier approvals.")
}

/**
 * Snapshot recorded whenever a learner revises a key upstream decision so earlier versions are preserved
 * and only affected downstream items are flagged for review.
 */
data class TravelDecisionRevision(
    val id: String,
    val area: String,
    val previousValue: String,
    val newValue: String,
    val affectedItems: List<String>,
    val timestampMillis: Long = 0L
)
