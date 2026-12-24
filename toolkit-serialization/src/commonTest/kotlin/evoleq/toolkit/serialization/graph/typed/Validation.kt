package evoleq.toolkit.serialization.graph.typed

internal fun validateDiagram(c: Context): Reading<ValidatedDiagram> = ValidatedDiagram.validate(c)

@ConsistentCopyVisibility
internal data class ValidatedDiagram private constructor(val binding: Binding) {
    companion object {
        fun validate(c: Context): Reading<ValidatedDiagram> {
            c.contextProblem("diagram")?.let { return it }
            val records = mutableListOf<Containment>()
            for (id in c.snapshot.elements().map { it.id }.sorted()) {
                when (val result = c.rowWithReferences(id, Step.ELEMENT)) {
                    is Rejected -> return result
                    is Read -> if (result.value.kind == Kind.CONTAINS) {
                        val (parent, child) = result.value.refs
                        records.add(Containment(id, parent, child))
                    }
                }
            }
            return forestProblem(records) ?: Read(ValidatedDiagram(c.binding))
        }
    }
}

private data class Containment(val id: String, val parent: String, val child: String)

private fun forestProblem(records: List<Containment>): Rejected? {
    val byChild = mutableMapOf<String, Containment>()
    for (record in records) {
        val first = byChild[record.child]
        if (first != null) return DuplicateParent(record.child, first.id, record.id)
        byChild[record.child] = record
    }

    val checked = mutableSetOf<String>()
    for (child in byChild.keys.sorted()) {
        if (child in checked) continue
        val path = mutableSetOf<String>()
        var current = child
        while (current !in checked) {
            if (!path.add(current)) return Cycle(current)
            current = byChild[current]?.parent ?: break
        }
        checked.addAll(path)
    }
    return null
}

@ConsistentCopyVisibility
internal data class ValidatedNote private constructor(val note: NoteOnLabel, val diagram: ValidatedDiagram) {
    companion object {
        fun read(reader: Reader, c: Context, id: String): Reading<ValidatedNote> =
            when (val local = reader.readNoteOnLabel(c, id)) {
                is Rejected -> local
                is Read -> when (val global = validateDiagram(c)) {
                    is Rejected -> global
                    is Read -> Read(ValidatedNote(local.value, global.value))
                }
            }
    }
}
