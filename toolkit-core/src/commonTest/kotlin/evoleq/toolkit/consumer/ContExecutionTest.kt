package evoleq.toolkit.consumer

import evoleq.toolkit.core.continuation.Cont
import evoleq.toolkit.core.continuation.apply
import evoleq.toolkit.core.continuation.map
import evoleq.toolkit.core.continuation.multiply
import kotlin.test.Test
import kotlin.test.assertEquals

class ContExecutionTest {
    @Test fun customInvokeIsTheExecutionPathForMapIdentityAndMultiply() {
        val custom = object : Cont<String, Int> {
            override fun invoke(continuation: (Int) -> String): String = continuation(7)
        }
        val nested = object : Cont<String, Cont<String, Int>> {
            override fun invoke(continuation: (Cont<String, Int>) -> String): String =
                continuation(custom)
        }
        val finish: (Int) -> String = { "value=$it" }
        assertEquals("value=7", custom(finish))
        assertEquals(custom(finish), custom.map { it }(finish))
        assertEquals(custom(finish), nested.multiply()(finish))
    }

    @Test fun invocationWithConstantCallbackPreservesEscapeAndNormalExecution() {
        var executions = 0
        var callbacks = 0
        val finish: (Int) -> String = {
            callbacks += 1
            "finished"
        }
        val escape = Cont<String, Int> {
            executions += 1
            "escaped"
        }
        val normal = Cont<String, Int> { continuation ->
            executions += 1
            continuation(7)
        }

        assertEquals("escaped", escape(finish))
        assertEquals(1, executions)
        assertEquals(0, callbacks)
        assertEquals("finished", normal(finish))
        assertEquals(2, executions)
        assertEquals(1, callbacks)
    }

    @Test fun standardScopeRunWithConstantBlockSilentlySkipsComputation() {
        var executions = 0
        val cont = Cont<String, Int> {
            executions += 1
            "escaped"
        }

        // This compiles as Kotlin's scope function; its block is not a final continuation.
        assertEquals("finished", cont.run { "finished" })
        assertEquals(0, executions)
        assertEquals("escaped", cont { "finished" })
        assertEquals(1, executions)
    }

    @Test fun customEarlyEscapeSkipsArgumentAndFinalCallback() {
        val escape = object : Cont<String, (Int) -> Int> {
            override fun invoke(continuation: ((Int) -> Int) -> String): String = "escaped"
        }
        val forbidden = object : Cont<String, Int> {
            override fun invoke(continuation: (Int) -> String): String =
                error("Escape must skip the argument")
        }
        assertEquals("escaped", escape.apply()(forbidden).invoke {
            error("Escape must skip the final callback")
        })
        assertEquals("escaped", escape.map { it }.invoke {
            error("Escape must skip the mapped final callback")
        })
        val nested = object : Cont<String, Cont<String, Int>> {
            override fun invoke(continuation: (Cont<String, Int>) -> String): String = "escaped"
        }
        assertEquals("escaped", nested.multiply().invoke {
            error("Escape must skip the joined final callback")
        })
    }
}
