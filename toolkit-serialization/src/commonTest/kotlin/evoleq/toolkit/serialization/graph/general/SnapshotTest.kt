package evoleq.toolkit.serialization.graph.general

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SnapshotTest {
    @Test fun forwardReferencesPreserveOrderAndMultiplicityAtEveryArity() {
        val records = listOf(
            Element("many", listOf("b", "a", "b", "direct")),
            Element("direct", listOf("edge")),
            Element("edge", listOf("a", "b")),
            Element("a"), Element("b")
        )
        for (input in listOf(records, records.reversed())) {
            val snapshot = Snapshot.of(input)
            for (record in records) assertEquals(record.refs, snapshot[record.id])
            assertNull(snapshot["absent"])
            assertEquals(setOf("many", "edge"), snapshot.referringTo("b"))
            assertEquals(setOf("direct"), snapshot.referringTo("edge"))
        }
    }

    @Test fun identitiesAreOpaqueNonblankAndUniqueAcrossTheDocument() {
        val ids = listOf(Element("left/x"), Element("right/x"))
        assertEquals(ids, Snapshot.of(ids).elements())
        assertFailsWith<IllegalArgumentException> { Snapshot.of(ids + Element(" ")) }
        assertFailsWith<IllegalArgumentException> { Snapshot.of(ids + Element("left/x", listOf("right/x"))) }
        assertFailsWith<IllegalArgumentException> { Snapshot.of(ids + Element("left/x")) }
    }

    @Test fun danglingTuplePositionsFailBeforePolicyRuns() {
        val invalid = listOf(Element("a"), Element("b", listOf("a", "a", "missing")))
        assertFailsWith<IllegalArgumentException> {
            Snapshot.of(invalid) { error("Policy saw an unresolved reference") }
        }
    }

    @Test fun cyclesAndSelfReferencesCanBeRemovedAsOneClosedBatch() {
        val original = listOf(
            Element("x", listOf("y")), Element("y", listOf("x", "y")), Element("keep")
        )
        val snapshot = Snapshot.of(original)
        assertEquals(setOf("x", "y"), snapshot.referringTo("y"))
        assertFailsWith<IllegalArgumentException> { snapshot.remove(setOf("x")) }
        assertFailsWith<IllegalArgumentException> { snapshot.remove(setOf("keep", "unknown")) }
        val kept = snapshot.remove(setOf("x", "y"))
        assertEquals(listOf(Element("keep")), kept.elements())
        assertEquals(emptyList(), kept.remove(setOf("keep")).elements())
        assertEquals(original, snapshot.elements())
    }

    @Test fun mutableInputsPolicyAndReadersCannotRewriteNestedReferences() {
        val refs = mutableListOf("a", "b")
        val input = mutableListOf(Element("edge", refs), Element("a"), Element("b"))
        val expected = listOf(Element("edge", listOf("a", "b")), Element("a"), Element("b"))
        val snapshot = Snapshot.of(input) { candidate ->
            (candidate.first().refs as? MutableList<String>)?.clear()
            (candidate as? MutableList<Element>)?.clear()
        }
        refs.clear()
        input.clear()
        val exposed = snapshot.elements()
        (exposed.first().refs as? MutableList<String>)?.clear()
        (exposed as? MutableList<Element>)?.clear()
        (snapshot["edge"] as? MutableList<String>)?.clear()
        assertEquals(expected, snapshot.elements())
        assertEquals(listOf("a", "b"), snapshot["edge"])
    }

    @Test fun policyCanVetoAnOtherwiseClosedRemovalIncludingAfterReload() {
        val records = listOf(Element("required"), Element("spare"))
        val policy: Policy = { rows -> require(rows.any { it.id == "required" }) }
        val original = Snapshot.of(records, policy)
        for (snapshot in listOf(original, Snapshot.decode(original.encode(), policy))) {
            assertFailsWith<IllegalArgumentException> { snapshot.remove(setOf("required")) }
            assertEquals(records, snapshot.elements())
            assertEquals(listOf(Element("required")), snapshot.remove(setOf("spare")).elements())
        }
    }

    @Test fun jsonPreservesTuplesAndChecksTheRawRecordsBeforeIndexing() {
        val rows = listOf(Element("loop", listOf("loop", "x", "loop")), Element("x"))
        assertEquals(rows, Snapshot.decode(Snapshot.of(rows).encode()).elements())
        val x = """{"id":"x","refs":[]}"""
        val dangling = """{"id":"y","refs":["missing"]}"""
        val valid = """{"version":1,"elements":[$x]}"""
        assertEquals(listOf(Element("x")), Snapshot.decode(valid).elements())
        for (wire in listOf(
            """{"version":1,"elements":[$x,$x]}""",
            """{"version":1,"elements":[$dangling]}""",
            """{"version":2,"elements":[$x]}""", "{"
        )) assertFailsWith<IllegalArgumentException> { Snapshot.decode(wire) }
    }
}
