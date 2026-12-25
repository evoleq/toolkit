package evoleq.toolkit.serialization.graph.typed

import evoleq.toolkit.graph.Element as GraphElement
import evoleq.toolkit.graph.GraphResult
import evoleq.toolkit.graph.Snapshot as GraphSnapshot
import evoleq.toolkit.serialization.graph.general.Element
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ReadingTest {
    @Test fun directNote() = noteContract(Direct)
    @Test fun composedNote() = noteContract(Composed)
    @Test fun directReply() = replyContract(Direct)
    @Test fun composedReply() = replyContract(Composed)
    @Test fun directInspection() = inspectionContract(Direct)
    @Test fun composedInspection() = inspectionContract(Composed)

    @Test fun existingReadersComposeWithTheProductiveGraphSnapshot() {
        val cyclicRows = rows + listOf(
            Element("x"), Element("y"), Element("xy", listOf("x", "y")), Element("yx", listOf("y", "x"))
        )
        val cyclicRoles = roles + mapOf(
            "x" to "GRAPH", "y" to "GRAPH", "xy" to "CONTAINS", "yx" to "CONTAINS"
        )
        val context = productiveFixture(cyclicRows, cyclicRoles)
        val before = context.structure()

        assertEquals(expectedNote, Direct.readNoteOnLabel(context, "note").observed())
        assertEquals(expectedNote, Composed.readNoteOnLabel(context, "note").observed())
        assertEquals(Cycle("x"), validateDiagram(context))
        assertEquals(before, context.structure())

        val wrongRole = productiveFixture(rows, roles + ("route" to "CONTAINS"))
        assertEquals(
            WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS"),
            Direct.readNoteOnLabel(wrongRole, "note")
        )

        val equipmentContext = productiveFixture(pipeRows, pipeRoles, equipment)
        assertEquals(
            InspectedSupply("inspect", Supply("p2", "pump", "tank")),
            Direct.readInspectedSupply(equipmentContext, "inspect").observed()
        )
    }

    private fun productiveFixture(
        elements: List<Element>,
        types: Map<String, String>,
        binding: Binding = diagram
    ): Context {
        val graph = assertIs<GraphResult.Success<GraphSnapshot>>(
            GraphSnapshot.of(elements.map { GraphElement(it.id, it.refs) })
        ).value
        val interpretation = Interpretation(
            binding,
            elements.associate { it.id to binding.scope },
            types.map { Assignment(it.key, it.value) },
            emptyList()
        )
        return Context(graph, binding, interpretation)
    }

    private fun noteContract(reader: Reader) {
        val c = fixture()
        val before = c.structure()
        val local = reader.readNoteOnLabel(c, "note").observed()
        assertEquals(expectedNote, local)
        assertEquals("child", local.owner.source)
        assertEquals("parent", local.owner.target)
        assertEquals(diagram, validateDiagram(c).observed().binding)
        val both = reader.readValidatedNote(c, "note").observed()
        assertEquals(local, both.note)
        assertEquals(diagram, both.diagram.binding)

        val changed = fixture(types = roles + ("route" to "CONTAINS"))
        assertEquals(before, changed.structure())
        val wrong = WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS")
        assertEquals(wrong, reader.readNoteOnLabel(changed, "note"))
        assertEquals(wrong, reader.readValidatedNote(changed, "note"))
        assertEquals(wrong, validateDiagram(changed))

        val graph = fixture(rows.withRefs("note", "parent"))
        val subject = WrongRole(Step.SUBJECT, "parent", "LABEL", "GRAPH")
        assertEquals(subject, reader.readNoteOnLabel(graph, "note"))
        assertEquals(diagram, validateDiagram(graph).observed().binding)
        assertEquals(subject, reader.readValidatedNote(graph, "note"))
        assertEquals(local, reader.readNoteOnLabel(c, "note").observed())
        assertEquals(before, c.structure())
    }

    private fun replyContract(reader: Reader) {
        val extended = rows + Element("reply", listOf("note"))
        val types = roles + ("reply" to "COMMENT")
        val c = fixture(extended, types)
        val before = c.structure()
        assertEquals(ReplyOnLabel("reply", expectedNote), reader.readReply(c, "reply").observed())
        assertEquals(expectedNote, reader.readNoteOnLabel(c, "note").observed())
        assertEquals(before, c.structure())
        assertEquals(
            WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS"),
            reader.readReply(fixture(extended, types + ("route" to "CONTAINS")), "reply")
        )
        assertEquals(
            WrongRole(Step.COMMENT, "label", "COMMENT", "LABEL"),
            reader.readReply(fixture(extended.withRefs("reply", "label"), types), "reply")
        )
        assertEquals(
            WrongArity(Step.REPLY, "reply", 1, 0),
            reader.readReply(fixture(extended.withRefs("reply"), types), "reply")
        )
        assertEquals(
            WrongRole(Step.SUBJECT, "reply", "LABEL", "COMMENT"),
            reader.readReply(fixture(extended.withRefs("reply", "reply"), types), "reply")
        )
    }

    private fun inspectionContract(reader: Reader) {
        val c = fixture(pipeRows, pipeRoles, equipment)
        val before = c.structure()
        val expected = InspectedSupply("inspect", Supply("p2", "pump", "tank"))
        assertEquals(expected, reader.readInspectedSupply(c, "inspect").observed())
        val changed = fixture(pipeRows, pipeRoles + ("p2" to "RETURN"), equipment)
        assertEquals(before, changed.structure())
        assertEquals(
            WrongRole(Step.SUPPLY, "p2", "SUPPLY", "RETURN"),
            reader.readInspectedSupply(changed, "inspect")
        )
        val reversed = fixture(pipeRows.withRefs("p2", "tank", "pump"), pipeRoles, equipment)
        assertEquals(WrongRole(Step.SOURCE, "tank", "PUMP", "TANK"), reader.readInspectedSupply(reversed, "inspect"))
        val wrongTank = fixture(pipeRows, pipeRoles + ("tank" to "PUMP"), equipment)
        assertEquals(WrongRole(Step.TARGET, "tank", "TANK", "PUMP"), reader.readInspectedSupply(wrongTank, "inspect"))
        val wrongStart = fixture(pipeRows, pipeRoles + ("inspect" to "SUPPLY"), equipment)
        assertEquals(
            WrongRole(Step.INSPECTION, "inspect", "INSPECTION", "SUPPLY"),
            reader.readInspectedSupply(wrongStart, "inspect")
        )
        val short = fixture(pipeRows.withRefs("p2", "pump"), pipeRoles - "pump", equipment)
        assertEquals(WrongArity(Step.SUPPLY, "p2", 2, 1), reader.readInspectedSupply(short, "inspect"))
        val other = fixture(pipeRows, pipeRoles - "p1", equipment)
        assertEquals(expected, reader.readInspectedSupply(other, "inspect").observed())
        assertEquals(expectedNote, reader.readNoteOnLabel(fixture(), "note").observed())
        assertEquals(before, c.structure())
    }
}
