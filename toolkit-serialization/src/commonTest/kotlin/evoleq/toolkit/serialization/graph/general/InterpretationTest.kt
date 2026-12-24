package evoleq.toolkit.serialization.graph.general

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

private val diagram = listOf(
    Element("parent"), Element("child"), Element("group"),
    Element("contains", listOf("parent", "child")),
    Element("membership", listOf("child", "group")),
    Element("route", listOf("child", "parent")),
    Element("comparison", listOf("route", "contains")),
    Element("label", listOf("route")),
    Element("note", listOf("label")),
    Element("reply", listOf("note")),
    Element("link", listOf("label", "parent"))
)
private val roles = mapOf(
    "parent" to Role.GRAPH, "child" to Role.GRAPH, "group" to Role.GROUP,
    "contains" to Role.CONTAINS, "membership" to Role.MEMBERSHIP,
    "route" to Role.ARROW, "comparison" to Role.ARROW, "link" to Role.ARROW,
    "label" to Role.LABEL, "note" to Role.COMMENT, "reply" to Role.COMMENT
)
private val diagramPolicy: Policy = { validateDiagram(it, roles) }

class InterpretationTest {
    @Test fun oneGraphIsBothEndpointAndContainerWhileMembershipHasItsOwnIdentity() {
        val snapshot = Snapshot.decode(Snapshot.of(diagram, diagramPolicy).encode(), diagramPolicy)
        assertEquals(listOf("child", "parent"), snapshot["route"])
        assertEquals(listOf("parent", "child"), snapshot["contains"])
        assertEquals(listOf("route", "contains"), snapshot["comparison"])
        assertEquals(listOf("child", "group"), snapshot["membership"])
        assertEquals(setOf("contains", "membership", "route"), snapshot.referringTo("child"))
        val ungrouped = snapshot.remove(setOf("membership"))
        assertNull(ungrouped["membership"])
        assertEquals(snapshot["contains"], ungrouped["contains"])
        assertEquals(snapshot["route"], ungrouped["route"])
    }

    @Test fun onlyContainmentMustBeAcyclic() {
        val ids = setOf("parent", "child", "contains", "route")
        val rows = diagram.filter { it.id in ids }
        val ordinary = roles.filterKeys { it in ids }
        val topology = Snapshot.of(rows) { validateDiagram(it, ordinary) }
        val cyclic = ordinary + ("route" to Role.CONTAINS)
        assertFailsWith<IllegalArgumentException> { Snapshot.of(rows) { validateDiagram(it, cyclic) } }
        assertFailsWith<IllegalArgumentException> {
            Snapshot.decode(topology.encode()) { validateDiagram(it, cyclic) }
        }
        assertEquals(rows, topology.elements())
    }

    @Test fun containmentRejectsASecondParentEvenWithoutACycle() {
        val rows = diagram + Element("other") + Element("second", listOf("other", "child"))
        val extended = roles + mapOf("other" to Role.GRAPH, "second" to Role.CONTAINS)
        assertEquals(listOf("other", "child"), Snapshot.of(rows)["second"])
        assertFailsWith<IllegalArgumentException> { Snapshot.of(rows) { validateDiagram(it, extended) } }
    }

    @Test fun labelHasOneArrowOwnerAndSupportsBothDirectRepliesAndIndependentLinks() {
        val snapshot = Snapshot.of(diagram, diagramPolicy)
        assertEquals(listOf("route"), snapshot["label"])
        assertEquals(listOf("label"), snapshot["note"])
        assertEquals(listOf("note"), snapshot["reply"])
        assertEquals(listOf("label", "parent"), snapshot["link"])
        assertEquals(setOf("note", "link"), snapshot.referringTo("label"))
        assertFailsWith<IllegalArgumentException> { snapshot.remove(setOf("label", "link")) }
        val detached = snapshot.remove(setOf("link"))
        assertEquals(listOf("label"), detached["note"])
        assertEquals(setOf("note"), detached.referringTo("label"))
        for (owners in listOf(listOf("child"), listOf("route", "link"), emptyList())) {
            val rows = diagram.map { if (it.id == "label") it.copy(refs = owners) else it }
            assertFailsWith<IllegalArgumentException> { Snapshot.of(rows, diagramPolicy) }
        }
    }

    @Test fun renamingAndMovingALabelUseIndependentDataKeyedByIdentity() {
        val snapshot = Snapshot.of(diagram, diagramPolicy)
        val before = snapshot.encode()
        val text = mapOf("label" to "Handoff", "note" to "Why?")
        val anchors = mapOf("desk" to mapOf("label" to 20), "archive" to mapOf("label" to 50))
        val id = snapshot["note"]!!.single()
        val renamed = text + (id to "Approval")
        val moved = anchors + ("desk" to (anchors.getValue("desk") + (id to 80)))
        assertEquals("Approval", renamed["label"])
        assertEquals(text["note"], renamed["note"])
        assertEquals(80, moved.getValue("desk")["label"])
        assertEquals(anchors["archive"], moved["archive"])
        assertEquals(before, snapshot.encode())
    }

    @Test fun pumpInspectionSelectsOneOfTwoParallelSupplies() {
        val rows = listOf(
            Element("pump"), Element("tank"),
            Element("p1", listOf("pump", "tank")), Element("p2", listOf("pump", "tank")),
            Element("inspect", listOf("p2"))
        )
        val types = mapOf("p1" to "supply", "p2" to "supply", "inspect" to "inspection")
        val snapshot = Snapshot.decode(Snapshot.of(rows).encode())
        val pipe = snapshot["inspect"]!!.single()
        assertEquals("supply", types[pipe])
        assertEquals(setOf("inspect"), snapshot.referringTo("p2"))
        assertEquals(emptySet(), snapshot.referringTo("p1"))
        assertFailsWith<IllegalArgumentException> { snapshot.remove(setOf("p2")) }
        val remaining = snapshot.remove(setOf("inspect", "p2"))
        assertEquals(listOf("pump", "tank"), remaining["p1"])
        assertNull(remaining["p2"])
    }
}
