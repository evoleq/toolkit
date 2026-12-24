package evoleq.toolkit.serialization.graph

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class CEnvelope(val version: Int, val payload: CDocument)

private val cJson = Json { classDiscriminator = "kind" }
private const val C_VERSION = 1

internal fun encodeC(document: CDocument): String = cJson.encodeToString(CEnvelope(C_VERSION, document))

internal fun decodeC(wire: String, policy: CPolicy = { null }): Check<CSnapshot> {
    val envelope = try {
        cJson.decodeFromString<CEnvelope>(wire)
    } catch (_: IllegalArgumentException) {
        return Invalid(Problem.Format)
    }
    if (envelope.version != C_VERSION) return Invalid(Problem.Version)
    return checkC(envelope.payload, policy)
}

// Check the supplied join only. Completeness and freshness of saved views belong to the host.
internal fun CSnapshot.checkReferences(content: Content, views: List<Geometry>): Check<Unit> {
    val doc = document()
    val labels = doc.labels.mapTo(mutableSetOf()) { it.key }
    val live = buildSet {
        addAll(labels)
        doc.nodes.mapTo(this) { it.key }
        doc.arrows.mapTo(this) { it.key }
        doc.comments.mapTo(this) { it.key }
    }
    if (content.revision < 0) return Invalid(Problem.Format)
    val texts = mutableSetOf<Ref>()
    for (text in content.entries) {
        if (!texts.add(text.key)) return Invalid(Problem.Duplicate, text.key)
        if (text.key !in live || text.event?.isBlank() == true) return Invalid(Problem.Content, text.key)
    }
    val ids = mutableSetOf<String>()
    for (view in views) {
        if (view.id.isBlank()) return Invalid(Problem.Blank)
        if (!ids.add(view.id)) return Invalid(Problem.Duplicate)
        if (view.revision < 0) return Invalid(Problem.Format)
        val seen = mutableSetOf<Ref>()
        for (anchor in view.anchors) {
            if (!seen.add(anchor.key)) return Invalid(Problem.Duplicate, anchor.key)
            if (anchor.key !in labels || anchor.percent !in 0..100) return Invalid(Problem.Anchor, anchor.key)
        }
    }
    return Valid(Unit)
}
