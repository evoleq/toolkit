package evoleq.toolkit.serialization.graph

// The two fixture vocabularies name nodes, arrows and comments only.
// A null rule source means a direct comment. A missing endpoint type never matches it.
internal fun cRules(vocabulary: Vocabulary): CPolicy {
    val nodes = vocabulary.nodes.toSet()
    val rules = vocabulary.rules.toSet()
    val relations = rules.mapTo(mutableSetOf()) { it.type }
    return fun(doc: CDocument): Invalid? {
        val types = mutableMapOf<Ref, String>()
        for (node in doc.nodes) {
            if (node.type !in nodes) return Invalid(Problem.UnknownType, node.key)
            types[node.key] = node.type
        }
        for (arrow in doc.arrows) types[arrow.key] = arrow.type
        for (comment in doc.comments) types[comment.key] = comment.type
        fun typeOf(ref: CTarget) = (ref as? ElementRef)?.let { types[it.key] }
        fun check(key: Ref, type: String, from: CTarget?, to: CTarget): Invalid? {
            if (type !in relations) return Invalid(Problem.UnknownType, key)
            val source = from?.let { typeOf(it) ?: return Invalid(Problem.Incompatible, key) }
            val target = typeOf(to) ?: return Invalid(Problem.Incompatible, key)
            return if (Rule(type, source, target) in rules) null else Invalid(Problem.Incompatible, key)
        }
        for (a in doc.arrows) check(a.key, a.type, a.from, a.to)?.let { return it }
        for (c in doc.comments) check(c.key, c.type, null, c.subject)?.let { return it }
        return null
    }
}

private fun probe(example: ExampleC, nodes: List<Node>, edge: CArrow): String {
    val subject = ElementRef(edge.key)
    val doc = example.base.copy(
        nodes = nodes, arrows = listOf(edge),
        comments = (1..256).map { Comment(root("a$it"), example.firstType, subject) }
    )
    return encodeC(checkC(doc, cRules(example.vocabulary)).valid().document())
}

// Preserve the red test's descriptive fixture IDs.
internal fun cProbeJson(pump: Boolean): String {
    val example = if (pump) pumpC else breedC
    return probe(example, example.base.nodes, example.base.arrows.first())
}

// Match the operator's earlier A/B size probe exactly.
internal fun cMatchedProbeJson(pump: Boolean): String {
    val example = if (pump) pumpC else breedC
    val (source, destination) = example.base.nodes
    val from = source.copy(key = root("from"))
    val to = destination.copy(key = root("to"))
    val edge = example.base.arrows.first().copy(key = root("edge"), from = ElementRef(from.key), to = ElementRef(to.key))
    return probe(example, listOf(from, to), edge)
}
