package evoleq.toolkit.serialization.graph

import kotlin.test.*

private val here = GraphRef("main")
private val childGraph = GraphRef("child")
private val sameName = ElementRef(root("child"))
private val nested = CDocument(
    graphs = listOf("main", "child", "leaf"),
    contains = listOf(Contains("child", "leaf"), Contains("main", "child")),
    nodes = listOf(Node(root("child"), "point"), Node(Ref("child", "child"), "point"))
)
private val path = CArrow(root("path"), "path", here, childGraph)
private val caption = Label(root("caption"), path.key)
private val note = Comment(root("note"), "note", ElementRef(caption.key))
private val labelled = nested.copy(arrows = listOf(path), labels = listOf(caption), comments = listOf(note))

class CStructureTest {
    @Test fun everyAddressableKindWorksAtEitherEndAndAsADirectSubject() {
        val ends = listOf(here, childGraph, sameName, ElementRef(path.key), ElementRef(caption.key), ElementRef(note.key))
        val links = ends.mapIndexed { i, end -> CArrow(root("link$i"), "link", end, end) }
        val comments = ends.mapIndexed { i, end -> Comment(root("c$i"), "comment", end) }
        val doc = labelled.copy(arrows = links + path, comments = comments + note)
        val graph = decodeC(encodeC(doc)).valid()
        assertEquals(doc, graph.document())
        for ((i, end) in ends.withIndex()) {
            assertTrue(links[i].key in graph.outgoing("main", end))
            assertTrue(links[i].key in graph.incoming("main", end))
            assertTrue(comments[i].key in graph.incoming("main", end))
        }
        assertEquals(setOf(links[2].key, comments[2].key), graph.incoming("main", sameName))
        assertEquals(setOf(path.key, links[1].key, comments[1].key), graph.incoming("main", childGraph))
        graph.remove(listOf(note.key)).reject(Problem.Missing)
    }

    @Test fun aSeparateArrowCanBeDiscussedAndRemovedIndependentlyOfItsSourceComment() {
        val link = CArrow(root("link"), "alsoConcerns", ElementRef(note.key), childGraph)
        val reply = Comment(root("reply"), "review", ElementRef(link.key))
        val graph = checkC(labelled.copy(arrows = listOf(link, path), comments = listOf(reply, note))).valid()
        assertEquals(setOf(link.key), graph.outgoing("main", ElementRef(note.key)))
        assertEquals(setOf(reply.key), graph.incoming("main", ElementRef(link.key)))
        graph.remove(listOf(link.key)).reject(Problem.Missing)
        val kept = graph.remove(listOf(reply.key, link.key)).valid()
        assertEquals(listOf(note), kept.document().comments)
        assertEquals(setOf(note.key), kept.incoming("main", ElementRef(caption.key)))
    }

    @Test fun cyclesThroughCommentsAndArrowsTerminateWithoutCreatingContainment() {
        val direct = note.copy(subject = ElementRef(path.key))
        val back = path.copy(from = ElementRef(direct.key), to = ElementRef(path.key))
        val doc = nested.copy(arrows = listOf(back), comments = listOf(direct))
        val graph = decodeC(encodeC(doc)).valid()
        assertEquals(setOf<CTarget>(ElementRef(path.key), ElementRef(note.key)), graph.dependencies(note.key))
        graph.remove(listOf(path.key)).reject(Problem.Missing)
        assertEquals(nested.contains, graph.remove(listOf(path.key, note.key)).valid().document().contains)
    }

    @Test fun onlyLocalElementsAndSelfOrDirectChildGraphsResolve() {
        val inside = path.copy(key = Ref("child", "path"), from = childGraph, to = GraphRef("leaf"))
        val doc = nested.copy(arrows = listOf(path, inside))
        val graph = checkC(doc).valid()
        assertEquals(setOf(inside.key), graph.outgoing("child", childGraph))
        assertTrue(graph.incoming("child", childGraph).isEmpty())
        assertEquals(setOf(path.key), graph.incoming("main", childGraph))
        checkC(doc.copy(arrows = listOf(inside.copy(to = here)))).reject(Problem.Foreign)
        for (foreign in listOf(GraphRef("leaf"), ElementRef(Ref("child", "child")))) {
            checkC(doc.copy(arrows = listOf(path.copy(from = foreign)))).reject(Problem.Foreign)
            checkC(doc.copy(comments = listOf(note.copy(subject = foreign)))).reject(Problem.Foreign)
        }
        for (missing in listOf(GraphRef("absent"), ElementRef(root("absent")))) {
            checkC(doc.copy(arrows = listOf(path.copy(to = missing)))).reject(Problem.Missing)
            checkC(doc.copy(comments = listOf(note.copy(subject = missing)))).reject(Problem.Missing)
        }
    }

