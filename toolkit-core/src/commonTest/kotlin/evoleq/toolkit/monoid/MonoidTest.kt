package evoleq.toolkit.core.monoid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class MonoidTest {
    private val words = Monoid<String>(identity = "", combine = String::plus)

    private fun <A> laws(m: Monoid<A>, samples: List<A>) {
        val e = m.identity
        for (a in samples) {
            assertEquals(a, m(e, a))
            assertEquals(a, m(a, e))
            for (b in samples) for (c in samples) {
                assertEquals(m(m(a, b), c), m(a, m(b, c)))
            }
        }
    }

    @Test fun concatenationIsAssociativeButOrderMatters() {
        laws(words, listOf("", "a", "bc"))
        assertNotEquals(words("a", "bc"), words("bc", "a"))
    }

    @Test fun sameCarrierDifferentOperations() {
        val sum = Monoid(0, Int::plus)
        val product = Monoid(1, Int::times)
        val samples = listOf(-1, 0, 1, 2, 3)
        laws(sum, samples)
        laws(product, samples)
        assertEquals(5, sum(2, 3))
        assertEquals(6, product(2, 3))
        assertEquals(0, sum.fold(emptyList()))
        assertEquals(1, product.fold(emptyList()))
    }

    @Test fun foldIncludesEmptyAndPreservesEncounterOrder() {
        assertEquals("", words.fold(emptyList()))
        assertEquals("abc", words.fold(listOf("a", "b", "c")))
        assertEquals("cba", words.fold(listOf("c", "b", "a")))
    }
}
