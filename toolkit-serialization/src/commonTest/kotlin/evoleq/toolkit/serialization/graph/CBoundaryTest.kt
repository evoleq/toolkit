package evoleq.toolkit.serialization.graph

import kotlin.test.Test
import kotlin.test.assertEquals

class CBoundaryTest {
    @Test fun policyAndReadersCannotChangeTheSnapshotAndRemovalRechecksPolicy() {
        val original = pumpC.base
        val graph = checkC(original) { candidate ->
            if (candidate.arrows.size < original.arrows.size) Invalid(Problem.Incompatible)
            else {
                (candidate.nodes as? MutableList<Node>)?.clear()
                null
            }
        }.valid()
        (graph.document().arrows as? MutableList<CArrow>)?.clear()
        assertEquals(original, graph.document())
        graph.remove(listOf(root("return"))).reject(Problem.Incompatible)
        assertEquals(original, graph.document())
    }

    @Test fun matchedProbeUsesTheOperatorIds() {
        for ((pump, example) in listOf(false to breedC, true to pumpC)) {
            val wire = cMatchedProbeJson(pump)
            val doc = decodeC(wire, cRules(example.vocabulary)).valid().document()
            assertEquals(listOf(root("from"), root("to")), doc.nodes.map { it.key })
            val arrow = doc.arrows.single()
            assertEquals(root("edge"), arrow.key)
            assertEquals(example.base.arrows.first().type, arrow.type)
            assertEquals((1..256).map { Comment(root("a$it"), example.firstType, ElementRef(arrow.key)) }, doc.comments)
            assertEquals(CDocument(listOf("main"), nodes = doc.nodes, arrows = listOf(arrow), comments = doc.comments), doc)
            assertEquals(wire, encodeC(doc))
        }
    }
}
