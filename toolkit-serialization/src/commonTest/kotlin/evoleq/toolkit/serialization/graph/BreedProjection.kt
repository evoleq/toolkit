package evoleq.toolkit.serialization.graph

import kotlinx.serialization.Serializable

@Serializable
internal data class Actor(val component: String, val role: String, val agent: String)
@Serializable
internal data class Step(val id: String, val edge: Ref, val from: Actor, val to: Actor)
@Serializable
internal data class Evidence(val id: String, val revision: Int, val edge: Ref?)
@Serializable
internal data class Run(val mission: String, val revision: Int, val step: Step, val evidence: List<Evidence>)
internal data class Projection(
    val step: Step,
    val mission: String?,
    val revision: Int?,
    val events: List<String>,
    val unknown: List<String>
)
internal data class Gate(
    val mission: String, val revision: Int, val phase: String, val target: String, val actor: Actor, val blocked: Boolean
)
internal data class Request(
    val mission: String, val revision: Int, val target: String, val actor: Actor, val replay: Boolean
)

internal fun projectDefinition(step: Step) = Projection(step, null, null, emptyList(), emptyList())

// One definition step in this fixture. Filtering preserves journal order,
// including repeated transfers with different event identities.
internal fun projectRun(run: Run, through: Int): Projection {
    require(through in 0..run.revision)
    val prefix = run.evidence.filter { it.revision <= through }
    return Projection(
        run.step, run.mission, through,
        events = prefix.filter { it.edge == run.step.edge }.map { it.id },
        unknown = prefix.filter { it.edge == null }.map { it.id }
    )
}

internal fun Projection.supports(comment: Text): Boolean =
    comment.key.graph == step.edge.graph && comment.event != null && comment.event in events

// Synthetic PLAN_GATE observation only. Neither a projection nor a graph
// supplies the authoritative gate, and there is no execution capability.
internal fun mayApprove(gate: Gate, request: Request): Boolean =
    !request.replay && !gate.blocked && gate.phase == "PLAN_GATE" &&
        gate.actor.role == "HUMAN" && request.actor == gate.actor &&
        gate.mission.isNotBlank() && request.mission == gate.mission &&
        gate.target.isNotBlank() && request.target == gate.target &&
        gate.revision >= 0 && request.revision == gate.revision

internal fun Run.checked(): Check<Run> {
    if (mission.isBlank() || step.id.isBlank() || step.edge.graph.isBlank() || step.edge.id.isBlank())
        return Invalid(Problem.Blank)
    for ((component, role, agent) in listOf(step.from, step.to)) {
        if (component.isBlank() || role.isBlank() || agent.isBlank()) return Invalid(Problem.Blank)
    }
    if (revision < 0) return Invalid(Problem.Format)
    val seen = mutableSetOf<String>()
    var previous = 0
    for (event in evidence) {
        if (event.id.isBlank()) return Invalid(Problem.Blank)
        if (!seen.add(event.id)) return Invalid(Problem.Duplicate)
        if (event.revision !in previous..revision) return Invalid(Problem.Format)
        if (event.edge != null && event.edge != step.edge) return Invalid(Problem.Foreign, event.edge)
        previous = event.revision
    }
    return Valid(copy(evidence = evidence.toList()))
}
