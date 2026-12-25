package evoleq.toolkit.serialization.graph.typed

import evoleq.toolkit.graph.Snapshot as GraphSnapshot
import evoleq.toolkit.serialization.graph.general.Snapshot as SerializationSnapshot
import evoleq.toolkit.serialization.graph.typed.Kind.*

private fun Interpretation.detached() = copy(
    scopes = scopes.toMutableMap(), assignments = assignments.toMutableList(), prefix = prefix.toMutableList()
)

// The binding selects one of two fixed application vocabularies at version 1.
internal enum class Kind(val arity: Int, val vocabulary: String = "diagram") {
    GRAPH(0), GROUP(0), COMMENT(1), LABEL(1), ARROW(2), MEMBERSHIP(2), CONTAINS(2),
    PUMP(0, "equipment"), TANK(0, "equipment"), INSPECTION(1, "equipment"),
    SUPPLY(2, "equipment"), RETURN(2, "equipment")
}

internal class Row(val kind: Kind, val refs: List<String>)

internal class Context private constructor(
    private val ids: () -> List<String>,
    private val references: (String) -> List<String>?,
    val binding: Binding,
    input: Interpretation
) {
    constructor(snapshot: SerializationSnapshot, binding: Binding, input: Interpretation) : this(
        { snapshot.elements().map { it.id } }, snapshot::get, binding, input
    )

    constructor(snapshot: GraphSnapshot, binding: Binding, input: Interpretation) : this(
        { snapshot.elements().map { it.id } }, snapshot::get, binding, input
    )

    private val captured = input.detached()
    private val assignments = captured.assignments.groupBy { it.id }

    fun interpretation(): Interpretation = captured.detached()

    fun elementIds(): List<String> = ids()

    fun structure(): List<Pair<String, List<String>>> =
        ids().map { id -> id to checkNotNull(references(id)) }

    fun contextProblem(vocabulary: String): Rejected? = when {
        binding != captured.binding -> WrongContext(binding, captured.binding)
        binding.vocabulary != vocabulary || binding.version != 1 -> UnavailableVocabulary(binding, vocabulary, 1)
        else -> null
    }

    // An unconstrained position accepts any recognized diagram role. Stop at this
    // row's arity so a reference to another arrow never triggers recursive traversal.
    fun row(id: String, step: Step, expected: Kind? = null): Reading<Row> {
        contextProblem(expected?.vocabulary ?: "diagram")?.let { return it }
        val scope = captured.scopes[id]
        if (scope != binding.scope) return ForeignScope(step, id, binding.scope, scope)
        val refs = references(id) ?: return MissingId(step, id)
        val candidates = assignments[id] ?: return MissingRole(step, id)
        if (candidates.size != 1) return AmbiguousRole(step, id, candidates.size)
        val name = candidates[0].role
        val kind = Kind.entries.find { it.vocabulary == binding.vocabulary && it.name == name }
            ?: return UnknownRole(step, id, name)
        if (expected != null && kind != expected) return WrongRole(step, id, expected.name, name)
        if (refs.size != kind.arity) return WrongArity(step, id, kind.arity, refs.size)
        return Read(Row(kind, refs))
    }

    // Inspect only immediate references, in tuple order. Local queries impose
    // stricter requirements on their starting subject than global validation.
    fun rowWithReferences(id: String, step: Step, expected: Kind? = null): Reading<Row> {
        val result = row(id, step, expected)
        val element = when (result) {
            is Rejected -> return result
            is Read -> result.value
        }
        fun check(index: Int, at: Step, kind: Kind? = null): Rejected? =
            when (val ref = row(element.refs[index], at, kind)) {
                is Rejected -> ref
                is Read -> null
            }
        val problem = when (element.kind) {
            GRAPH, GROUP, PUMP, TANK, RETURN -> null
            COMMENT -> check(0, Step.SUBJECT)
            LABEL -> check(0, Step.OWNER, ARROW)
            ARROW -> check(0, Step.SOURCE) ?: check(1, Step.TARGET)
            MEMBERSHIP -> check(0, Step.ELEMENT) ?: check(1, Step.GROUP, GROUP)
            CONTAINS -> check(0, Step.PARENT, GRAPH) ?: check(1, Step.CHILD, GRAPH)
            INSPECTION -> check(0, Step.SUPPLY, SUPPLY)
            SUPPLY -> check(0, Step.SOURCE, PUMP) ?: check(1, Step.TARGET, TANK)
        }
        return problem ?: result
    }
}
