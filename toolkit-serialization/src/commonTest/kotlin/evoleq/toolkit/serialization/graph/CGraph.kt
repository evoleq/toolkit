package evoleq.toolkit.serialization.graph

import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CTarget
@Serializable @SerialName("element")
internal data class ElementRef(val key: Ref) : CTarget
@Serializable @SerialName("graph")
internal data class GraphRef(val graph: String) : CTarget
@Serializable
internal data class Comment(val key: Ref, val type: String, val subject: CTarget)
@Serializable
internal data class CArrow(val key: Ref, val type: String, val from: CTarget, val to: CTarget)
@Serializable
internal data class CDocument(
    val graphs: List<String>,
    @Required val contains: List<Contains> = emptyList(),
    @Required val nodes: List<Node> = emptyList(),
    @Required val arrows: List<CArrow> = emptyList(),
    @Required val comments: List<Comment> = emptyList(),
    @Required val labels: List<Label> = emptyList(),
    @Required val memberships: List<Membership> = emptyList(),
    @Required val retired: List<Ref> = emptyList()
)

internal typealias CPolicy = (CDocument) -> Invalid?

internal interface CSnapshot {
    fun document(): CDocument
    fun incoming(scope: String, target: CTarget): Set<Ref>
    fun outgoing(scope: String, source: CTarget): Set<Ref>
    fun dependencies(key: Ref): Set<CTarget>
    fun remove(keys: List<Ref>): Check<CSnapshot>
}

private fun CDocument.owned() = CDocument(
    graphs.toList(), contains.toList(), nodes.toList(), arrows.toList(),
    comments.toList(), labels.toList(), memberships.toList(), retired.toList()
)

internal fun checkC(document: CDocument, policy: CPolicy = { null }): Check<CSnapshot> {
    val input = document.owned()
    val scopes = input.graphs.toSet()
    input.checkForest(scopes)?.let { return it }
    val records = mutableMapOf<Ref, Entry>()
    for (entry in input.entries()) {
        val key = entry.key
        if (key.graph.isBlank() || key.id.isBlank()) return Invalid(Problem.Blank, key)
        if (key.graph !in scopes) return Invalid(Problem.Missing, key)
        if (key in records) return Invalid(Problem.Duplicate, key)
        records[key] = entry
    }
    for (node in input.nodes) if (node.type.isBlank()) return Invalid(Problem.UnknownType, node.key)
    for (arrow in input.arrows) if (arrow.type.isBlank()) return Invalid(Problem.UnknownType, arrow.key)
    for (comment in input.comments) if (comment.type.isBlank()) return Invalid(Problem.UnknownType, comment.key)
    val children = input.contains.toSet()
    for (entry in records.values) {
        entry.resolve(records, scopes, children)?.let { return it }
    }
    // A policy can retain its argument. Never share the validated lists with it.
    policy(input.owned())?.let { return it }
    return Valid(CGraph(input, records, policy))
}

private fun CDocument.checkForest(scopes: Set<String>): Invalid? {
    if (graphs.any { it.isBlank() }) return Invalid(Problem.Blank)
    if (scopes.size != graphs.size) return Invalid(Problem.Duplicate)
    val children = mutableSetOf<String>()
    for ((parent, child) in contains) {
        if (parent !in scopes || child !in scopes) return Invalid(Problem.Missing)
        if (!children.add(child)) return Invalid(Problem.Parent)
    }
    // With at most one parent, a cycle cannot be reached from any root.
    val byParent = contains.groupBy({ it.parent }, { it.child })
    val pending = ArrayDeque(graphs.filterNot { it in children })
    var visited = 0
    while (pending.isNotEmpty()) {
        val parent = pending.removeFirst()
        pending.addAll(byParent[parent].orEmpty())
        visited++
    }
    return if (visited == graphs.size) null else Invalid(Problem.Cycle)
}

private enum class Kind { NODE, GROUP, ARROW, COMMENT, LABEL, MEMBERSHIP, RETIRED }
private data class Entry(val key: Ref, val kind: Kind, val refs: List<CTarget> = emptyList())

private fun CDocument.entries() = sequence {
    for (n in nodes) yield(Entry(n.key, if (n.group) Kind.GROUP else Kind.NODE))
    for (a in arrows) yield(Entry(a.key, Kind.ARROW, listOf(a.from, a.to)))
    for (c in comments) yield(Entry(c.key, Kind.COMMENT, listOf(c.subject)))
    for (l in labels) yield(Entry(l.key, Kind.LABEL, listOf(ElementRef(l.owner))))
    for (m in memberships) yield(Entry(m.key, Kind.MEMBERSHIP, listOf(ElementRef(m.member), ElementRef(m.group))))
    for (key in retired) yield(Entry(key, Kind.RETIRED))
}

private fun Entry.resolve(records: Map<Ref, Entry>, scopes: Set<String>, children: Set<Contains>): Invalid? {
    for ((index, ref) in refs.withIndex()) when (ref) {
        is GraphRef -> {
            if (ref.graph !in scopes) return Invalid(Problem.Missing, key)
            if (ref.graph != key.graph && Contains(key.graph, ref.graph) !in children)
                return Invalid(Problem.Foreign, key)
        }
        is ElementRef -> {
            if (ref.key.graph != key.graph) return Invalid(Problem.Foreign, ref.key)
            val target = records[ref.key]?.kind
            if (target == null || target == Kind.RETIRED) return Invalid(Problem.Missing, ref.key)
            val allowed = when (kind) {
                Kind.LABEL -> target == Kind.ARROW
                Kind.MEMBERSHIP -> if (index == 0) target == Kind.NODE else target == Kind.GROUP
                else -> target != Kind.MEMBERSHIP
            }
            if (!allowed) return Invalid(Problem.Incompatible, key)
        }
    }
    return null
}

private class CGraph(
    private val input: CDocument,
    private val records: Map<Ref, Entry>,
    private val policy: CPolicy
) : CSnapshot {
    override fun document() = input.owned()

    override fun incoming(scope: String, target: CTarget) = buildSet {
        for (a in input.arrows) if (a.key.graph == scope && a.to == target) add(a.key)
        for (c in input.comments) if (c.key.graph == scope && c.subject == target) add(c.key)
    }

    override fun outgoing(scope: String, source: CTarget) = buildSet {
        for (a in input.arrows) if (a.key.graph == scope && a.from == source) add(a.key)
    }

    override fun dependencies(key: Ref): Set<CTarget> {
        val pending = ArrayDeque<Ref>()
        val reached = mutableSetOf<CTarget>()
        pending.addLast(key)
        while (pending.isNotEmpty()) {
            val entry = records[pending.removeFirst()] ?: continue
            for (ref in entry.refs) if (reached.add(ref) && ref is ElementRef) pending.addLast(ref.key)
        }
        return reached
    }

    override fun remove(keys: List<Ref>): Check<CSnapshot> {
        val removed = mutableSetOf<Ref>()
        for (key in keys) {
            if (!removed.add(key)) return Invalid(Problem.Duplicate, key)
            if (key !in records || records.getValue(key).kind == Kind.RETIRED) return Invalid(Problem.Missing, key)
        }
        return checkC(input.copy(
            nodes = input.nodes.filterNot { it.key in removed },
            arrows = input.arrows.filterNot { it.key in removed },
            comments = input.comments.filterNot { it.key in removed },
            labels = input.labels.filterNot { it.key in removed },
            memberships = input.memberships.filterNot { it.key in removed },
            retired = input.retired + removed
        ), policy)
    }
}
