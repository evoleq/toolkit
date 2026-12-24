package evoleq.toolkit.serialization.graph.typed

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SequencingTest {
    @Test fun identityPreservesSuccessAndRejection() {
        for (c in listOf(fixture(), fixture(types = roles - "route"))) {
            val read = { id: String -> Composed.readNoteOnLabel(c, id) }
            val result = read("note")
            assertEquals(result, Read("note").then(read))
            assertEquals(result, result.then { Read(it) })
        }
    }

    @Test fun regroupingKeepsTheSameObservationAndCallOrder() {
        for (valid in listOf(true, false)) {
            val c = if (valid) fixture() else fixture(types = roles + ("route" to "CONTAINS"))
            val calls = mutableListOf<String>()
            val read = { id: String ->
                calls.add("note")
                Composed.readNoteOnLabel(c, id)
            }
            val owner = { note: NoteOnLabel ->
                calls.add("owner")
                Read(note.owner)
            }
            val start = Read("note")
            val left = start.then(read).then(owner)
            val order = if (valid) listOf("note", "owner") else listOf("note")
            assertEquals(order, calls)
            calls.clear()
            val right = start.then { read(it).then(owner) }
            assertEquals(order, calls)
            assertEquals(left, right)
            if (valid) assertEquals(expectedNote.owner, right.observed())
            else assertEquals(WrongRole(Step.OWNER, "route", "ARROW", "CONTAINS"), right)
        }
    }

    @Test fun rejectionIsPropagatedIntactWithoutCallingEitherContinuation() {
        val rejected: Reading<String> = MissingRole(Step.OWNER, "route")
        var calls = 0
        val next = { id: String ->
            calls++
            Read(id)
        }
        assertSame(rejected, rejected.then(next).then(next))
        assertEquals(0, calls)
    }
}
