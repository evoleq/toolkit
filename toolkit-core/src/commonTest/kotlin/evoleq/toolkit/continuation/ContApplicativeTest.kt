package evoleq.toolkit.core.continuation

import kotlin.test.Test
import kotlin.test.assertEquals

class ContApplicativeTest {
    private fun <A> pure(a: A) = Return<String, A>(a)

    @Test fun applicativeLawsUnderDifferentFinalContinuations() {
        val id: (Int) -> Int = { it }
        val inc: (Int) -> Int = { it + 1 }
        val twice: (Int) -> Int = { it * 2 }
        val compose: ((Int) -> Int) -> ((Int) -> Int) -> (Int) -> Int =
            { f -> { g -> { x -> f(g(x)) } } }
        val functions = listOf(pure(inc), pure(twice),
            Cont<String, (Int) -> Int> { "escape" }, Cont { k -> "f[${k(inc)}|${k(twice)}]" })
        val values = listOf(pure(1), Cont<String, Int> { "cancel" }, Cont { k -> "v[${k(2)}]" })
        val finals: List<(Int) -> String> = listOf({ it.toString() }, { "v=${it * it}" }, { "done" })
        for (k in finals) {
            val atTwo: ((Int) -> Int) -> Int = { it(2) }
            assertEquals(pure(inc(2))(k), pure(inc).apply()(pure(2))(k))
            for (u in functions) assertEquals(u.apply()(pure(2))(k), pure(atTwo).apply()(u)(k))
            for (w in values) {
                assertEquals(w(k), pure(id).apply()(w)(k))
                assertEquals(w.map(inc)(k), pure(inc).apply()(w)(k))
                for (u in functions) for (v in functions) {
                    assertEquals(pure(compose).apply()(u).apply()(v).apply()(w)(k), u.apply()(v.apply()(w))(k))
                }
            }
        }
    }
}
