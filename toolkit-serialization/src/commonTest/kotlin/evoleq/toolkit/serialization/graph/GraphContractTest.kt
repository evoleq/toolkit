package evoleq.toolkit.serialization.graph

import kotlin.test.*

internal fun <T> Check<T>.valid(): T = when (this) {
    is Valid -> value
    is Invalid -> fail("Unexpected rejection: $this")
}

internal fun Check<*>.reject(reason: Problem) {
    assertEquals(reason, assertIs<Invalid>(this).reason)
}

internal fun root(id: String) = Ref("main", id)
private val a = Node(root("a"), "point")
private val b = Node(root("b"), "point")
private val link = Arrow(root("link"), "path", a.key, b.key)
private val label = Label(root("label"), link.key)
private val types = Vocabulary(
    nodes = setOf("point"),
    rules = setOf(
        Rule("path", "point", "point"),
        Rule("ref", "ref", "ref"),
        Rule("ref", "ref", "point"),
        Rule("ref", "point", "path")
    )
)

private fun build(model: Model, vararg records: Record) =
    construct(model, types, Document(listOf("main"), emptyList(), records.toList()))

class GraphContractTest {
    @Test fun forwardReferencesParallelPathsLoopsAndGroups() {
        val group = Node(root("g"), "point", group = true)
        val member = Membership(root("member"), a.key, group.key)
        val parallel = link.copy(key = root("parallel"))
        val loop = link.copy(key = root("loop"), to = a.key)
        val groupEdge = link.copy(key = root("groupEdge"), from = group.key)
        for (model in Model.entries) {
            val graph = build(model, label, link, member, parallel, loop, groupEdge, group, b, a).valid()
            assertEquals(label, graph[label.key])
            assertEquals(setOf(link.key, parallel.key, loop.key), graph.outgoing(a.key))
            assertEquals(setOf(loop.key), graph.incoming(a.key))
            assertEquals(setOf(link.key, parallel.key, groupEdge.key), graph.incoming(b.key))
            assertEquals(setOf(groupEdge.key), graph.outgoing(group.key))
            assertTrue(graph.incoming(group.key).isEmpty())
            assertTrue(graph.document().contains.isEmpty())
            graph.edit(remove = listOf(groupEdge.key, group.key)).reject(Problem.Missing)
            graph.edit(remove = listOf(groupEdge.key, member.key, group.key)).valid()
            build(model, a, b, member.copy(group = b.key)).reject(Problem.Incompatible)
        }
    }

    @Test fun identityBeforeResolutionAndExactlyOneOwner() {
        val child = a.copy(key = Ref("child", "a"))
        val next = link.copy(key = root("next"))
        for (model in Model.entries) {
            build(model, link, a.copy(key = link.key)).reject(Problem.Duplicate)
            build(model, a.copy(key = root(" "))).reject(Problem.Blank)
            build(model, a.copy(type = "absent")).reject(Problem.UnknownType)
            build(model, a, b, link.copy(type = "absent")).reject(Problem.UnknownType)
            build(model, a, b, link.copy(type = "ref")).reject(Problem.Incompatible)
            build(model, a, b, link, label, link.copy(key = root("bad"), to = label.key))
                .reject(Problem.Incompatible)
            build(model, a, label.copy(owner = a.key)).reject(Problem.Incompatible)
            build(model, label).reject(Problem.Missing)
            build(model, a, b, link, next, label, label.copy(owner = next.key)).reject(Problem.Duplicate)
            val bad = build(model, link, a)
            bad.reject(Problem.Missing)
            assertEquals(bad, build(model, link, a))
            val cross = Document(listOf("main", "child"), emptyList(), listOf(a, child, link.copy(to = child.key)))
            construct(model, types, cross).reject(Problem.Foreign)
            construct(model, types, cross.copy(graphs = listOf("main"))).reject(Problem.Missing)
        }
    }

