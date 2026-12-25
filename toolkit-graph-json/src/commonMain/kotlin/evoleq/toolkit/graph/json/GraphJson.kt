package evoleq.toolkit.graph.json

import evoleq.toolkit.graph.Element
import evoleq.toolkit.graph.GraphPolicy
import evoleq.toolkit.graph.GraphProblem
import evoleq.toolkit.graph.GraphResult
import evoleq.toolkit.graph.Snapshot
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val VERSION = 1
private val wireJson = Json

@Serializable
private data class Document(val version: Int, val elements: List<Row>)

@Serializable
private data class Row(val id: String, val refs: List<String>)

sealed interface GraphJsonProblem {
    data object MalformedDocument : GraphJsonProblem
    data class UnsupportedVersion(val version: Int) : GraphJsonProblem
    data class InvalidStructure(val problem: GraphProblem) : GraphJsonProblem
}

sealed interface GraphJsonResult<out T> {
    data class Success<T>(val value: T) : GraphJsonResult<T>
    data class Failure(val problem: GraphJsonProblem) : GraphJsonResult<Nothing>
}

/** Encodes the structural JSON v1 vocabulary without attaching host provenance. */
fun Snapshot.encodeGraphJson(): String = wireJson.encodeToString(
    Document(VERSION, elements().map { Row(it.id, it.refs) })
)

/** Decodes JSON v1 and delegates structural checks and the supplied [policy] to the graph factory. */
fun decodeGraphJson(wire: String, policy: GraphPolicy = {}): GraphJsonResult<Snapshot> {
    val document = try {
        wireJson.decodeFromString<Document>(wire)
    } catch (_: SerializationException) {
        return GraphJsonResult.Failure(GraphJsonProblem.MalformedDocument)
    }
    if (document.version != VERSION) {
        return GraphJsonResult.Failure(GraphJsonProblem.UnsupportedVersion(document.version))
    }
    return when (val graph = Snapshot.of(document.elements.map { Element(it.id, it.refs) }, policy)) {
        is GraphResult.Success -> GraphJsonResult.Success(graph.value)
        is GraphResult.Failure -> GraphJsonResult.Failure(GraphJsonProblem.InvalidStructure(graph.problem))
    }
}