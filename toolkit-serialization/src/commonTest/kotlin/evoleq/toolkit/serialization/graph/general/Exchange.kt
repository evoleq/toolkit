package evoleq.toolkit.serialization.graph.general

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val VERSION = 1

@Serializable
private data class Document(val version: Int, val elements: List<Row>)

@Serializable
private data class Row(val id: String, val refs: List<String>)

internal fun Snapshot.encode(): String =
    Json.encodeToString(Document(VERSION, elements().map { Row(it.id, it.refs) }))

internal fun Snapshot.Companion.decode(json: String, policy: Policy = {}): Snapshot {
    val document = Json.decodeFromString<Document>(json)
    require(document.version == VERSION) { "Unsupported version ${document.version}" }
    return of(document.elements.map { Element(it.id, it.refs) }, policy)
}
