package evoleq.toolkit.consumer

import evoleq.toolkit.core.state.Get
import evoleq.toolkit.core.state.Return
import evoleq.toolkit.core.state.Run
import evoleq.toolkit.core.state.State
import evoleq.toolkit.core.state.Update
import evoleq.toolkit.core.state.bind
import evoleq.toolkit.core.state.map
import evoleq.toolkit.core.state.multiply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class StateExecutionTest {
    @Test fun samConstructionAndExecutionAgreeInConsumerPackage() {
        val t = "payload"
        // The expected type supplies S and A to the SAM constructor.
        val m: State<Int, String> = State { s -> t to s }
        val execution: (Int) -> Pair<String, Int> = Run(m)
        val namedRun: (State<Int, String>) -> (Int) -> Pair<String, Int> = ::Run

        for (s in listOf(-3, 0, 7)) {
            assertEquals(t to s, m(s))
            assertEquals(m(s), execution(s))
            assertEquals(m(s), namedRun(m)(s))
            assertEquals(m(s), m.run(s))
        }
    }

    @Test fun legacyImplementationAndNamedReferenceRemainUsable() {
        val m = object : State<Int, String> {
            override fun run(state: Int): Pair<String, Int> = "value=$state" to (state + 2)
        }
        val legacy: (Int) -> Pair<String, Int> = m::run
        for (s in listOf(-3, 0, 7)) {
            assertEquals("value=$s" to (s + 2), Run(m)(s))
            assertEquals(legacy(s), m(s))
            assertEquals(legacy(s), Run(m)(s))
        }
    }

    @Test fun runDefersExecutionAndCallsTheCanonicalHookOncePerApplication() {
        var calls = 0
        val m = object : State<Int, Int> {
            override fun run(state: Int): Pair<Int, Int> {
                calls += 1
                return state to (state + 1)
            }
        }
        val execution = Run(m)
        assertEquals(0, calls)
        assertEquals(4 to 5, execution(4))
        assertEquals(1, calls)
        assertEquals(8 to 9, execution(8))
        assertEquals(2, calls)

        val failure = IllegalStateException("canonical failure")
        val failing: State<Int, Int> = State { throw failure }
        val deferredFailure = Run(failing)
        assertSame(failure, assertFailsWith<IllegalStateException> { deferredFailure(0) })
    }

    @Test fun mapIdentityAndBindPreserveResultsAndSuccessorsForLawfulComputations() {
        val legacy = object : State<Int, Int> {
            override fun run(state: Int): Pair<Int, Int> = (state * 2) to (state + 3)
        }
        val cases: List<State<Int, Int>> = listOf(
            State { s -> (s - 1) to (s + 2) },
            legacy,
            Return(11),
            Get(),
            Update<Int, Int> { it + 4 }(9)
        )
        for (m in cases) {
            val identity = m.map { it }
            val bound = m bind { value ->
                State<Int, Int> { successor -> (value + successor) to (successor + 5) }
            }
            for (s in listOf(-3, 0, 7)) {
                val (value, successor) = m.run(s)
                assertEquals(value to successor, Run(m)(s))
                assertEquals(Run(m)(s), m(s))
                assertEquals(value to successor, Run(identity)(s))
                assertEquals(value to successor, identity(s))
                assertEquals((value + successor) to (successor + 5), Run(bound)(s))
                assertEquals(Run(bound)(s), bound(s))
            }
        }
    }

    @Test fun multiplicationUsesOuterSuccessorThroughTheLegacyHook() {
        val inner = object : State<Int, String> {
            override fun run(state: Int): Pair<String, Int> = "inner=$state" to (state + 1)
        }
        val outer = object : State<Int, State<Int, String>> {
            override fun run(state: Int): Pair<State<Int, String>, Int> = inner to (state + 10)
        }
        for (s in listOf(-3, 0, 7)) {
            val joined = outer.multiply()
            assertEquals("inner=${s + 10}" to (s + 11), Run(joined)(s))
            assertEquals(Run(joined)(s), joined(s))
        }
    }
}
