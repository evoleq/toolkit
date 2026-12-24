package evoleq.toolkit.serialization.graph

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// The wire inputs are lists, including retired identities. No keyed conversion
// can discard a duplicate before structural validation.
@Serializable
private data class Envelope<T>(val version: Int, val payload: T)

@Serializable
private data class Topology(val model: Model, val document: Document) {
    fun resolve(expected: Model, types: Vocabulary): Check<Snapshot> =
        if (model == expected) construct(model, types, document) else Invalid(Problem.Incompatible)
}

@Serializable
private data class SavedScene(
    val revision: Int,
    val topology: Topology,
    val content: Content,
    val views: List<Geometry>
)

private const val VERSION = 1
private val json = Json { classDiscriminator = "kind" }

private inline fun <reified T> write(value: T): String = json.encodeToString(Envelope(VERSION, value))

private inline fun <reified T> read(wire: String): Check<T> {
    val envelope = try {
        json.decodeFromString<Envelope<T>>(wire)
    } catch (_: IllegalArgumentException) {
        return Invalid(Problem.Format)
    }
    return if (envelope.version == VERSION) Valid(envelope.payload) else Invalid(Problem.Version)
}

internal fun encode(model: Model, document: Document) = write(Topology(model, document))

internal fun decode(model: Model, types: Vocabulary, json: String): Check<Snapshot> =
    read<Topology>(json).then { it.resolve(model, types) }

internal fun encodeContent(content: Content) = write(content)
internal fun encodeView(view: Geometry) = write(view)

internal fun encodeScene(scene: Scene) = write(SavedScene(
    scene.revision, Topology(scene.graph.model, scene.graph.document()), scene.content, scene.views
))

internal fun decodeScene(model: Model, types: Vocabulary, wire: String): Check<Scene> =
    read<SavedScene>(wire).then { saved ->
        saved.topology.resolve(model, types).then { graph ->
            Scene(saved.revision, graph, saved.content, saved.views).checked()
        }
    }

internal fun encodeRun(run: Run) = write(run)
internal fun decodeRun(wire: String): Check<Run> = read<Run>(wire).then { it.checked() }