    @Test fun graphOwnershipFormsAForest() {
        fun extra(edge: Contains) = checkC(nested.copy(contains = nested.contains + edge))
        extra(Contains("main", "leaf")).reject(Problem.Parent)
        extra(Contains("leaf", "main")).reject(Problem.Cycle)
        extra(Contains("main", "gone")).reject(Problem.Missing)
        checkC(nested.copy(graphs = nested.graphs + "main")).reject(Problem.Duplicate)
        checkC(nested.copy(graphs = nested.graphs + " ")).reject(Problem.Blank)
    }

    @Test fun onlyAnArrowCanOwnALabelAndRemovingItsOwnerRequiresAClosedBatch() {
        val other = path.copy(key = root("other"))
        checkC(labelled.copy(arrows = listOf(path, other), labels = listOf(caption, caption.copy(owner = other.key))))
            .reject(Problem.Duplicate)
        checkC(labelled.copy(labels = listOf(caption.copy(owner = note.key)))).reject(Problem.Incompatible)
        checkC(labelled.copy(labels = listOf(caption.copy(owner = Ref("child", "child"))))).reject(Problem.Foreign)
        val graph = checkC(labelled).valid()
        graph.remove(listOf(path.key)).reject(Problem.Missing)
        graph.remove(listOf(path.key, caption.key)).reject(Problem.Missing)
        val removed = graph.remove(listOf(path.key, caption.key, note.key)).valid().document()
        assertEquals(nested.copy(retired = listOf(path.key, caption.key, note.key)), removed)
        decodeC(encodeC(removed.copy(arrows = listOf(path)))).reject(Problem.Duplicate)
        assertEquals(labelled, graph.document())
    }

    @Test fun membershipCreatesNeitherIncidenceNorGraphAncestry() {
        val group = Node(root("group"), "point", group = true)
        val member = Membership(root("member"), root("child"), group.key)
        val link = path.copy(from = ElementRef(group.key))
        val doc = nested.copy(nodes = nested.nodes + group, memberships = listOf(member), arrows = listOf(link))
        val graph = checkC(doc).valid()
        assertEquals(nested.contains, graph.document().contains)
        assertEquals(setOf(path.key), graph.outgoing("main", ElementRef(group.key)))
        assertTrue(graph.incoming("main", ElementRef(group.key)).isEmpty())
        assertTrue(graph.outgoing("main", sameName).isEmpty())
        graph.remove(listOf(group.key, link.key)).reject(Problem.Missing)
        graph.remove(listOf(group.key, link.key, member.key)).valid()
        checkC(doc.copy(memberships = listOf(member.copy(group = member.member)))).reject(Problem.Incompatible)
        checkC(doc.copy(comments = listOf(note.copy(subject = ElementRef(member.key))))).reject(Problem.Incompatible)
    }

    @Test fun exchangeValidatesBeforeIndexingAndSnapshotsOwnTheirInputs() {
        val records = labelled.comments.toMutableList()
        val graph = checkC(labelled.copy(comments = records)).valid()
        records.clear()
        assertEquals(labelled, graph.document())
        graph.remove(listOf(root("absent"))).reject(Problem.Missing)
        graph.remove(listOf(note.key, note.key)).reject(Problem.Duplicate)
        val wire = encodeC(labelled)
        assertTrue("\"version\":1" in wire)
        decodeC(wire.replace("\"version\":1", "\"version\":9")).reject(Problem.Version)
        decodeC("{").reject(Problem.Format)
        decodeC(encodeC(labelled.copy(comments = listOf(note.copy(key = path.key))))).reject(Problem.Duplicate)
        decodeC(encodeC(labelled.copy(comments = listOf(note.copy(key = root(" ")))))).reject(Problem.Blank)
        decodeC(encodeC(labelled.copy(labels = emptyList()))).reject(Problem.Missing)
        assertEquals(wire, encodeC(graph.document()))
    }
}
