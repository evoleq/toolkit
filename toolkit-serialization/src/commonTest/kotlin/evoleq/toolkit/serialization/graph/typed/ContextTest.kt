package evoleq.toolkit.serialization.graph.typed

import evoleq.toolkit.serialization.graph.general.Element
import evoleq.toolkit.serialization.graph.general.Snapshot
import evoleq.toolkit.serialization.graph.general.decode
import evoleq.toolkit.serialization.graph.general.encode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ContextTest {
    private fun rejects(c: Context, expected: Rejected, id: String = "note") {
        for (reader in listOf(Direct, Composed)) {
            assertEquals(expected, reader.readNoteOnLabel(c, id))
            assertEquals(expected, reader.readValidatedNote(c, id))
        }
    }

    @Test fun snapshotAndExternalInterpretationMustAgreeBeforeLookup() {
        for (other in listOf(
            diagram.copy(document = "another"), diagram.copy(revision = 4), diagram.copy(scope = "elsewhere"),
            diagram.copy(vocabulary = "equipment"), diagram.copy(version = 2)
        )) {
            val c = fixture(external = other, scopes = emptyMap())
            rejects(c, WrongContext(diagram, other))
            assertEquals(WrongContext(diagram, other), validateDiagram(c))
        }
    }

    @Test fun absentOrUnsupportedVocabularyNeverFallsBackEvenForAnEmptySnapshot() {
        for (key in listOf(diagram.copy(version = null), diagram.copy(version = 2), diagram.copy(vocabulary = "?"), equipment)) {
            val c = fixture(emptyList(), emptyMap(), key)
            val expected = UnavailableVocabulary(key, "diagram", 1)
            rejects(c, expected)
            assertEquals(expected, validateDiagram(c))
        }
        for (reader in listOf(Direct, Composed)) {
            assertEquals(UnavailableVocabulary(diagram, "equipment", 1), reader.readInspectedSupply(fixture(), "inspect"))
        }
    }

    @Test fun scopesAreExplicitAndPrecedeExistenceAndRoleChecks() {
        rejects(fixture(scopes = emptyMap()), ForeignScope(Step.COMMENT, "note", "main", null))
        rejects(fixture(scopes = mapOf("ghost" to "other")), ForeignScope(Step.COMMENT, "ghost", "main", "other"), "ghost")
        rejects(fixture(scopes = mapOf("ghost" to "main")), MissingId(Step.COMMENT, "ghost"), "ghost")
        val scopes = rows.associate { it.id to "main" } + ("route" to "other")
        val c = fixture(types = roles - "route", scopes = scopes)
        val foreign = ForeignScope(Step.OWNER, "route", "main", "other")
        rejects(c, foreign)
        assertEquals(foreign, validateDiagram(c))
        val opaque = fixture(rows + Element("other/Ω", listOf("label")), roles + ("other/Ω" to "COMMENT"))
        for (reader in listOf(Direct, Composed)) {
            assertEquals(expectedNote.copy(note = "other/Ω"), reader.readNoteOnLabel(opaque, "other/Ω").observed())
        }
    }

    @Test fun roleAssignmentMustBeUniqueAndRecognizedWithinItsVocabulary() {
        for (duplicate in listOf("ARROW", "CONTAINS")) {
            val c = fixture(extra = listOf(Assignment("route", duplicate)))
            val problem = AmbiguousRole(Step.OWNER, "route", 2)
            rejects(c, problem)
            assertEquals(problem, validateDiagram(c))
        }
        rejects(fixture(types = roles - "route"), MissingRole(Step.OWNER, "route"))
        for (unknown in listOf("?", "SUPPLY")) {
            rejects(fixture(types = roles + ("route" to unknown)), UnknownRole(Step.OWNER, "route", unknown))
        }
    }

    @Test fun expectedRoleBeforeArityThenReferencedRolesInTupleOrder() {
        val malformed = rows.withRefs("route", "parent")
        rejects(fixture(malformed, roles + ("route" to "GRAPH")), WrongRole(Step.OWNER, "route", "ARROW", "GRAPH"))
        rejects(fixture(malformed, roles - "parent"), WrongArity(Step.OWNER, "route", 2, 1))
        rejects(fixture(rows.withRefs("note"), roles - "label"), WrongArity(Step.COMMENT, "note", 1, 0))
        val twoOwners = fixture(rows.withRefs("label", "route", "route"), roles - "route")
        rejects(twoOwners, WrongArity(Step.SUBJECT, "label", 1, 2))
        assertEquals(WrongArity(Step.ELEMENT, "label", 1, 2), validateDiagram(twoOwners))
        rejects(fixture(types = roles - "parent" - "child"), MissingRole(Step.SOURCE, "child"))
        rejects(fixture(types = roles - "parent"), MissingRole(Step.TARGET, "parent"))
    }

    @Test fun replayKeepsDetachedAssignmentsScopesAndOrderedEvidence() {
        val prefix = mutableListOf("transfer", "unknown", "transfer")
        val scopes = rows.associate { it.id to diagram.scope }.toMutableMap()
        val assignments = roles.map { Assignment(it.key, it.value) }.toMutableList()
        val original = Interpretation(diagram, scopes, assignments, prefix)
        val captured = Context(Snapshot.of(rows), diagram, original)
        val wire = Json.encodeToString(original)
        prefix.add("later")
        scopes.clear()
        assignments.clear()
        val exported = captured.interpretation()
        (exported.prefix as? MutableList<String>)?.clear()
        (exported.assignments as? MutableList<Assignment>)?.clear()
        (exported.scopes as? MutableMap<String, String>)?.clear()
        assertEquals(wire, Json.encodeToString(captured.interpretation()))
        val structural = Snapshot.of(captured.structure().map { (id, refs) -> Element(id, refs) }).encode()
        val replay = Context(Snapshot.decode(structural), diagram, Json.decodeFromString<Interpretation>(wire))
        assertEquals(
            structural,
            Snapshot.of(replay.structure().map { (id, refs) -> Element(id, refs) }).encode()
        )
        assertEquals(wire, Json.encodeToString(replay.interpretation()))
        assertEquals(listOf("transfer", "unknown", "transfer"), replay.interpretation().prefix)
        for (reader in listOf(Direct, Composed)) {
            for (c in listOf(captured, replay)) {
                assertEquals(expectedNote, reader.readValidatedNote(c, "note").observed().note)
            }
        }
        val newer = fixture(types = roles + ("route" to "CONTAINS"), binding = diagram.copy(revision = 4))
        rejects(newer, WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS"))
        assertEquals(wire, Json.encodeToString(captured.interpretation()))
    }
}
