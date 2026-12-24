package evoleq.toolkit.serialization.graph

import kotlin.test.*

private fun local(id: String) = ElementRef(root(id))
private val primaryLabel = root("primary")
private val firstNote = root("first")
private val laterNote = root("later")
private val comparison = root("relation")

internal data class ExampleC(
    val base: CDocument, val firstType: String, val laterType: String, val relation: String,
    val occurrence: String?, val vocabulary: Vocabulary
)

internal val breedC = ExampleC(
    CDocument(
        graphs = listOf("main"),
        nodes = listOf(Node(root("human"), "owner"), Node(root("implementor"), "worker")),
        arrows = listOf(CArrow(root("approval"), "approval", local("human"), local("implementor")))
    ), "justification", "review", "challenges", "m-repeat", breedVocabulary(Model.A)
)
internal val pumpC = ExampleC(
    CDocument(
        graphs = listOf("main"),
        nodes = listOf(Node(root("pump"), "pump"), Node(root("reservoir"), "tank")),
        arrows = listOf(
            CArrow(root("supply1"), "supply", local("pump"), local("reservoir")),
            CArrow(root("supply2"), "supply", local("pump"), local("reservoir")),
            CArrow(root("return"), "return", local("reservoir"), local("pump"))
        )
    ), "inspection", "inspection", "supersedes", null, pumpVocabulary(Model.A)
)

class CComparisonTest {
    @Test fun reviewChallengesOneJustification() = compare(breedC)
    @Test fun laterInspectionSupersedesOneInspection() = compare(pumpC)

    private fun compare(example: ExampleC) {
        val edge = example.base.arrows.first()
        val subject = ElementRef(edge.key)
        val first = Comment(firstNote, example.firstType, subject)
        val later = Comment(laterNote, example.laterType, subject)
        val relation = CArrow(comparison, example.relation, ElementRef(laterNote), ElementRef(firstNote))
        val attached = example.base.copy(
            labels = listOf(Label(primaryLabel, edge.key), Label(root("secondary"), edge.key)),
            comments = listOf(first)
        )
        val policy = cRules(example.vocabulary)
        val single = checkC(attached, policy).valid()
        assertEquals(example.base.nodes, single.document().nodes)
        assertEquals(example.base.arrows, single.document().arrows)
        assertEquals(setOf(firstNote), single.incoming("main", subject))
        for (other in attached.arrows.drop(1)) assertTrue(single.incoming("main", ElementRef(other.key)).isEmpty())

        val linked = attached.copy(arrows = listOf(relation) + attached.arrows, comments = listOf(first, later))
        val wire = encodeC(checkC(linked, policy).valid().document())
        val graph = decodeC(wire, policy).valid()
        assertEquals(linked, graph.document())
        assertEquals(wire, encodeC(graph.document()))
        assertEquals(setOf(firstNote, laterNote), graph.incoming("main", subject))
        assertEquals(setOf(comparison), graph.incoming("main", ElementRef(firstNote)))
        assertEquals(setOf(comparison), graph.outgoing("main", ElementRef(laterNote)))
        assertTrue(graph.outgoing("main", ElementRef(firstNote)).isEmpty())
        assertTrue(graph.incoming("main", ElementRef(laterNote)).isEmpty())
        assertTrue(subject in graph.dependencies(comparison))
        graph.remove(listOf(firstNote)).reject(Problem.Missing)
        val kept = graph.remove(listOf(firstNote, comparison)).valid()
        assertEquals(listOf(later), kept.document().comments)
        assertEquals(attached.arrows, kept.document().arrows)
        assertEquals(linked, graph.document())

        val wrongTarget = linked.copy(arrows = listOf(relation.copy(to = subject)) + attached.arrows)
        checkC(wrongTarget).valid()
        decodeC(encodeC(wrongTarget), policy).reject(Problem.Incompatible)
        checkC(attached.copy(comments = listOf(first.copy(type = "unknown"))), policy).reject(Problem.UnknownType)
        checkC(attached.copy(arrows = listOf(edge.copy(from = edge.to, to = edge.from))), policy)
            .reject(Problem.Incompatible)
    }

    @Test fun changingTextAndOneAnchorPreservesCommentAndLabelIdentity() {
        for (example in listOf(breedC, pumpC)) {
            val edge = example.base.arrows.first()
            val label = Label(primaryLabel, edge.key)
            val direct = Comment(firstNote, example.firstType, ElementRef(edge.key))
            val onLabel = Comment(laterNote, "note", ElementRef(primaryLabel))
            val doc = example.base.copy(labels = listOf(label), comments = listOf(direct, onLabel))
            val graph = checkC(doc).valid()
            val before = encodeC(graph.document())
            val evidence = Text(firstNote, "Observed", example.occurrence)
            val original = Content(5, listOf(evidence, Text(primaryLabel, "Transfer"), Text(laterNote, "Why?")))
            val desk = Geometry("desk", 3, listOf(Anchor(primaryLabel, 25)))
            val archive = Geometry("archive", 7, listOf(Anchor(primaryLabel, 65)))
            val renamed = Content(6, original.entries.map {
                when (it.key) {
                    primaryLabel -> it.copy(value = "Accepted")
                    laterNote -> it.copy(value = "Why accept?")
                    else -> it
                }
            })
            val moved = desk.copy(revision = 4, anchors = listOf(Anchor(primaryLabel, 80)))
            graph.checkReferences(original, listOf(desk, archive)).valid()
            graph.checkReferences(renamed, listOf(moved, archive)).valid()
            assertEquals(evidence, renamed.entries.single { it.key == direct.key })
            assertEquals(onLabel, graph.document().comments.single { it.key == laterNote })
            assertEquals(setOf(laterNote), graph.incoming("main", ElementRef(primaryLabel)))
            assertEquals(label, graph.document().labels.single())
            assertEquals(before, encodeC(graph.document()))
            graph.remove(listOf(primaryLabel)).reject(Problem.Missing)
            val removed = graph.remove(listOf(primaryLabel, laterNote)).valid()
            removed.checkReferences(renamed, emptyList()).reject(Problem.Content)
            val remaining = Content(7, listOf(evidence))
            removed.checkReferences(remaining, listOf(archive)).reject(Problem.Anchor)
            removed.checkReferences(remaining, emptyList()).valid()
        }
    }

    @Test fun topologyProbeHasExactlyOneArrowAnd256DirectComments() {
        for ((pump, example) in listOf(false to breedC, true to pumpC)) {
            val wire = cProbeJson(pump)
            val edge = example.base.arrows.first()
            val comments = (1..256).map { Comment(root("a$it"), example.firstType, ElementRef(edge.key)) }
            val doc = decodeC(wire, cRules(example.vocabulary)).valid().document()
            assertEquals(example.base.copy(arrows = listOf(edge), comments = comments), doc)
            assertEquals(wire, encodeC(doc))
        }
    }
}
