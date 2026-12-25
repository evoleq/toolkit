package evoleq.toolkit.graph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ConsumerExamplesTest {
    @Test fun diagramLocalReadSurvivesDisconnectedGlobalContainmentCycle() {
        val snapshot = graph(
            Element("comment", listOf("label")),
            Element("label", listOf("arrow")),
            Element("arrow", listOf("source", "target")),
            Element("source"), Element("target"),
            Element("contains-ab", listOf("group-a", "group-b")),
            Element("contains-ba", listOf("group-b", "group-a")),
            Element("group-a"), Element("group-b")
        )
        val roles = mapOf(
            "comment" to "COMMENT", "label" to "LABEL", "arrow" to "ARROW",
            "contains-ab" to "CONTAINS", "contains-ba" to "CONTAINS"
        )

        assertEquals(listOf("arrow", "source", "target"), readComment(snapshot, roles, "comment"))
        assertTrue(hasContainmentCycle(snapshot, roles))
    }

    @Test fun equipmentReaderUsesSelectedSupplyAndDoesNotFallBack() {
        val snapshot = graph(
            Element("inspect", listOf("p2")),
            Element("p1", listOf("pump", "tank")),
            Element("p2", listOf("pump", "tank")),
            Element("pump"), Element("tank")
        )
        val roles = mapOf("inspect" to "INSPECTION", "p1" to "SUPPLY", "p2" to "RETURN")

        assertEquals(
            EquipmentRead.Rejected("p2", "SUPPLY", "RETURN"),
            readSupply(snapshot, roles, "inspect")
        )
        val selected = graph(
            Element("inspect", listOf("p1")),
            Element("p1", listOf("pump", "tank")),
            Element("pump"), Element("tank")
        )
        assertEquals(
            EquipmentRead.Read("p1", "pump", "tank"),
            readSupply(selected, roles, "inspect")
        )
    }

    private fun graph(vararg rows: Element): Snapshot =
        assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows.toList())).value

    private fun readComment(snapshot: Snapshot, roles: Map<String, String>, id: String): List<String>? {
        if (roles[id] != "COMMENT") return null
        val label = snapshot[id]?.singleOrNull() ?: return null
        if (roles[label] != "LABEL") return null
        val arrow = snapshot[label]?.singleOrNull() ?: return null
        if (roles[arrow] != "ARROW") return null
        val endpoints = snapshot[arrow] ?: return null
        return endpoints.takeIf { it.size == 2 }?.let { listOf(arrow) + it }
    }

    private fun hasContainmentCycle(snapshot: Snapshot, roles: Map<String, String>): Boolean {
        val relations = snapshot.elements().filter { roles[it.id] == "CONTAINS" }
        val edges = relations.mapNotNull { it.refs.takeIf { refs -> refs.size == 2 } }
        val nodes = edges.flatten().toSet()
        val outgoing = edges.flatMap { (parent, child) -> listOf(parent to child) }.groupBy({ it.first }, { it.second })
        val indegree = nodes.associateWith { 0 }.toMutableMap()
        for ((_, child) in edges) indegree[child] = indegree.getValue(child) + 1
        val ready = ArrayDeque(indegree.filterValues { it == 0 }.keys)
        var visited = 0
        while (ready.isNotEmpty()) {
            val parent = ready.removeFirst()
            visited++
            for (child in outgoing[parent].orEmpty()) {
                val degree = indegree.getValue(child) - 1
                indegree[child] = degree
                if (degree == 0) ready.addLast(child)
            }
        }
        return visited != nodes.size
    }

    private sealed interface EquipmentRead {
        data class Read(val supply: String, val pump: String, val tank: String) : EquipmentRead
        data class Rejected(val id: String, val expected: String, val actual: String?) : EquipmentRead
    }

    private fun readSupply(snapshot: Snapshot, roles: Map<String, String>, id: String): EquipmentRead {
        if (roles[id] != "INSPECTION") return EquipmentRead.Rejected(id, "INSPECTION", roles[id])
        val supply = snapshot[id]?.singleOrNull()
            ?: return EquipmentRead.Rejected(id, "one supply reference", null)
        if (roles[supply] != "SUPPLY") return EquipmentRead.Rejected(supply, "SUPPLY", roles[supply])
        val endpoints = snapshot[supply]
        if (endpoints?.size != 2) return EquipmentRead.Rejected(supply, "two supply references", null)
        return EquipmentRead.Read(supply, endpoints[0], endpoints[1])
    }
}