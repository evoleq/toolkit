package evoleq.toolkit.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals

@Covers("APP-42")
private class CoveredExample {
    @Covers("APP-42/AC-01", "APP-42/AC-02")
    fun example() = Unit
}

class CoversTest {
    @Test
    fun classAndFunctionReferencesAreAvailableAtRuntime() {
        val owner = CoveredExample::class.java
        val method = owner.getDeclaredMethod("example")
        assertEquals(listOf("APP-42"), owner.getAnnotation(Covers::class.java).tickets.toList())
        assertEquals(
            listOf("APP-42/AC-01", "APP-42/AC-02"),
            method.getAnnotation(Covers::class.java).tickets.toList()
        )
    }
}
