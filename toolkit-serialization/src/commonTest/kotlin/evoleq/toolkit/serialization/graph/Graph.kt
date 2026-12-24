package evoleq.toolkit.serialization.graph

import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Untrusted flat inputs. Only construct() returns a validated graph.
@Serializable
internal enum class Model { A, B }
@Serializable
internal data class Ref(val graph: String, val id: String)
@Serializable
internal sealed interface Record { val key: Ref }
@Serializable @SerialName("node")
internal data class Node(override val key: Ref, val type: String, @Required val group: Boolean = false) : Record
@Serializable @SerialName("arrow")
internal data class Arrow(override val key: Ref, val type: String, val from: Ref, val to: Ref) : Record
@Serializable @SerialName("annotation")
internal data class Annotation(override val key: Ref, val type: String, val target: Ref) : Record
@Serializable @SerialName("dependency")
internal data class Dependency(override val key: Ref, val type: String, val from: Ref, val to: Ref) : Record
@Serializable @SerialName("label")
internal data class Label(override val key: Ref, val owner: Ref) : Record
@Serializable @SerialName("membership")
internal data class Membership(override val key: Ref, val member: Ref, val group: Ref) : Record
@Serializable
internal data class Contains(val parent: String, val child: String)
@Serializable
internal data class Document(
    val graphs: List<String>,
    val contains: List<Contains>,
    val records: List<Record>,
    @Required val retired: List<Ref> = emptyList()
)
internal data class Rule(val type: String, val source: String?, val target: String)
internal data class Vocabulary(val nodes: Set<String>, val rules: Set<Rule>)

internal enum class Problem {
    Blank, Duplicate, Missing, Foreign, Incompatible, UnknownType, Parent, Cycle, Rebound,
    Content, Anchor, Inventory, Version, Format
}
internal sealed interface Check<out T>
internal data class Valid<T>(val value: T) : Check<T>
internal data class Invalid(val reason: Problem, val key: Ref? = null) : Check<Nothing>

internal inline fun <T, R> Check<T>.then(next: (T) -> Check<R>): Check<R> = when (this) {
    is Invalid -> this
    is Valid -> next(value)
}

internal interface Snapshot {
    val model: Model
    operator fun get(key: Ref): Record?
    fun document(): Document
    fun incoming(key: Ref): Set<Ref>
    fun outgoing(key: Ref): Set<Ref>
    fun dependencies(key: Ref): Set<Ref>
    fun edit(
        add: List<Record> = emptyList(),
        replace: List<Record> = emptyList(),
        remove: List<Ref> = emptyList()
    ): Check<Snapshot>
}
