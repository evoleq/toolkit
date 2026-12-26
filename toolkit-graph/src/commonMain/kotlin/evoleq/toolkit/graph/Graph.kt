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
     * the original snapshot is unchanged on either success or failure. Takes expected
     * O(k + n + r) time for k requested identities, n elements and r references.
     */
    fun remove(ids: List<String>): GraphResult<Snapshot> = removeWithPolicy(ids, policy)

    /** Shares structural removal ordering with host-selected validation without inheriting policy. */
    internal fun removeWithPolicy(ids: List<String>, candidatePolicy: GraphPolicy): GraphResult<Snapshot> {
        val requested = linkedSetOf<String>()
        for (id in ids) {
            if (!requested.add(id)) return GraphResult.Failure(GraphProblem.DuplicateRemoval(id))
            if (id !in byId) return GraphResult.Failure(GraphProblem.UnknownIdentity(id))
        }
        for (row in rows) {
            if (row.id in requested) continue
            for (ref in row.refs) {
                if (ref in requested) {
                    return GraphResult.Failure(GraphProblem.ReferencedIdentity(ref, row.id))
                }
            }
        }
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
