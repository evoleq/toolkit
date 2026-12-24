package evoleq.toolkit.serialization.graph

import kotlin.test.*

private data class Example(
    val source: Node,
    val destination: Node,
    val edge: Arrow,
    val other: List<Arrow>,
    val first: String,
    val later: String,
    val relation: String,
    val occurrence: String?
)

private val approval = Example(
    Node(root("human"), "owner"), Node(root("implementor"), "worker"),
    Arrow(root("approval"), "approval", root("human"), root("implementor")),
    emptyList(), "justification", "review", "challenges", "m-repeat"
)
private val supply = Example(
    Node(root("pump"), "pump"), Node(root("reservoir"), "tank"),
    Arrow(root("supply1"), "supply", root("pump"), root("reservoir")),
    listOf(
        Arrow(root("supply2"), "supply", root("pump"), root("reservoir")),
        Arrow(root("return"), "return", root("reservoir"), root("pump"))
    ), "inspection", "inspection", "supersedes", null
)

private val primary = root("primary")
private val secondary = root("secondary")
private val first = root("first")
private val later = root("later")
private val relation = root("relation")
private val opened = Geometry("desk", 3, listOf(Anchor(primary, 25)))
private val closed = Geometry("archive", 7, listOf(Anchor(primary, 65)))
private val views = listOf(opened, closed)

private class Case(val model: Model, val example: Example) {
    val edge = example.edge
    val types = when (example) {
        approval -> breedVocabulary(model)
        else -> pumpVocabulary(model)
    }
    val base = Document(
        listOf("main", "child"), listOf(Contains("main", "child")),
        listOf(edge, example.source, example.destination, Label(primary, edge.key), Label(secondary, edge.key),
            example.source.copy(key = Ref("child", example.source.key.id))) + example.other
    )
    val graph = construct(model, types, base).valid()
    val content = Content(5, listOf(
        Text(primary, "Transfer"), Text(secondary, "Keep"), Text(example.source.key, "Caption")
    ))
    val attached = attachment(model, first, example.first, edge.key)
    val next = attachment(model, later, example.later, edge.key)
    val between = when (model) {
        Model.A -> Dependency(relation, example.relation, later, first)
        Model.B -> Arrow(relation, example.relation, later, first)
    }
    val saved = Inventory(12, 2, content.revision, mapOf("desk" to 3, "archive" to 7))
    val scene = Scene(2, graph, content, views)
}

private fun compare(check: Case.() -> Unit) {
    for (model in Model.entries) for (example in listOf(approval, supply)) {
        Case(model, example).check()
    }
}

class ComparisonTest {
    @Test fun breedAnnotation() = Case(Model.A, approval).attachRenameMoveAttemptDeletionAndReload()
    @Test fun breedArrow() = Case(Model.B, approval).attachRenameMoveAttemptDeletionAndReload()
    @Test fun pumpAnnotation() = Case(Model.A, supply).attachRenameMoveAttemptDeletionAndReload()
    @Test fun pumpArrow() = Case(Model.B, supply).attachRenameMoveAttemptDeletionAndReload()

