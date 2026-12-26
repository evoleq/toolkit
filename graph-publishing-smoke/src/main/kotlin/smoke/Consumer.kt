package smoke

import evoleq.toolkit.graph.GraphDecision
import evoleq.toolkit.graph.SnapshotPolicy
import evoleq.toolkit.graph.GraphProblem
import evoleq.toolkit.graph.GraphResult
import evoleq.toolkit.graph.TypedElement
import evoleq.toolkit.graph.toPayloadSnapshot
import evoleq.toolkit.graph.withPayloads
import evoleq.toolkit.graph.json.GraphJsonProblem
import evoleq.toolkit.graph.json.ValidatedGraphJsonResult
import evoleq.toolkit.graph.json.decodeValidatedGraphJson
import evoleq.toolkit.graph.json.GraphJsonResult
import evoleq.toolkit.graph.json.decodeGraphJson
import evoleq.toolkit.graph.json.encodeGraphJson
import evoleq.toolkit.types.Option

// Deliberately imports Option through graph's published API transitivity.
fun main() {
    val rows = listOf(
        TypedElement<String, String?>("present", listOf("absent", "absent"), Option.Some(null)),
        TypedElement<String, String?>("absent", value = Option.None)
    )
    val projected = rows.toPayloadSnapshot()
    check(projected is GraphResult.Success)
    check(projected.value.elements() == rows)
    check(projected.value.payloads() == mapOf("present" to null))

    val wire = projected.value.snapshot.encodeGraphJson()
    val decoded = decodeGraphJson(wire)
    check(decoded is GraphJsonResult.Success)
    check(decoded.value == projected.value.snapshot)
    check(decoded.value.encodeGraphJson() == wire)
    var policyCalls = 0
    val policy: SnapshotPolicy<String> = { candidate ->
        policyCalls += 1
        if (candidate["present"] == listOf("absent", "absent")) GraphDecision.Accepted
        else GraphDecision.Rejected("required references")
    }
    val validated = decodeValidatedGraphJson(wire, policy)
    check(validated is ValidatedGraphJsonResult.Success)
    check(validated.value == decoded.value)
    check(policyCalls == 1)
    check(decodeValidatedGraphJson("""{"version":1,"elements":[]}""", policy) ==
        ValidatedGraphJsonResult.Rejected("required references"))
    check(policyCalls == 2)
    val attached = validated.value.withPayloads(projected.value.payloads())
    check(attached is GraphResult.Success)
    check(attached.value.elements() == rows)
    check(attached.value.elements()[0].value == Option.Some(null))
    check(attached.value.elements()[1].value == Option.None)
    check(decoded.value.withPayloads(mapOf("unknown" to "payload")) ==
        GraphResult.Failure(GraphProblem.UnknownIdentity("unknown")))

    val invalidWire = """{"version":1,"elements":[{"id":"present","refs":["missing"]}]}"""
    val invalid = decodeGraphJson(invalidWire)
    check(invalid == GraphJsonResult.Failure(GraphJsonProblem.InvalidStructure(
        GraphProblem.MissingReference("present", "missing")
    )))
    check(decodeValidatedGraphJson(invalidWire, policy) ==
        ValidatedGraphJsonResult.Failure(GraphJsonProblem.InvalidStructure(
            GraphProblem.MissingReference("present", "missing")
        )))
    check(policyCalls == 2)
}
