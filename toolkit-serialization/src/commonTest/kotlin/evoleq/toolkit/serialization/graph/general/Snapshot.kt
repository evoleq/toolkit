package evoleq.toolkit.serialization.graph.general

internal data class Element(val id: String, val refs: List<String> = emptyList())

/** A pure check on detached rows. Capture stable inputs and use require to reject. */
internal typealias Policy = (List<Element>) -> Unit

internal class Snapshot private constructor(
    private val byId: Map<String, Element>,
    private val policy: Policy
) {
    companion object {
        fun of(elements: List<Element>, policy: Policy = {}): Snapshot {
            val index = linkedMapOf<String, Element>()
            for ((id, refs) in elements) {
                require(id.isNotBlank()) { "Blank identity" }
                require(id !in index) { "Duplicate identity $id" }
                index[id] = Element(id, refs.toList())
            }
            for ((id, refs) in index.values) {
                for (ref in refs) require(ref in index) { "$id refers to missing $ref" }
            }
            val candidate = Snapshot(index, policy)
            policy(candidate.elements())
            return candidate
        }
    }

    fun elements(): List<Element> = byId.values.map { it.copy(refs = it.refs.toList()) }

    operator fun get(id: String): List<String>? = byId[id]?.refs?.toList()

    fun referringTo(id: String): Set<String> = buildSet {
        for (row in byId.values) if (id in row.refs) add(row.id)
    }

    fun remove(ids: Set<String>): Snapshot {
        for (id in ids) require(id in byId) { "Unknown identity $id" }
        return of(byId.values.filterNot { it.id in ids }, policy)
    }
}