    private fun Case.attachRenameMoveAttemptDeletionAndReload() {
        val annotated = scene.attach(attached, Text(first, "Observed", example.occurrence)).valid()
        val topology = encode(model, annotated.graph.document())
        val originalViews = views.map { encodeView(it) }
        assertEquals(3, annotated.revision)
        assertEquals(6, annotated.content.revision)
        assertEquals(setOf(first), annotated.graph.incoming(edge.key))
        assertEquals(example.occurrence, annotated.content.entries.single { it.key == first }.event)
        when (model) {
            Model.A -> assertEquals(Annotation(first, example.first, edge.key), annotated.graph[first])
            Model.B -> {
                val arrow = assertIs<Arrow>(annotated.graph[first])
                assertIs<Node>(annotated.graph[arrow.from])
                assertEquals(edge.key, arrow.to)
                assertEquals(example.first, arrow.type)
            }
        }
        val renamed = annotated.rename(primary, "Accepted").valid()
        assertEquals(topology, encode(model, renamed.graph.document()))
        assertEquals(originalViews, renamed.views.map { encodeView(it) })
        assertEquals(annotated.content.revision + 1, renamed.content.revision)
        assertEquals(annotated.content.entries.filter { it.key != primary },
            renamed.content.entries.filter { it.key != primary })
        val moved = renamed.move("desk", primary, 80).valid()
        assertEquals(encodeContent(renamed.content), encodeContent(moved.content))
        assertEquals(topology, encode(model, moved.graph.document()))
        assertEquals(originalViews.last(), encodeView(moved.views.last()))
        assertEquals(opened.copy(revision = 4, anchors = listOf(Anchor(primary, 80))), moved.views.first())
        assertEquals(renamed.revision, moved.revision)
        assertEquals(annotated.move("desk", primary, 80).valid().rename(primary, "Accepted").valid(), moved)
        assertEquals(LabelHit(primary, edge.key, "Accepted", 80), moved.project("desk", primary).valid())
        assertEquals(LabelHit(primary, edge.key, "Accepted", 65), moved.project("archive", primary).valid())
        moved.move("desk", Ref("child", primary.id), 40).reject(Problem.Missing)
        moved.move("missing", primary, 40).reject(Problem.Missing)
        moved.rename(example.source.key, "Not a label").reject(Problem.Incompatible)
        moved.graph.edit(remove = listOf(primary, secondary, edge.key)).reject(Problem.Missing)
        val wire = encodeScene(moved)
        val reloaded = decodeScene(model, types, wire).valid()
        assertEquals(wire, encodeScene(reloaded))
        assertEquals(moved.project("desk", primary), reloaded.project("desk", primary))
        assertEquals(moved.content, reloaded.content)
        assertEquals(moved.views, reloaded.views)
        assertEquals(moved.graph.document(), reloaded.graph.document())
        assertEquals(base, graph.document())
    }

    @Test fun independentDirectedRelationshipBetweenRelationships() = compare {
        val linked = graph.edit(add = listOf(between) + next + attached).valid()
        assertEquals(between, linked[relation])
        assertEquals(setOf(first, later), linked.incoming(edge.key))
        assertEquals(setOf(relation), linked.incoming(first))
        assertEquals(setOf(relation), linked.outgoing(later))
        assertTrue(linked.outgoing(first).isEmpty())
        assertTrue(linked.incoming(later).isEmpty())
        assertTrue(edge.key in linked.dependencies(relation))
        val reloaded = decode(model, types, encode(model, linked.document())).valid()
        assertEquals(linked.document(), reloaded.document())
        reloaded.edit(remove = listOf(first)).reject(Problem.Missing)
        val remaining = reloaded.edit(remove = listOf(relation, first)).valid()
        assertEquals(setOf(later), remaining.incoming(edge.key))
        assertEquals(edge, remaining[edge.key])
        assertEquals(setOf(first, later), reloaded.incoming(edge.key))
        graph.edit(add = listOf(between) + next).reject(Problem.Missing)
        val invalid = when (model) {
            Model.A -> Dependency(relation, example.relation, later, edge.key)
            Model.B -> Arrow(relation, example.relation, later, edge.key)
        }
        graph.edit(add = next + invalid).reject(Problem.Incompatible)
        if (model == Model.A) {
            graph.edit(add = attached + Arrow(relation, example.relation, first, first))
                .reject(Problem.Incompatible)
        } else {
            graph.edit(add = listOf(Annotation(first, example.first, edge.key))).reject(Problem.Incompatible)
        }
    }