    @Test fun containmentIsASeparateForestAndScopesCanReuseIds() {
        val graphs = listOf("main", "child", "leaf")
        val first = Contains("main", "child")
        val second = Contains("child", "leaf")
        val child = a.copy(key = Ref("child", "a"))
        val doc = Document(graphs, listOf(second, first), listOf(a, child))
        for (model in Model.entries) {
            fun checked(input: Document) = construct(model, types, input)
            checked(doc.copy(graphs = graphs + "child")).reject(Problem.Duplicate)
            checked(doc.copy(graphs = graphs + "")).reject(Problem.Blank)
            checked(doc.copy(graphs = graphs.dropLast(1))).reject(Problem.Missing)
            checked(doc.copy(contains = doc.contains + Contains("main", "leaf"))).reject(Problem.Parent)
            checked(doc.copy(contains = doc.contains + Contains("leaf", "main"))).reject(Problem.Cycle)
            val graph = checked(doc).valid()
            val created = b.copy(key = Ref("child", "b"))
            val after = graph.edit(add = listOf(created)).valid()
            assertEquals(a, after[a.key])
            assertEquals(child, after[child.key])
            assertEquals(created, after[created.key])
            assertNull(after[b.key])
            assertEquals(doc, graph.document())
            assertEquals(doc.copy(records = doc.records + created), after.document())
        }
    }

    @Test fun ownedInputsAndStrictClosedBatches() {
        for (model in Model.entries) {
            val records = mutableListOf<Record>(a, b, link, label)
            val names = mutableListOf("main")
            val rules = types.rules.toMutableSet()
            val doc = Document(names, emptyList(), records)
            val graph = construct(model, types.copy(rules = rules), doc).valid()
            val before = encode(model, graph.document())
            records.clear()
            names.clear()
            rules.clear()
            graph.edit(remove = listOf(link.key)).reject(Problem.Missing)
            graph.edit(remove = listOf(root("absent"))).reject(Problem.Missing)
            graph.edit(replace = listOf(a.copy(key = root("absent")))).reject(Problem.Missing)
            graph.edit(replace = listOf(a, a)).reject(Problem.Duplicate)
            graph.edit(remove = listOf(a.key), add = listOf(a)).reject(Problem.Duplicate)
            graph.edit(replace = listOf(a.copy(key = link.key))).reject(Problem.Rebound)
            graph.edit(replace = listOf(link.copy(to = root("absent")))).reject(Problem.Missing)
            assertEquals(before, encode(model, graph.document()))
            val loop = link.copy(to = a.key)
            val rewired = graph.edit(replace = listOf(loop), remove = listOf(b.key)).valid()
            assertEquals(loop, rewired[link.key])
            assertNull(rewired[b.key])
            rewired.edit(add = listOf(b)).reject(Problem.Rebound)
            decode(model, types, encode(model, rewired.document())).valid()
                .edit(add = listOf(b)).reject(Problem.Rebound)
            assertEquals(before, encode(model, graph.document()))
        }
    }

    @Test fun higherOrderEndpointsAreExclusiveToBAndCyclesTerminate() {
        val self = Arrow(root("self"), "ref", root("self"), root("self"))
        val left = Arrow(root("left"), "ref", root("right"), a.key)
        val right = Arrow(root("right"), "ref", left.key, a.key)
        build(Model.A, self).reject(Problem.Incompatible)
        build(Model.A, a, left, right).reject(Problem.Incompatible)
        val graph = build(Model.B, self, left, right, a).valid()
        val restored = decode(Model.B, types, encode(Model.B, graph.document())).valid()
        assertEquals(graph.document(), restored.document())
        assertEquals(setOf(self.key), restored.dependencies(self.key))
        assertEquals(setOf(left.key, right.key, a.key), restored.dependencies(left.key))
        assertEquals(setOf(left.key), restored.outgoing(right.key))
        restored.edit(remove = listOf(left.key)).reject(Problem.Missing)
        restored.edit(remove = listOf(left.key, right.key)).valid()
    }

    @Test fun longChainsDoNotNeedRecursiveCalls() {
        val ids = (0..4096).map { it.toString() }
        val forest = ids.zipWithNext { parent, child -> Contains(parent, child) }
        val chain = ids.mapIndexed { i, id ->
            Arrow(root(id), "ref", root(ids.getOrNull(i + 1) ?: id), a.key)
        }
        for (model in Model.entries) construct(model, types, Document(ids, forest, emptyList())).valid()
        val graph = construct(Model.B, types, Document(listOf("main"), emptyList(), chain + a)).valid()
        assertEquals(ids.size, graph.dependencies(root("0")).size)
    }
}
