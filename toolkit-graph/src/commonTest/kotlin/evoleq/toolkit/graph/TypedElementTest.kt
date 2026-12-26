package evoleq.toolkit.graph

import evoleq.toolkit.types.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class TypedElementTest {
    private sealed interface Payload
    private enum class Decision : Payload { OK, Cancel }
    private data class Comment(val target: String, val text: String) : Payload

    private fun <B> product(rows: List<TypedElement<String, B>>): PayloadSnapshot<B> =
        assertIs<GraphResult.Success<PayloadSnapshot<B>>>(rows.toPayloadSnapshot()).value

    @Test fun genericProductAllowsReferencesAndPayloadTogether() {
        val row = TypedElement(1, listOf(2, 2), Option.Some(Decision.OK))
        assertEquals(listOf(2, 2), row.refs)
        assertEquals(Option.Some(Decision.OK), row.value)
    }

    @Test fun emptyAndPlainStructuresRoundTrip() {
        val empty = product(emptyList<TypedElement<String, Nothing>>())
        assertEquals(emptyList(), empty.elements())
        assertEquals(emptyMap(), empty.payloads())
        val plain = listOf(TypedElement<String, Nothing>("a"))
        val graph = product(plain)
        assertEquals(listOf(Element("a")), graph.snapshot.elements())
        assertEquals(plain, graph.elements())
    }

    @Test fun decisionsCommentsAndRepeatedReferencesRoundTripWithoutDroppingPayloads() {
        val comment = Comment(target = "decision", text = "review this")
        val rows = listOf(
            TypedElement<String, Payload>("decision", listOf("comment", "plain", "comment"), Option.Some(Decision.OK)),
            TypedElement<String, Payload>("comment", value = Option.Some(comment)),
            TypedElement<String, Payload>("plain")
        )
        val graph = product(rows)
        assertEquals(rows, graph.elements())
        assertEquals(listOf("comment", "plain", "comment"), graph.snapshot["decision"])
        assertEquals(mapOf("decision" to Decision.OK, "comment" to comment), graph.payloads())
        val restored = assertIs<GraphResult.Success<PayloadSnapshot<Payload>>>(
            graph.snapshot.withPayloads(graph.payloads())
        ).value
        assertEquals(rows, restored.elements())
        assertEquals(graph.snapshot, product(restored.elements()).snapshot)
        assertEquals(graph.payloads(), product(restored.elements()).payloads())
    }

    @Test fun presentNullAndAbsenceStayDistinctInBothDirections() {
        val rows = listOf(
            TypedElement<String, String?>("present", value = Option.Some(null)),
            TypedElement<String, String?>("absent")
        )
        val graph = product(rows)
        assertEquals(mapOf("present" to null), graph.payloads())
        assertEquals(rows, graph.elements())
        assertEquals(rows, assertIs<GraphResult.Success<PayloadSnapshot<String?>>>(
            graph.snapshot.withPayloads(mapOf("present" to null))
        ).value.elements())
    }

    @Test fun rejectsUnknownPayloadKeysInEncounterOrder() {
        val graph = product(listOf(TypedElement<String, Int>("a"))).snapshot
        assertEquals(
            GraphResult.Failure(GraphProblem.UnknownIdentity("first")),
            graph.withPayloads(linkedMapOf("a" to 1, "first" to 2, "second" to 3))
        )
        assertEquals(GraphResult.Failure(GraphProblem.UnknownIdentity("x")),
            product(emptyList<TypedElement<String, Int>>()).snapshot.withPayloads(mapOf("x" to 1)))
    }

    @Test fun attachmentValidatesCapturedEntriesInsteadOfCallerKeyInspection() {
        val snapshot = product(listOf(TypedElement<String, Int>("a"))).snapshot
        val callerEntries = linkedMapOf("a" to 1, "first" to 2, "second" to 3)
        var keyInspections = 0
        // Key inspection changes this caller map; validate the entries captured before inspection.
        val supplied = object : Map<String, Int> by callerEntries {
            override val keys: Set<String>
                get() {
                    keyInspections += 1
                    callerEntries.clear()
                    callerEntries["a"] = 1
                    return callerEntries.keys
                }
        }
        assertEquals(
            GraphResult.Failure(GraphProblem.UnknownIdentity("first")),
            snapshot.withPayloads(supplied)
        )
        assertEquals(0, keyInspections)
    }

    @Test fun typedProjectionUsesOneCapturedTraversalForStructureAndPayloads() {
        val first = listOf(
            TypedElement<String, Int?>("a", listOf("b", "b"), Option.Some(null)),
            TypedElement<String, Int?>("b")
        )
        val later = listOf(
            TypedElement<String, Int?>("ghost", value = Option.Some(9)),
            TypedElement<String, Int?>("b")
        )
        var traversals = 0
        val supplied = object : List<TypedElement<String, Int?>> by first {
            override fun iterator(): Iterator<TypedElement<String, Int?>> {
                traversals += 1
                return (if (traversals == 1) first else later).iterator()
            }
        }
        val captured = product(supplied)
        assertEquals(first, captured.elements())
        assertEquals(mapOf("a" to null), captured.payloads())
        assertEquals(1, traversals)
    }

    @Test fun sparseAndEmptyAttachmentsPreserveStructureAndAuthority() {
        var policyCalls = 0
        val rows = listOf(Element("a", listOf("b", "b")), Element("b"), Element("c"))
        val snapshot = assertIs<GraphResult.Success<Snapshot>>(
            Snapshot.of(rows) { policyCalls += 1 }
        ).value
        for (payloads in listOf(emptyMap(), mapOf("c" to 7))) {
            val attached = assertIs<GraphResult.Success<PayloadSnapshot<Int>>>(
                snapshot.withPayloads(payloads)
            ).value
            assertSame(snapshot, attached.snapshot)
            assertEquals(rows, attached.snapshot.elements())
            assertEquals(payloads, attached.payloads())
        }
        assertEquals(1, policyCalls)
    }

    @Test fun delegatesInvalidStructureAndFailurePrecedenceToSnapshot() {
        val cases = listOf(
            listOf(Element(" ", listOf("missing"))),
            listOf(Element("a", listOf("missing")), Element("a")),
            listOf(Element("a", listOf("missing")))
        )
        for (rows in cases) {
            val expected = assertIs<GraphResult.Failure>(Snapshot.of(rows))
            assertEquals(expected, rows.map {
                TypedElement(it.id, it.refs, Option.Some(Decision.Cancel))
            }.toPayloadSnapshot())
        }
    }

    @Test fun attachmentPreservesSnapshotWithoutExecutingLegacyPolicy() {
        var calls = 0
        val snapshot = assertIs<GraphResult.Success<Snapshot>>(
            Snapshot.of(listOf(Element("a"))) { calls += 1 }
        ).value
        val attached = assertIs<GraphResult.Success<PayloadSnapshot<Int>>>(
            snapshot.withPayloads(mapOf("a" to 1))
        ).value
        assertSame(snapshot, attached.snapshot)
        assertEquals(1, calls)
        assertEquals(listOf(TypedElement("a", value = Option.Some(1))), attached.elements())
        assertEquals(1, calls)
    }

    @Test fun ownsContainersButSharesOpaquePayloadObjects() {
        val payload = mutableListOf("owned by caller")
        val refs = mutableListOf("target", "target")
        val rows = mutableListOf(
            TypedElement("source", refs, Option.Some(payload)),
            TypedElement<String, MutableList<String>>("target")
        )
        val graph = product(rows)
        refs.clear()
        rows.clear()
        val supplied = mutableMapOf("source" to payload)
        val attached = assertIs<GraphResult.Success<PayloadSnapshot<MutableList<String>>>>(
            graph.snapshot.withPayloads(supplied)
        ).value
        supplied.clear()
        val exposed = attached.elements()
        runCatching { (exposed.first().refs as MutableList<*>).clear() }
        runCatching { (exposed as MutableList<*>).clear() }
        runCatching { (attached.payloads() as MutableMap<*, *>).clear() }
        assertEquals(listOf("target", "target"), attached.elements().first().refs)
        assertEquals(setOf("source"), attached.payloads().keys)
        assertSame(payload, attached.payloads()["source"])
        payload.add("observable mutation")
        assertSame(payload, assertIs<Option.Some<MutableList<String>>>(attached.elements().first().value).value)
        assertEquals(2, attached.payloads().getValue("source").size)
        assertEquals(listOf("target", "target"), graph.elements().first().refs)
    }
}
