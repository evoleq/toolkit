package evoleq.toolkit.serialization.graph.typed

import evoleq.toolkit.serialization.graph.general.Element
import evoleq.toolkit.serialization.graph.general.Role
import evoleq.toolkit.serialization.graph.general.Snapshot
import evoleq.toolkit.serialization.graph.general.validateDiagram as validateExistingDiagram
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val cycle = listOf(
    Element("x"), Element("y"), Element("xy", listOf("x", "y")), Element("yx", listOf("y", "x"))
)
private val cyclicRoles = roles + mapOf("x" to "GRAPH", "y" to "GRAPH", "xy" to "CONTAINS", "yx" to "CONTAINS")

class DiagramTest {
    @Test fun existingDiagramPolicyRejectsTheCycleAtConstruction() {
        val input = rows + cycle
        val types = cyclicRoles.mapValues { Role.valueOf(it.value) }
        assertEquals(input, Snapshot.of(input).elements())
        assertFailsWith<IllegalArgumentException> {
            Snapshot.of(input) { validateExistingDiagram(it, types) }
        }
    }

    @Test fun unrelatedCycleIsVisibleOnlyWhenValidationIsRequested() {
        for (input in listOf(rows + cycle, (rows + cycle).reversed())) {
            val c = fixture(input, cyclicRoles)
            val bad = Cycle("x")
            assertEquals(bad, validateDiagram(c))
            for (reader in listOf(Direct, Composed)) {
                assertEquals(expectedNote, reader.readNoteOnLabel(c, "note").observed())
                assertEquals(bad, reader.readValidatedNote(c, "note"))
                val bothBad = fixture(input, cyclicRoles + ("route" to "CONTAINS"))
                assertEquals(
                    WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS"),
                    reader.readValidatedNote(bothBad, "note")
                )
            }
        }
    }

    @Test fun combinedPreservesLocalFailureEvenWhenGlobalFailsEarlierInIdOrder() {
        val c = fixture(rows + Element("A"), roles + ("route" to "CONTAINS"))
        assertEquals(MissingRole(Step.ELEMENT, "A"), validateDiagram(c))
        for (reader in listOf(Direct, Composed)) {
            assertEquals(WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS"), reader.readValidatedNote(c, "note"))
        }
    }

    @Test fun individualRulesThenDuplicateRecordsThenCycles() {
        for (parent in listOf("x", "parent")) {
            val input = rows + cycle + Element("second", listOf(parent, "y"))
            val types = cyclicRoles + ("second" to "CONTAINS")
            for (order in listOf(input, input.reversed())) {
                val c = fixture(order, types)
                assertEquals(DuplicateParent("y", "second", "xy"), validateDiagram(c))
                val competing = fixture(order + Element("a") + Element("Z"), types)
                assertEquals(MissingRole(Step.ELEMENT, "Z"), validateDiagram(competing))
                for (reader in listOf(Direct, Composed)) {
                    assertEquals(expectedNote, reader.readNoteOnLabel(competing, "note").observed())
                }
                assertEquals(DuplicateParent("y", "second", "xy"), validateDiagram(c))
            }
        }
    }

    @Test fun firstSortedChildWalkReportsItsFirstRepeatEvenWithAnotherCycle() {
        // a -> y -> x -> y, while b -> b would fail immediately.
        val input = cycle + listOf(
            Element("a"), Element("b"), Element("tail", listOf("y", "a")), Element("loop", listOf("b", "b"))
        )
        val types = cyclicRoles + mapOf("a" to "GRAPH", "b" to "GRAPH", "tail" to "CONTAINS", "loop" to "CONTAINS")
        for (order in listOf(input, input.reversed())) {
            assertEquals(Cycle("y"), validateDiagram(fixture(order, types)))
        }
    }

    @Test fun membershipIsIndependentAndArrowEndpointsRemainUnrestricted() {
        val input = rows + listOf(
            Element("group"), Element("member", listOf("child", "group")),
            Element("contains", listOf("parent", "child")), Element("link", listOf("label", "parent")),
            Element("compare", listOf("route", "contains")), Element("loop", listOf("loop", "loop"))
        )
        val types = roles + mapOf(
            "group" to "GROUP", "member" to "MEMBERSHIP", "contains" to "CONTAINS",
            "link" to "ARROW", "compare" to "ARROW", "loop" to "ARROW"
        )
        for (order in listOf(input, input.reversed(), input.filter { it.id != "member" })) {
            assertEquals(diagram, validateDiagram(fixture(order, types)).observed().binding)
        }
        val higher = fixture(input.withRefs("route", "label", "compare"), types)
        for (reader in listOf(Direct, Composed)) {
            val local = reader.readValidatedNote(higher, "note").observed()
            assertEquals(Arrow("route", "label", "compare"), local.note.owner)
        }
        val invalid = fixture(input.withRefs("member", "child", "parent"), types)
        assertEquals(WrongRole(Step.GROUP, "parent", "GROUP", "GRAPH"), validateDiagram(invalid))
        val endpoints = fixture(input.withRefs("contains", "label", "route"), types)
        assertEquals(WrongRole(Step.PARENT, "label", "GRAPH", "LABEL"), validateDiagram(endpoints))
        val child = fixture(input.withRefs("contains", "parent", "group"), types)
        assertEquals(WrongRole(Step.CHILD, "group", "GRAPH", "GROUP"), validateDiagram(child))
    }
}
