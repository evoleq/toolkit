package evoleq.toolkit.serialization.graph

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

@Serializable
internal data class Text(val key: Ref, val value: String, @Required val event: String? = null)
@Serializable
internal data class Content(val revision: Int, val entries: List<Text>)
@Serializable
internal data class Anchor(val key: Ref, val percent: Int)
@Serializable
internal data class Geometry(val id: String, val revision: Int, val anchors: List<Anchor>)
internal data class LabelHit(val key: Ref, val owner: Ref, val text: String, val percent: Int)
internal data class Inventory(
    val generation: Int,
    val topology: Int,
    val content: Int,
    val views: Map<String, Int>
)
internal data class Removal(val elements: List<Ref>, val texts: List<Ref>, val anchors: Map<String, List<Ref>>)
internal data class Scene(
    val revision: Int,
    val graph: Snapshot,
    val content: Content,
    val views: List<Geometry>
)

internal fun Scene.attach(records: List<Record>, text: Text): Check<Scene> {
    if (records.none { it.key == text.key }) return Invalid(Problem.Missing, text.key)
    return graph.edit(add = records).then { updated ->
        val entry = updated[text.key]
        if (entry !is Annotation && entry !is Arrow) return Invalid(Problem.Incompatible, text.key)
        copy(
            graph = updated,
            revision = revision + 1,
            content = Content(content.revision + 1, content.entries + text)
        ).checked()
    }
}

private fun Scene.label(key: Ref): Check<Label> = when (val record = graph[key]) {
    null -> Invalid(Problem.Missing, key)
    is Label -> Valid(record)
    else -> Invalid(Problem.Incompatible, key)
}

internal fun Scene.rename(key: Ref, text: String): Check<Scene> = label(key).then {
    if (content.entries.none { it.key == key }) return Invalid(Problem.Missing, key)
    val entries = content.entries.map { if (it.key == key) it.copy(value = text) else it }
    copy(content = Content(content.revision + 1, entries)).checked()
}

internal fun Scene.project(view: String, key: Ref): Check<LabelHit> = label(key).then { label ->
    val layout = views.singleOrNull { it.id == view } ?: return Invalid(Problem.Missing)
    val anchor = layout.anchors.singleOrNull { it.key == key } ?: return Invalid(Problem.Missing, key)
    val text = content.entries.singleOrNull { it.key == key } ?: return Invalid(Problem.Missing, key)
    Valid(LabelHit(key, label.owner, text.value, anchor.percent))
}

internal fun Scene.move(view: String, key: Ref, percent: Int): Check<Scene> = label(key).then {
    val layout = views.singleOrNull { it.id == view } ?: return Invalid(Problem.Missing)
    if (layout.anchors.none { it.key == key }) return Invalid(Problem.Missing, key)
    val anchors = layout.anchors.map { if (it.key == key) it.copy(percent = percent) else it }
    val moved = layout.copy(revision = layout.revision + 1, anchors = anchors)
    copy(views = views.map { if (it.id == view) moved else it }).checked()
}

// The host supplies the complete saved manifest and its current generation.
// No open-window filter and no implicit removal of surviving references.
internal fun Scene.delete(saved: Inventory, generation: Int, removal: Removal): Check<Scene> {
    if (generation < 0 || generation != saved.generation || revision != saved.topology ||
        content.revision != saved.content || views.size != saved.views.size ||
        views.map { it.id }.toSet() != saved.views.keys ||
        views.any { saved.views[it.id] != it.revision }
    ) return Invalid(Problem.Inventory)

    return checked().then { current ->
        current.graph.edit(remove = removal.elements).then { updated ->
            current.removeReferences(removal).then { remaining ->
                remaining.copy(graph = updated, revision = revision + 1).checked()
            }
        }
    }
}

private fun Scene.removeReferences(removal: Removal): Check<Scene> {
    val removed = removal.elements.toSet()
    val texts = removal.texts.toSet()
    if (texts.size != removal.texts.size) return Invalid(Problem.Duplicate)
    if (!removed.containsAll(texts)) return Invalid(Problem.Content)
    val kept = content.entries.filterNot { it.key in texts }
    if (kept.size + texts.size != content.entries.size) return Invalid(Problem.Missing)
    val next = if (texts.isEmpty()) content else Content(content.revision + 1, kept)

    if (!views.map { it.id }.toSet().containsAll(removal.anchors.keys)) return Invalid(Problem.Missing)
    val layouts = views.map { view ->
        val requested = removal.anchors[view.id].orEmpty()
        if (requested.isEmpty()) return@map view
        val keys = requested.toSet()
        if (keys.size != requested.size) return Invalid(Problem.Duplicate)
        if (!removed.containsAll(keys)) return Invalid(Problem.Anchor)
        val anchors = view.anchors.filterNot { it.key in keys }
        if (anchors.size + keys.size != view.anchors.size) return Invalid(Problem.Missing)
        view.copy(revision = view.revision + 1, anchors = anchors)
    }
    return Valid(copy(content = next, views = layouts))
}

internal fun Scene.checked(): Check<Scene> {
    if (revision < 0 || content.revision < 0) return Invalid(Problem.Format)
    val texts = mutableSetOf<Ref>()
    for (text in content.entries) {
        if (!texts.add(text.key)) return Invalid(Problem.Duplicate, text.key)
        if (graph[text.key] == null || text.event?.isBlank() == true) return Invalid(Problem.Content, text.key)
    }
    val ids = mutableSetOf<String>()
    for (view in views) {
        if (view.id.isBlank()) return Invalid(Problem.Blank)
        if (view.revision < 0) return Invalid(Problem.Format)
        if (!ids.add(view.id)) return Invalid(Problem.Duplicate)
        val labels = mutableSetOf<Ref>()
        for (anchor in view.anchors) {
            if (!labels.add(anchor.key)) return Invalid(Problem.Duplicate, anchor.key)
            if (graph[anchor.key] !is Label || anchor.percent !in 0..100) return Invalid(Problem.Anchor, anchor.key)
        }
    }
    return Valid(copy(
        content = content.copy(entries = content.entries.toList()),
        views = views.map { it.copy(anchors = it.anchors.toList()) }
    ))
}
