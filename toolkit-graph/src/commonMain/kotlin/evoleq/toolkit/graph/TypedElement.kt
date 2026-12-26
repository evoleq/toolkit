package evoleq.toolkit.graph

import evoleq.toolkit.types.Option

/**
 * Product of identity, ordered references and optional opaque payload. References and payload may
 * coexist. This row alone imposes no structural validity or ownership on [id], [refs] or [value].
 * [Option.None] means absence; [Option.Some] preserves even a nullable payload's present null.
 */
data class TypedElement<I, B>(
    val id: I,
    val refs: List<I> = emptyList(),
    val value: Option<B> = Option.None
)

/**
 * A validated String-ID structure paired with a partial payload map. Created by [withPayloads] or
 * [toPayloadSnapshot]; every payload key belongs to [snapshot]. The map and reference containers are
 * detached, while opaque B objects are shared unchanged: callers own their lifetime, mutation and
 * any deeper copying. Use immutable payloads when value stability is required.
 *
 * This is a structural adapter, not policy authority. Attaching payloads preserves the supplied
 * snapshot instance without executing its legacy policy. Rebuilding from typed rows uses
 * [Snapshot.of] with its default policy; typed rows carry neither policy nor publication authority.
 * Payloads are not added to the v1 JSON codec; callers must retain them separately when encoding
 * [snapshot]. No payload serialization, interpretation or equality contract is introduced here.
 */
class PayloadSnapshot<B> internal constructor(
    val snapshot: Snapshot,
    payloads: Map<String, B>
) {
    private val values: Map<String, B> = payloads.toMap()

    /** Detached partial map; present null is a stored entry, not absence. O(p) for p payloads. */
    fun payloads(): Map<String, B> = values.toMap()

    /**
     * Detached rows and reference lists in snapshot order, including repeated references.
     * Payload objects are shared. Takes O(n + r + p) time and space.
     */
    fun elements(): List<TypedElement<String, B>> {
        // Wrap entries rather than using nullable lookup on B: Some(null) must survive.
        val present = values.mapValues { (_, value) -> Option.Some(value) }
        return snapshot.elements().map { row ->
            TypedElement(row.id, row.refs, present[row.id] ?: Option.None)
        }
    }
}

/**
 * Attaches a partial payload map without dropping unknown keys. The first unknown key in captured
 * entry order fails with [GraphProblem.UnknownIdentity]. Existing structure is already valid;
 * no policy is run. Input containers are copied; opaque payload objects remain caller-owned.
 * Takes expected O(p) time and O(p) space for p payloads, using the existing identity index without
 * enumerating rows or references, including for an empty map. Captures input once before validation;
 * iteration over a concurrently changing caller map is not guaranteed to be atomic.
 */
fun <B> Snapshot.withPayloads(payloads: Map<String, B>): GraphResult<PayloadSnapshot<B>> {
    val owned = payloads.toMap()
    return owned.keys.firstOrNull { !containsIdentity(it) }
        ?.let { GraphResult.Failure(GraphProblem.UnknownIdentity(it)) }
        ?: GraphResult.Success(PayloadSnapshot(this, owned))
}

/**
 * Lossless structural/payload projection for String IDs. [Snapshot.of] alone validates structure,
 * retaining its identity-before-reference failure precedence. Only successful structure proceeds
 * to payload collection; absent values create no map entry. Row order and reference multiplicity
 * are preserved. Containers are detached, payload objects shared. O(n + r) time and space.
 * Captures rows and reference containers once before projecting structure and values; iteration over
 * concurrently changing caller collections is not guaranteed to be atomic.
 */
fun <B> List<TypedElement<String, B>>.toPayloadSnapshot(): GraphResult<PayloadSnapshot<B>> {
    val owned = map { it.copy(refs = it.refs.toList()) }
    return when (val structure = Snapshot.of(owned.map { Element(it.id, it.refs) })) {
        is GraphResult.Failure -> structure
        is GraphResult.Success -> {
            val payloads = owned.asSequence().mapNotNull { row ->
                when (val value = row.value) {
                    Option.None -> null
                    // The pair is present even when its payload is null.
                    is Option.Some -> row.id to value.value
                }
            }.toMap()
            GraphResult.Success(PayloadSnapshot(structure.value, payloads))
        }
    }
}
