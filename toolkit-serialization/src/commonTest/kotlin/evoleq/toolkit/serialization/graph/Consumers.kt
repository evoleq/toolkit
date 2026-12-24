package evoleq.toolkit.serialization.graph

// The caller chooses a stable comment identity. B also needs a source node,
// whose derived local ID goes through the same collision checks as user IDs.
internal fun attachment(model: Model, key: Ref, type: String, target: Ref): List<Record> = when (model) {
    Model.A -> listOf(Annotation(key, type, target))
    Model.B -> {
        val note = Node(key.copy(id = "note/${key.id}"), "note")
        listOf(note, Arrow(key, type, note.key, target))
    }
}

private fun Model.noteTypes() = if (this == Model.B) setOf("note") else emptySet()
private fun Model.attachmentRule(type: String, target: String) =
    Rule(type, if (this == Model.B) "note" else null, target)

internal fun breedVocabulary(model: Model) = Vocabulary(
    nodes = setOf("owner", "worker") + model.noteTypes(),
    rules = setOf(
        Rule("approval", "owner", "worker"),
        model.attachmentRule("justification", "approval"),
        model.attachmentRule("review", "approval"),
        Rule("challenges", "review", "justification")
    )
)

internal fun pumpVocabulary(model: Model) = Vocabulary(
    nodes = setOf("pump", "tank") + model.noteTypes(),
    rules = setOf(
        Rule("supply", "pump", "tank"),
        Rule("return", "tank", "pump"),
        model.attachmentRule("inspection", "supply"),
        Rule("supersedes", "inspection", "inspection")
    )
)
