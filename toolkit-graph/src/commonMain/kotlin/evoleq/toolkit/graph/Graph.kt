package evoleq.toolkit.graph

/** One opaque identity and its ordered references. References may repeat. */
data class Element(val id: String, val refs: List<String> = emptyList())

/** A pure check on detached rows; use [require] to veto construction, updates, or decoded snapshots. */
typealias GraphPolicy = (List<Element>) -> Unit

/** A structural construction or update result; failures retain recovery-relevant data. */
sealed interface GraphResult<out T> {
    data class Success<T>(val value: T) : GraphResult<T>
    data class Failure(val problem: GraphProblem) : GraphResult<Nothing>
}

/** Structural failures. Domain-specific interpretation rules belong to callers. */
sealed interface GraphProblem {
    data class BlankIdentity(val id: String) : GraphProblem
    data class DuplicateIdentity(val id: String) : GraphProblem
    data class MissingReference(val element: String, val reference: String) : GraphProblem
    data class UnknownIdentity(val id: String) : GraphProblem
    data class DuplicateRemoval(val id: String) : GraphProblem
    data class ReferencedIdentity(val id: String, val referrer: String) : GraphProblem
}

/**
 * Immutable finite structure with unique nonblank identities and closed references.
 * Enumeration and equality preserve element order and each element's reference order.
 * Equality and hashCode are structural and exclude [GraphPolicy]; equal snapshots may therefore have
 * different policy-driven update outcomes.
 * Construction takes O(n + r) time and space for n elements and r references.
 */
class Snapshot private constructor(
    private val rows: List<Element>,
    private val policy: GraphPolicy
) {
    private val byId: Map<String, Element> = rows.associateBy { it.id }

    /** Expected O(1) identity membership without copying rows or references. */
    internal fun containsIdentity(id: String): Boolean = byId.containsKey(id)

    /** Shares privately owned immutable rows, exposing structure without legacy policy authority. */
    internal fun structuralValue(): Snapshot = Snapshot(rows) {}

    /** Returns an owned copy in construction order; takes O(n + r) time and space. */
    fun elements(): List<Element> = rows.map { it.copy(refs = it.refs.toList()) }

    /** Returns an owned reference list, or null when absent; O(1) lookup plus O(d) copy for degree d. */
    operator fun get(id: String): List<String>? = byId[id]?.refs?.toList()

    /**
     * Identities that directly reference [id], in snapshot enumeration order.
     * Takes O(n + r) time and O(n) result space.
     */
    fun referringTo(id: String): Set<String> = linkedSetOf<String>().apply {
        for (row in rows) if (id in row.refs) add(row.id)
    }

    /**
     * Removes exactly [ids] iff every remaining reference is closed. No cascade occurs;
     * rejects the lexicographically smallest unknown identity first, then the first repeated
     * known identity (by second occurrence), then the first surviving dangling reference in
     * element and reference order. Structural failure invokes no policy. On structural success,
     * the retained legacy policy runs once, even for empty removal; its exceptions propagate.
     * The original snapshot is unchanged on either success or failure. Captures [ids] in one
     * traversal using O(k) request storage. Takes expected O(k + n + r) time and space for
     * k requested identities, n elements and r references, excluding policy and string costs.
     */
    fun remove(ids: List<String>): GraphResult<Snapshot> = removeWithPolicy(ids, policy)

    /** Shares structural removal ordering with host-selected validation without inheriting policy. */
    internal fun removeWithPolicy(ids: List<String>, candidatePolicy: GraphPolicy): GraphResult<Snapshot> {
        // A single traversal of the caller captures both membership and occurrence order.
        val positions = ids.withIndex().groupBy({ it.value }, { it.index })
        val requested = positions.keys
        requested.asSequence().filterNot(::containsIdentity).minOrNull()?.let {
            return GraphResult.Failure(GraphProblem.UnknownIdentity(it))
        }

        // The first duplicate is determined by the second occurrence, not by key order.
        positions.entries.asSequence()
            .filter { it.value.size > 1 }
            .minByOrNull { it.value[1] }
            ?.let { return GraphResult.Failure(GraphProblem.DuplicateRemoval(it.key)) }

        val dangling = rows.asSequence()
            .filterNot { it.id in requested }
            .mapNotNull { row ->
                row.refs.firstOrNull { it in requested }?.let { GraphProblem.ReferencedIdentity(it, row.id) }
            }
            .firstOrNull()
        if (dangling != null) return GraphResult.Failure(dangling)
        return of(rows.filterNot { it.id in requested }, candidatePolicy)
    }

    override fun equals(other: Any?): Boolean =
        other is Snapshot && rows == other.rows

    override fun hashCode(): Int = rows.hashCode()

    companion object {
        /**
         * Validates the whole input before applying [policy] to detached rows and returning an immutable,
         * owned snapshot. Policy exceptions propagate. Takes O(n + r) time and space, excluding policy cost.
         */
        fun of(elements: List<Element>, policy: GraphPolicy = {}): GraphResult<Snapshot> {
            val owned = elements.map { it.copy(refs = it.refs.toList()) }
            val index = linkedMapOf<String, Element>()
            for (row in owned) {
                if (row.id.isBlank()) return Failure(GraphProblem.BlankIdentity(row.id))
                if (row.id in index) return Failure(GraphProblem.DuplicateIdentity(row.id))
                index[row.id] = row
            }
            for (row in owned) {
                for (ref in row.refs) {
                    if (ref !in index) return Failure(GraphProblem.MissingReference(row.id, ref))
                }
            }
            val snapshot = Snapshot(owned, policy)
            policy(snapshot.elements())
            return Success(snapshot)
        }
    }
}

private typealias Success<T> = GraphResult.Success<T>
private typealias Failure = GraphResult.Failure
