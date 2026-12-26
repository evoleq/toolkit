package evoleq.toolkit.consumer

import evoleq.toolkit.core.continuation.Return as ContReturn
import evoleq.toolkit.core.state.KlState
import evoleq.toolkit.core.state.Return as StateReturn
import evoleq.toolkit.core.state.Update
import evoleq.toolkit.core.state.times
import evoleq.toolkit.core.trampoline.Return as TrampolineReturn
import evoleq.toolkit.core.trampoline.run
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Public API smoke test in an independent package.
 *
 * State and Cont have identical Return argument signatures; wildcard imports
 * make Return<String, Int>(1) ambiguous. Aliases select the intended constructor.
 * Trampoline's Return can coexist under its own alias too.
 */
class ConstructorImportsTest {
    @Test
    fun mixedReturnAliasesSelectAllThreeConstructors() {
        val state = StateReturn<String, Int>(1)
        val cont = ContReturn<String, Int>(1)
        val trampoline = TrampolineReturn(1)

        assertEquals(1 to "state", state("state"))
        assertEquals("value=1", cont { "value=$it" })
        assertEquals(1, trampoline.run())
    }

    @Test
    fun standaloneReturnCanBeAliasedAndComposedWithStandaloneUpdate() {
        val change: KlState<Int, String, String> = Update { it + 2 }
        val computation = StateReturn<Int, String>("request") * change

        assertEquals("request" to 7, computation(5))
    }
}
