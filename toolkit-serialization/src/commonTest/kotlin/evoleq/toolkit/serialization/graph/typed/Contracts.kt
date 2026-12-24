package evoleq.toolkit.serialization.graph.typed

import kotlinx.serialization.Serializable

@Serializable
internal data class Binding(
    val document: String, val revision: Int, val scope: String, val vocabulary: String, val version: Int?
)

@Serializable
internal data class Assignment(val id: String, val role: String)

@Serializable
internal data class Interpretation(
    val binding: Binding,
    val scopes: Map<String, String>,
    val assignments: List<Assignment>,
    val prefix: List<String>
)

internal data class Arrow(val id: String, val source: String, val target: String)
internal data class NoteOnLabel(val note: String, val label: String, val owner: Arrow)
internal data class ReplyOnLabel(val reply: String, val note: NoteOnLabel)
internal data class Supply(val id: String, val pump: String, val tank: String)
internal data class InspectedSupply(val inspection: String, val supply: Supply)

internal enum class Step {
    CONTEXT, REPLY, COMMENT, SUBJECT, OWNER, INSPECTION, SUPPLY, SOURCE, TARGET,
    ELEMENT, GROUP, PARENT, CHILD, UNIQUE_PARENT, FOREST
}

internal sealed interface Reading<out T>
internal data class Read<T>(val value: T) : Reading<T>
internal sealed class Rejected(val step: Step, val id: String) : Reading<Nothing>

internal data class WrongContext(val expected: Binding, val actual: Binding) :
    Rejected(Step.CONTEXT, expected.document)
internal data class UnavailableVocabulary(val actual: Binding, val expectedId: String, val expectedVersion: Int) :
    Rejected(Step.CONTEXT, actual.document)
internal data class ForeignScope(val at: Step, val key: String, val expected: String, val actual: String?) :
    Rejected(at, key)
internal data class MissingId(val at: Step, val key: String) : Rejected(at, key)
internal data class MissingRole(val at: Step, val key: String) : Rejected(at, key)
internal data class AmbiguousRole(val at: Step, val key: String, val count: Int) : Rejected(at, key)
internal data class UnknownRole(val at: Step, val key: String, val actual: String) : Rejected(at, key)
internal data class WrongRole(val at: Step, val key: String, val expected: String, val actual: String) :
    Rejected(at, key)
internal data class WrongArity(val at: Step, val key: String, val expected: Int, val actual: Int) :
    Rejected(at, key)
internal data class DuplicateParent(val child: String, val firstRecord: String, val secondRecord: String) :
    Rejected(Step.UNIQUE_PARENT, child)
internal data class Cycle(val repeated: String) : Rejected(Step.FOREST, repeated)

internal inline fun <T, R> Reading<T>.then(next: (T) -> Reading<R>): Reading<R> = when (this) {
    is Read -> next(value)
    is Rejected -> this
}

internal sealed interface Reader {
    fun readNoteOnLabel(c: Context, id: String): Reading<NoteOnLabel>
    fun readValidatedNote(c: Context, id: String): Reading<ValidatedNote> = ValidatedNote.read(this, c, id)
    fun readReply(c: Context, id: String): Reading<ReplyOnLabel>
    fun readInspectedSupply(c: Context, id: String): Reading<InspectedSupply>
}
