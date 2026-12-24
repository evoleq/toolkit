package evoleq.toolkit.serialization.graph.general

internal enum class Role { GRAPH, CONTAINS, GROUP, MEMBERSHIP, ARROW, LABEL, COMMENT }

internal fun validateDiagram(elements: List<Element>, roles: Map<String, Role>) {
    val parentOf = mutableMapOf<String, String>()
    for ((id, refs) in elements) {
        val role = requireNotNull(roles[id]) { "Missing role for $id" }
        val valid = when (role) {
            Role.GRAPH, Role.GROUP -> refs.isEmpty()
            Role.COMMENT -> refs.size == 1
            Role.LABEL -> refs.size == 1 && roles[refs[0]] == Role.ARROW
            Role.ARROW -> refs.size == 2
            Role.MEMBERSHIP -> refs.size == 2 && roles[refs[1]] == Role.GROUP
            Role.CONTAINS -> refs.size == 2 && refs.all { roles[it] == Role.GRAPH }
        }
        require(valid) { "Invalid references for $role $id" }
        if (role == Role.CONTAINS) {
            val (parent, child) = refs
            require(child !in parentOf) { "Multiple containment records for $child" }
            parentOf[child] = parent
        }
    }
    requireAcyclic(parentOf)
}

private fun requireAcyclic(parentOf: Map<String, String>) {
    val checked = mutableSetOf<String>()
    for (child in parentOf.keys) {
        if (child in checked) continue
        val path = mutableSetOf<String>()
        var current = child
        while (current !in checked) {
            require(path.add(current)) { "Containment cycle at $current" }
            current = parentOf[current] ?: break
        }
        checked.addAll(path)
    }
}
