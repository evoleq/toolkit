package evoleq.toolkit.consumer

import evoleq.toolkit.core.continuation.Cont
import evoleq.toolkit.core.continuation.apply
import evoleq.toolkit.core.continuation.map
import evoleq.toolkit.core.continuation.multiply
import evoleq.toolkit.core.continuation.run
import kotlin.test.Test
import kotlin.test.assertEquals

class ContExecutionTest {
    @Test fun customInvokeIsTheExecutionPathForRunMapAndMultiply() {
        val custom = object : Cont<String, Int> {
            override fun invoke(continuation: (Int) -> String): String = continuation(7)
        }
        val nested = object : Cont<String, Cont<String, Int>> {
            override fun invoke(continuation: (Cont<String, Int>) -> String): String =
                continuation(custom)
        }
        val finish: (Int) -> String = { "value=$it" }
        assertEquals("value=7", custom(finish))
        assertEquals(custom(finish), custom.run(finish))
        assertEquals(custom(finish), custom.map { it }(finish))
        assertEquals(custom(finish), nested.multiply()(finish))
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
