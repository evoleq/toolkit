package evoleq.toolkit.serialization.graph.typed

import evoleq.toolkit.serialization.graph.general.Element
import evoleq.toolkit.serialization.graph.general.Snapshot
import evoleq.toolkit.serialization.graph.general.decode
import evoleq.toolkit.serialization.graph.general.encode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.fail

internal val diagram = Binding("drawing", 3, "main", "diagram", 1)
internal val equipment = Binding("plant", 7, "room", "equipment", 1)
internal val rows = listOf(
    Element("parent"), Element("child"), Element("route", listOf("child", "parent")),
    Element("label", listOf("route")), Element("note", listOf("label"))
)
internal val roles = mapOf(
    "parent" to "GRAPH", "child" to "GRAPH", "route" to "ARROW",
    "label" to "LABEL", "note" to "COMMENT"
)
internal val expectedNote = NoteOnLabel("note", "label", Arrow("route", "child", "parent"))
internal val pipeRows = listOf(
    Element("pump"), Element("tank"), Element("p1", listOf("pump", "tank")),
    Element("p2", listOf("pump", "tank")), Element("inspect", listOf("p2"))
)
internal val pipeRoles = mapOf(
    "pump" to "PUMP", "tank" to "TANK", "p1" to "SUPPLY", "p2" to "SUPPLY",
    "inspect" to "INSPECTION"
)

internal fun fixture(
    elements: List<Element> = rows,
    types: Map<String, String> = roles,
    binding: Binding = diagram,
    external: Binding = binding,
    scopes: Map<String, String> = elements.associate { it.id to binding.scope },
    extra: List<Assignment> = emptyList(),
    prefix: List<String> = emptyList()
) = Context(
    Snapshot.of(elements), binding,
    Interpretation(external, scopes, types.map { Assignment(it.key, it.value) } + extra, prefix)
)

internal fun List<Element>.withRefs(id: String, vararg refs: String) =
    map { if (it.id == id) it.copy(refs = refs.toList()) else it }

internal fun <T> Reading<T>.observed(): T = when (this) {
    is Read -> value
    is Rejected -> fail("Unexpected rejection $this")
}

class FixturesTest {
    @Test fun structuralV1KeepsDirectionAndParallelIdentityWithoutRoles() {
        for (input in listOf(rows, pipeRows)) {
            val wire = Snapshot.of(input).encode()
            assertEquals(input, Snapshot.decode(wire).elements())
        }
        assertEquals(listOf("child", "parent"), Snapshot.of(rows)["route"])
        assertEquals(setOf("p1", "p2"), Snapshot.of(pipeRows).referringTo("tank"))
        assertEquals(setOf("inspect"), Snapshot.of(pipeRows).referringTo("p2"))
    }

    @Test fun danglingReferencesFailBeforeInterpretation() {
        assertFailsWith<IllegalArgumentException> { Snapshot.of(rows.withRefs("label", "missing")) }
        assertFailsWith<IllegalArgumentException> {
            Snapshot.decode("""{"version":1,"elements":[{"id":"note","refs":["missing"]}]}""")
        }
    }
}
