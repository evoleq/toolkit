package evoleq.toolkit.serialization.graph

internal fun construct(model: Model, types: Vocabulary, document: Document): Check<Snapshot> {
    val input = document.owned()
    input.checkScopes()?.let { return it }
    val records = input.records.associateBy { it.key }
    val vocabulary = Vocabulary(types.nodes.toSet(), types.rules.toSet())
    val relationTypes = vocabulary.rules.mapTo(mutableSetOf()) { it.type }
    for (record in input.records) {
        for (ref in record.references()) {
            if (ref.graph != record.key.graph) return Invalid(Problem.Foreign, ref)
            if (ref !in records) return Invalid(Problem.Missing, ref)
        }
        val problem = record.checkKind(model, vocabulary, relationTypes, records)
        if (problem != null) return Invalid(problem, record.key)
    }
    return Valid(Graph(model, vocabulary, input, records))
}

private fun Document.owned() = Document(graphs.toList(), contains.toList(), records.toList(), retired.toList())

private fun Document.checkScopes(): Invalid? {
    if (graphs.any { it.isBlank() }) return Invalid(Problem.Blank)
    val scopes = graphs.toSet()
    if (scopes.size != graphs.size) return Invalid(Problem.Duplicate)
    val seen = mutableSetOf<Ref>()
    for (key in records.map { it.key } + retired) {
        if (key.id.isBlank() || key.graph.isBlank()) return Invalid(Problem.Blank, key)
        if (key.graph !in scopes) return Invalid(Problem.Missing, key)
        if (!seen.add(key)) return Invalid(Problem.Duplicate, key)
    }

    val parents = mutableMapOf<String, String>()
    for ((parent, child) in contains) {
        if (parent !in scopes || child !in scopes) return Invalid(Problem.Missing)
        if (parents.put(child, parent) != null) return Invalid(Problem.Parent)
    }
    // Each completed path terminates at a root or a previously checked path.
    val complete = mutableSetOf<String>()
    for (start in graphs) {
        if (start in complete) continue
        val path = mutableSetOf<String>()
        var current: String? = start
        while (current != null && current !in complete) {
            if (!path.add(current)) return Invalid(Problem.Cycle)
            current = parents[current]
        }
        complete.addAll(path)
    }
    return null
}

// A's one-ended annotation participates in incoming incidence. Its second
// addressing rule (Dependency) joins annotations, never ordinary nodes.
private data class Ends(val type: String, val from: Ref?, val to: Ref)
private fun Record.ends(): Ends? = when (this) {
    is Arrow -> Ends(type, from, to)
    is Annotation -> Ends(type, null, target)
    is Dependency -> Ends(type, from, to)
    is Label, is Membership, is Node -> null
}

private fun Record.references(): List<Ref> = when (this) {
    is Label -> listOf(owner)
    is Membership -> listOf(member, group)
    is Node -> emptyList()
    else -> with(checkNotNull(ends())) { listOfNotNull(from, to) }
}

private fun Record.checkKind(
    model: Model,
    vocabulary: Vocabulary,
    relationTypes: Set<String>,
    records: Map<Ref, Record>
): Problem? {
    when (this) {
        is Node -> return if (type.isNotBlank() && type in vocabulary.nodes) null else Problem.UnknownType
        is Label -> return if (records[owner] is Arrow) null else Problem.Incompatible
        is Membership -> {
            val node = records[member] as? Node
            val container = records[group] as? Node
            return if (node?.group == false && container?.group == true) null else Problem.Incompatible
        }
        else -> Unit
    }

    val ends = checkNotNull(ends())
    if (ends.type.isBlank() || ends.type !in relationTypes) return Problem.UnknownType
    val source = ends.from?.let { records.getValue(it) }
    val target = records.getValue(ends.to)
    fun Record.isEndpoint() = this is Node || (model == Model.B && this is Arrow)
    val allowed = when (this) {
        is Arrow -> source?.isEndpoint() == true && target.isEndpoint()
        is Annotation -> model == Model.A && target is Arrow
        is Dependency -> model == Model.A && source is Annotation && target is Annotation
        else -> false
    }
    if (!allowed) return Problem.Incompatible
    val rule = Rule(ends.type, source?.endpointType(), target.endpointType())
    return if (rule in vocabulary.rules) null else Problem.Incompatible
}

private fun Record.endpointType(): String = when (this) {
    is Node -> type
    is Arrow -> type
    is Annotation -> type
    else -> error("Expected an admissible endpoint")
}

private class Graph(
    override val model: Model,
    private val vocabulary: Vocabulary,
    private val input: Document,
    private val records: Map<Ref, Record>
) : Snapshot {
    override fun get(key: Ref) = records[key]
    override fun document() = input.owned()

    override fun incoming(key: Ref) = incidence { it.to == key }
    override fun outgoing(key: Ref) = incidence { it.from == key }

    private fun incidence(matches: (Ends) -> Boolean): Set<Ref> = buildSet {
        for (record in input.records) {
            val ends = record.ends() ?: continue
            if (matches(ends)) add(record.key)
        }
    }

    // Positive-length reachability includes the starting key exactly on a cycle.
    override fun dependencies(key: Ref): Set<Ref> {
        val pending = ArrayDeque<Ref>()
        val reached = mutableSetOf<Ref>()
        pending.addLast(key)
        while (pending.isNotEmpty()) {
            val next = records[pending.removeFirst()] ?: continue
            for (ref in next.references()) if (reached.add(ref)) pending.addLast(ref)
        }
        return reached
    }

    override fun edit(add: List<Record>, replace: List<Record>, remove: List<Ref>): Check<Snapshot> {
        val touched = mutableSetOf<Ref>()
        for (key in (add + replace).map { it.key } + remove) {
            if (!touched.add(key)) return Invalid(Problem.Duplicate, key)
        }
        val retired = input.retired.toSet()
        for (record in add) {
            if (record.key in records) return Invalid(Problem.Duplicate, record.key)
            if (record.key in retired) return Invalid(Problem.Rebound, record.key)
        }
        for (record in replace) {
            val previous = records[record.key] ?: return Invalid(Problem.Missing, record.key)
            if (!previous.sameIdentity(record)) return Invalid(Problem.Rebound, record.key)
        }
        for (key in remove) if (key !in records) return Invalid(Problem.Missing, key)

        val updates = replace.associateBy { it.key }
        val removed = remove.toSet()
        val kept = input.records.filterNot { it.key in removed }.map { updates[it.key] ?: it }
        return construct(model, vocabulary, input.copy(records = kept + add, retired = input.retired + remove))
    }
}

// Rewiring is explicit. Changing kind, type or label owner needs a fresh identity.
private fun Record.sameIdentity(other: Record) = when (this) {
    is Node -> other is Node && group == other.group && type == other.type
    is Arrow -> other is Arrow && type == other.type
    is Annotation -> other is Annotation && type == other.type
    is Dependency -> other is Dependency && type == other.type
    is Label -> other is Label && owner == other.owner
    is Membership -> other is Membership && member == other.member
}