    @Test fun closedViewStillBlocksAnOtherwiseCompleteRemoval() = compare {
        val before = encodeScene(scene)
        val removal = Removal(
            elements = listOf(edge.key, primary, secondary),
            texts = listOf(primary, secondary),
            anchors = mapOf("desk" to listOf(primary), "archive" to listOf(primary))
        )
        graph.edit(remove = removal.elements).valid()
        scene.delete(saved, 12, removal.copy(anchors = mapOf("desk" to listOf(primary))))
            .reject(Problem.Anchor)
        scene.delete(saved, 12, removal.copy(texts = listOf(primary))).reject(Problem.Content)
        scene.delete(saved, 11, removal).reject(Problem.Inventory)
        scene.delete(saved.copy(views = mapOf("desk" to 3)), 12, removal).reject(Problem.Inventory)
        scene.copy(views = listOf(opened)).delete(saved, 12, removal).reject(Problem.Inventory)
        scene.copy(views = listOf(opened, closed.copy(revision = 8)))
            .delete(saved, 12, removal).reject(Problem.Inventory)
        scene.rename(primary, "Stale").valid().delete(saved, 12, removal).reject(Problem.Inventory)
        scene.delete(saved.copy(topology = 1), 12, removal).reject(Problem.Inventory)
        assertEquals(before, encodeScene(scene))
        val after = scene.delete(saved, 12, removal).valid()
        assertTrue(after.views.all { it.anchors.isEmpty() })
        assertEquals(listOf(Text(example.source.key, "Caption")), after.content.entries)
        assertNull(after.graph[edge.key])
        for (other in example.other) assertEquals(other, after.graph[other.key])
        after.move("desk", primary, 10).reject(Problem.Missing)
        after.rename(primary, "Gone").reject(Problem.Missing)
        assertEquals(before, encodeScene(scene))
    }

    @Test fun exchangeRejectsDamagedOrIncompatibleDocumentsBeforeInstallation() = compare {
        val baseline = encodeScene(scene)
        val valid = encode(model, base)
        assertTrue("\"version\":1" in valid)
        decode(model, types, valid.replace("\"version\":1", "\"version\":9")).reject(Problem.Version)
        decode(model, types, valid.replace("\"version\":1,", "")).reject(Problem.Format)
        decode(model, types, "{").reject(Problem.Format)
        decode(model, types, encode(model, base.copy(records = base.records + edge))).reject(Problem.Duplicate)
        decode(model, types, encode(model, base.copy(records = base.records - edge))).reject(Problem.Missing)
        val foreign = edge.copy(to = Ref("child", example.source.key.id))
        decode(model, types, encode(model, base.copy(records = base.records - edge + foreign)))
            .reject(Problem.Foreign)
        decode(Model.entries.single { it != model }, types, valid).reject(Problem.Incompatible)
        val orphan = Anchor(root("gone"), 30)
        val badView = closed.copy(anchors = listOf(orphan))
        decodeScene(model, types, encodeScene(scene.copy(views = listOf(opened, badView)))).reject(Problem.Anchor)
        decodeScene(model, types, encodeScene(scene.copy(views = listOf(opened, opened)))).reject(Problem.Duplicate)
        val badText = content.copy(entries = content.entries + Text(root("gone"), "Lost"))
        decodeScene(model, types, encodeScene(scene.copy(content = badText))).reject(Problem.Content)
        val conflict = content.copy(entries = content.entries + Text(primary, "Conflict"))
        decodeScene(model, types, encodeScene(scene.copy(content = conflict))).reject(Problem.Duplicate)
        val duplicate = opened.copy(anchors = opened.anchors + Anchor(primary, 40))
        decodeScene(model, types, encodeScene(scene.copy(views = listOf(duplicate)))).reject(Problem.Duplicate)
        assertEquals(baseline, encodeScene(scene))
    }

    @Test fun parallelPipesKeepDirectionAndEquipmentPolicyStaysInTheAdapter() {
        for (model in Model.entries) with(Case(model, supply)) {
            val inspected = graph.edit(add = attached).valid()
            assertEquals(setOf(edge.key, root("supply2")), inspected.outgoing(supply.source.key))
            assertEquals(setOf(root("return")), inspected.incoming(supply.source.key))
            assertEquals(setOf(first), inspected.incoming(edge.key))
            assertTrue(inspected.incoming(root("supply2")).isEmpty())
            assertTrue(inspected.incoming(root("return")).isEmpty())
            inspected.edit(replace = listOf(edge.copy(from = edge.to, to = edge.from)))
                .reject(Problem.Incompatible)
        }
    }
}
