package com.example.data.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Strict local validator for versioned ScenarioPackage JSON payloads (Phase 6).
 *
 * Enforces:
 * - Size limit (<= 120 KB) & list caps
 * - Data-only hygiene (rejects executable markup / script URIs)
 * - Schema version, required fields, unique IDs
 * - Cross-reference integrity across stakeholders, dialogue, evidence, requirements, change request, tests, metrics, process, rubric
 * - Reachable Stage 2 evidence & cycle-free dialogue prerequisites
 * - Valid process branch links (all nextIds exist)
 * - Feasible mandatory scope within sprint capacity
 * - Consistent metric calculations & units (non-zero denominators, count <= total)
 * - Complete path through all 5 stages (including a blocking fail test with retest + pilot report + 8 rubric checks)
 */
object ScenarioPackageValidator {

    const val SUPPORTED_SCHEMA_VERSION = 1
    const val MAX_JSON_BYTES = 120_000
    const val MAX_LIST_SIZE = 32

    private val UNSAFE_CONTENT_PATTERNS = listOf(
        Regex("<\\s*script", RegexOption.IGNORE_CASE),
        Regex("javascript\\s*:", RegexOption.IGNORE_CASE),
        Regex("\\beval\\s*\\(", RegexOption.IGNORE_CASE),
        Regex("<\\s*iframe", RegexOption.IGNORE_CASE)
    )

    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ScenarioPackage::class.java)

    fun serialize(pkg: ScenarioPackage): String = adapter.toJson(pkg)

    fun parseAndValidate(rawJson: String?): ScenarioValidationResult {
        if (rawJson.isNullOrBlank()) {
            return ScenarioValidationResult.Invalid(listOf("Generated scenario payload is empty."))
        }
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_JSON_BYTES) {
            return ScenarioValidationResult.Invalid(
                listOf("Generated scenario exceeds max allowed size (${bytes.size} > $MAX_JSON_BYTES bytes).")
            )
        }
        UNSAFE_CONTENT_PATTERNS.forEach { regex ->
            if (regex.containsMatchIn(rawJson)) {
                return ScenarioValidationResult.Invalid(
                    listOf("Scenario contains unsafe executable markup and was rejected.")
                )
            }
        }
        val pkg = try {
            adapter.fromJson(rawJson)
        } catch (e: Exception) {
            return ScenarioValidationResult.Invalid(
                listOf("Scenario JSON could not be parsed cleanly: ${e.message ?: "malformed JSON"}")
            )
        } ?: return ScenarioValidationResult.Invalid(listOf("Scenario JSON decoded to null."))

        return validate(pkg)
    }

    fun validate(pkg: ScenarioPackage): ScenarioValidationResult {
        val errors = mutableListOf<String>()

        if (pkg.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            errors += "Unsupported schemaVersion ${pkg.schemaVersion} (expected $SUPPORTED_SCHEMA_VERSION)."
        }
        if (pkg.id.isBlank()) errors += "Scenario id is blank."
        if (!pkg.id.matches(Regex("^[a-zA-Z0-9][a-zA-Z0-9_-]{2,63}$"))) {
            errors += "Scenario id '${pkg.id}' must be 3–64 alphanumeric/hyphen/underscore characters."
        }
        if (pkg.title.isBlank()) errors += "Scenario title is blank."
        if (pkg.industry.isBlank()) errors += "Scenario industry is blank."
        if (pkg.difficulty.isBlank()) errors += "Scenario difficulty is blank."
        if (pkg.company.name.isBlank()) errors += "Company name is blank."
        if (pkg.objectives.isEmpty() || pkg.objectives.size > MAX_LIST_SIZE) {
            errors += "Objectives must contain 1–$MAX_LIST_SIZE entries."
        }
        if (pkg.sponsor.name.isBlank() || pkg.sponsor.memo.isBlank()) {
            errors += "Sponsor name and memo are required."
        }
        if (pkg.delivery.capacityPoints <= 0) {
            errors += "Sprint capacityPoints must be > 0."
        }
        if (pkg.delivery.businessAcceptanceOwner.isBlank()) {
            errors += "delivery.businessAcceptanceOwner is required."
        }
        if (pkg.delivery.changeAuthority.isBlank()) {
            errors += "delivery.changeAuthority is required."
        }

        // Size caps
        if (pkg.metrics.size > MAX_LIST_SIZE || pkg.evidence.size > MAX_LIST_SIZE ||
            pkg.stakeholders.size > 6 || pkg.requirements.size > MAX_LIST_SIZE ||
            pkg.tests.size > MAX_LIST_SIZE || pkg.process.asIs.size > MAX_LIST_SIZE ||
            pkg.process.toBe.size > MAX_LIST_SIZE
        ) {
            errors += "One or more scenario collections exceed safe size limits."
        }

        // Metrics consistency & units
        if (pkg.metrics.isEmpty()) errors += "At least one metric is required."
        val metricIds = pkg.metrics.map { it.id }
        if (metricIds.size != metricIds.toSet().size) errors += "Duplicate metric IDs found."
        pkg.metrics.forEach { m ->
            if (m.id.isBlank() || m.name.isBlank() || m.unit.isBlank()) {
                errors += "Metric '${m.id}' must define id, name, and unit."
            }
            if (m.comparator.uppercase() !in setOf("LTE", "GTE")) {
                errors += "Metric '${m.id}' has invalid comparator '${m.comparator}' (use LTE or GTE)."
            }
            validateMetricValue(m.id, "baseline", m.baseline, errors)
            validateMetricValue(m.id, "pilot", m.pilot, errors)
        }

        // Evidence
        val evidenceIds = pkg.evidence.map { it.id }
        val evidenceSet = evidenceIds.toSet()
        if (evidenceIds.size != evidenceSet.size) errors += "Duplicate evidence IDs found."
        pkg.evidence.forEach { ev ->
            if (ev.id.isBlank() || ev.source.isBlank() || ev.text.isBlank()) {
                errors += "Evidence '${ev.id}' must have non-blank id, source, and text."
            }
            if (ev.stage !in 1..5) errors += "Evidence '${ev.id}' has invalid stage ${ev.stage}."
        }
        val pilotReports = pkg.evidence.filter { it.isPilotReport }
        if (pilotReports.isEmpty()) {
            errors += "At least one Stage 5 evidence item must set isPilotReport = true."
        }
        val keyControls = pkg.evidence.filter { it.isKeyControl }
        if (keyControls.isEmpty()) {
            errors += "At least one evidence item must set isKeyControl = true."
        }

        // Stakeholders & Dialogue
        if (pkg.stakeholders.size !in 3..6) {
            errors += "Expected 3–6 stakeholders, found ${pkg.stakeholders.size}."
        }
        val stakeholderIds = pkg.stakeholders.map { it.id }
        val stakeholderSet = stakeholderIds.toSet()
        if (stakeholderIds.size != stakeholderSet.size) errors += "Duplicate stakeholder IDs found."

        val allNodes = pkg.stakeholders.flatMap { it.dialogue }
        val nodeIds = allNodes.map { it.id }
        val nodeSet = nodeIds.toSet()
        if (nodeIds.size != nodeSet.size) errors += "Duplicate dialogue node IDs found."

        val nodeById = allNodes.associateBy { it.id }
        val unlockedEvidenceSet = mutableSetOf<String>()

        pkg.stakeholders.forEach { s ->
            if (s.power.lowercase() !in setOf("high", "low")) {
                errors += "Stakeholder '${s.id}' has invalid power '${s.power}'."
            }
            if (s.interest.lowercase() !in setOf("high", "low")) {
                errors += "Stakeholder '${s.id}' has invalid interest '${s.interest}'."
            }
            if (s.dialogue.isEmpty()) {
                errors += "Stakeholder '${s.id}' must have at least one dialogue node."
            }
            s.dialogue.forEach { d ->
                if (d.keywords.isEmpty()) errors += "Dialogue '${d.id}' has no trigger keywords."
                if (d.unlocksEvidenceId !in evidenceSet) {
                    errors += "Dialogue '${d.id}' unlocks missing evidence '${d.unlocksEvidenceId}'."
                } else {
                    unlockedEvidenceSet += d.unlocksEvidenceId
                }
                if (d.requiresNodeId != null && d.requiresNodeId !in nodeSet) {
                    errors += "Dialogue '${d.id}' requires missing node '${d.requiresNodeId}'."
                }
            }
        }

        // Cycle check on dialogue prerequisites
        allNodes.forEach { start ->
            val visited = mutableSetOf<String>()
            var curr: String? = start.id
            while (curr != null) {
                if (!visited.add(curr)) {
                    errors += "Dialogue prerequisite cycle detected involving '$curr'."
                    break
                }
                curr = nodeById[curr]?.requiresNodeId
            }
        }

        // Reachable Stage 2 evidence check
        pkg.evidence.filter { it.stage == 2 }.forEach { ev ->
            if (ev.id !in unlockedEvidenceSet) {
                errors += "Stage 2 evidence '${ev.id}' is unreachable from any stakeholder dialogue node."
            }
        }

        // Discovery links
        if (pkg.discovery.hypotheses.isEmpty()) {
            errors += "Discovery must include at least one hypothesis."
        }
        pkg.discovery.hypotheses.forEach { h ->
            h.supportedByEvidenceIds.forEach { evId ->
                if (evId !in evidenceSet) errors += "Hypothesis '${h.id}' references missing evidence '$evId'."
            }
        }
        pkg.discovery.contextFactors.forEach { cf ->
            if (cf.evidenceId != null && cf.evidenceId !in evidenceSet) {
                errors += "Context factor '${cf.category}' references missing evidence '${cf.evidenceId}'."
            }
        }

        // Process nodes & branches
        if (pkg.process.asIs.size < 3 || pkg.process.toBe.size < 2) {
            errors += "Process must define at least 3 As-Is and 2 To-Be steps."
        }
        validateProcessList("asIs", pkg.process.asIs, errors)
        validateProcessList("toBe", pkg.process.toBe, errors)
        val traceEvId = pkg.process.traceHighlight.evidenceId
        if (traceEvId !in evidenceSet) {
            errors += "Process traceHighlight references missing evidence '$traceEvId'."
        }
        if (pkg.process.traceHighlight.waitingMinutes < 0 || pkg.process.traceHighlight.workMinutes < 0) {
            errors += "Process traceHighlight minutes cannot be negative."
        }

        // Requirements & feasible mandatory scope
        if (pkg.requirements.size < 2) errors += "At least 2 requirements are required."
        val reqIds = pkg.requirements.map { it.id }
        val reqSet = reqIds.toSet()
        if (reqIds.size != reqSet.size) errors += "Duplicate requirement IDs found."
        pkg.requirements.forEach { r ->
            if (r.points <= 0) errors += "Requirement '${r.id}' points must be > 0."
            if (r.ownerStakeholderId !in stakeholderSet) {
                errors += "Requirement '${r.id}' references missing owner '${r.ownerStakeholderId}'."
            }
            if (r.sourceEvidenceIds.isEmpty()) {
                errors += "Requirement '${r.id}' must cite at least one source evidence ID."
            }
            r.sourceEvidenceIds.forEach { evId ->
                if (evId !in evidenceSet) {
                    errors += "Requirement '${r.id}' references missing evidence '$evId'."
                }
            }
        }
        val mandatoryPoints = pkg.requirements
            .filter { it.isMandatorySafeguard || it.priority.equals("Must", ignoreCase = true) }
            .sumOf { it.points }
        if (mandatoryPoints == 0) {
            errors += "Scenario must designate at least one mandatory/Must requirement."
        }
        if (mandatoryPoints > pkg.delivery.capacityPoints) {
            errors += "Mandatory scope ($mandatoryPoints pts) exceeds sprint capacity (${pkg.delivery.capacityPoints} pts)."
        }

        // Change request
        val cr = pkg.changeRequest
        if (cr.id.isBlank() || cr.requestText.isBlank() || cr.fromRole.isBlank()) {
            errors += "Change request must define id, requestText, and fromRole."
        }
        if (cr.affectedRequirementIds.isEmpty()) {
            errors += "Change request must reference at least one affected requirement."
        }
        cr.affectedRequirementIds.forEach { reqId ->
            if (reqId !in reqSet) errors += "Change request '${cr.id}' references missing requirement '$reqId'."
        }
        if (cr.controlEvidenceIds.isEmpty()) {
            errors += "Change request must reference at least one control evidence ID."
        }
        cr.controlEvidenceIds.forEach { evId ->
            if (evId !in evidenceSet) errors += "Change request '${cr.id}' references missing evidence '$evId'."
        }

        // Tests (must have at least one blocking failure with retest for Stage 5 acceptance gate)
        if (pkg.tests.size < 2) errors += "At least 2 UAT test scenarios are required."
        val testIds = pkg.tests.map { it.id }
        if (testIds.size != testIds.toSet().size) errors += "Duplicate test IDs found."
        pkg.tests.forEach { t ->
            if (t.requirementId !in reqSet) {
                errors += "Test '${t.id}' references missing requirement '${t.requirementId}'."
            }
            if (t.firstRun.lowercase() !in setOf("pass", "fail")) {
                errors += "Test '${t.id}' has invalid firstRun '${t.firstRun}'."
            }
            if (t.severity.lowercase() !in setOf("normal", "blocking")) {
                errors += "Test '${t.id}' has invalid severity '${t.severity}'."
            }
        }
        val blockingFails = pkg.tests.filter {
            it.severity.equals("blocking", ignoreCase = true) && it.firstRun.equals("fail", ignoreCase = true)
        }
        if (blockingFails.isEmpty()) {
            errors += "Scenario must include at least one blocking test that fails first run."
        } else if (blockingFails.any { it.retestActual.isNullOrBlank() }) {
            errors += "Every blocking first-run failure test must define retestActual."
        }

        // Outcome
        if (pkg.outcome.pilotCondition.isBlank() || pkg.outcome.causationNote.isBlank()) {
            errors += "Outcome must define pilotCondition and causationNote."
        }

        // 8-check rubric (2 per pillar across P1–P4)
        if (pkg.rubric.size != 8) {
            errors += "Scenario rubric must define exactly 8 checks (2 per pillar), found ${pkg.rubric.size}."
        }
        val rubricIds = pkg.rubric.map { it.checkId }
        if (rubricIds.size != rubricIds.toSet().size) errors += "Duplicate rubric check IDs found."
        val expectedPillars = listOf("P1", "P2", "P3", "P4")
        expectedPillars.forEach { pillar ->
            val count = pkg.rubric.count { it.pillarId == pillar }
            if (count != 2) errors += "Rubric pillar $pillar must have exactly 2 checks (found $count)."
        }

        return if (errors.isEmpty()) {
            ScenarioValidationResult.Valid(pkg)
        } else {
            ScenarioValidationResult.Invalid(errors)
        }
    }

    private fun validateMetricValue(
        metricId: String,
        label: String,
        value: ScenarioMetricValue,
        errors: MutableList<String>
    ) {
        if (value.count != null && value.total != null) {
            if (value.total <= 0) {
                errors += "Metric '$metricId' $label total must be > 0."
            }
            if (value.count < 0 || value.count > value.total) {
                errors += "Metric '$metricId' $label count (${value.count}) out of range 0..${value.total}."
            }
        } else if (value.volume != null && value.minutesPerUnit != null) {
            if (value.volume < 0 || value.minutesPerUnit < 0) {
                errors += "Metric '$metricId' $label volume/minutesPerUnit cannot be negative."
            }
        } else if (value.count != null) {
            if (value.count < 0) {
                errors += "Metric '$metricId' $label count cannot be negative."
            }
        } else {
            errors += "Metric '$metricId' $label has no measurable numeric value."
        }
    }

    private fun validateProcessList(
        name: String,
        nodes: List<ScenarioProcessNode>,
        errors: MutableList<String>
    ) {
        val ids = nodes.map { it.id }
        val idSet = ids.toSet()
        if (ids.size != idSet.size) errors += "Duplicate process node IDs found in $name."
        nodes.forEach { n ->
            if (n.id.isBlank() || n.lane.isBlank() || n.label.isBlank()) {
                errors += "Process node '${n.id}' in $name must define id, lane, and label."
            }
            n.nextIds.forEach { nextId ->
                if (nextId !in idSet) {
                    errors += "Process node '${n.id}' in $name points to missing next node '$nextId'."
                }
            }
        }
    }
}
