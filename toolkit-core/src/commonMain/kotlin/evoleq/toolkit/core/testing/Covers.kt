package evoleq.toolkit.core.testing

/**
 * Ticket keys or stable acceptance criterion references covered by this test.
 * Example: @Covers("APP-42/AC-01", "APP-42/AC-02").
 * Class and function references are additive. This annotation never selects tests.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Covers(vararg val tickets: String)
