package evoleq.toolkit.graph.json

import evoleq.toolkit.graph.Element
import evoleq.toolkit.graph.GraphPolicy
import evoleq.toolkit.graph.GraphResult
import evoleq.toolkit.graph.Snapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class GraphJsonPolicyTest {
    @Test fun decodeReappliesTheSuppliedPolicy() {
        val rows = listOf(Element("required"), Element("spare"))
        val policy: GraphPolicy = { candidate -> require(candidate.any { it.id == "required" }) }
        val wire = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows)).value.encodeGraphJson()

        val decoded = assertIs<GraphJsonResult.Success<Snapshot>>(decodeGraphJson(wire, policy)).value
        assertEquals(rows, decoded.elements())
        assertFailsWith<IllegalArgumentException> {
            decodeGraphJson(
                """{"version":1,"elements":[{"id":"spare","refs":[]}]}""",
                policy
            )
        }
    }
}