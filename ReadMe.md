<p align="center">
  <img src="assets/toolkit-original-stokes.png" alt="Stokes, the Evoleq ToolKit cat, with a lambda and Stokes’ theorem" width="220" />
</p>

# Evoleq ToolKit

**The Art of Dynamic Composition** · Kotlin Multiplatform

How much of an application should you have to understand to change one part of it?

Evoleq ToolKit gives you a way to describe a piece of behaviour in its own terms, then compose it into a larger system. A component can work with an address. The application decides where that address lives, how it is stored and which actions may change it.

[Try the core](#try-the-core) · [Mathematical foundations](docs/MATHEMATICAL-FOUNDATIONS.md) · [Platform support](docs/MULTIPLATFORM.md) · [Releases](https://github.com/evoleq/toolkit/releases)

## From a field to a system

Suppose you have two lenses. One focuses on the shipping address of an order. The other focuses on the postal code of an address.

```kotlin
val postalCode: Lens<Order, String> = shippingAddress * addressPostalCode
```

The second lens has no knowledge of orders. You can use it again for a customer profile. The composition tells you exactly how a local operation reaches the larger state.

A lens also makes a promise. Reading a value and writing it back should leave the original state unchanged. A writer that silently normalises the postal code may break that law. Kotlin checks the types. The [laws and their tests](docs/CORE-ARCHITECTURE.md) tell you what else to check.

## Try the core

Here is a complete state transformation from the [public API test](toolkit-core/src/commonTest/kotlin/evoleq/toolkit/consumer/ConstructorImportsTest.kt). The computation carries a request through a change in state.

```kotlin
import evoleq.toolkit.core.state.KlState
import evoleq.toolkit.core.state.Return
import evoleq.toolkit.core.state.Update
import evoleq.toolkit.core.state.times

fun main() {
    val change: KlState<Int, String, String> = Update { it + 2 }
    val computation = Return<Int, String>("request") * change

    check(computation(5) == ("request" to 7))
}
```

The value stays `"request"`. The state moves from `5` to `7`. Both outcomes are visible in the result.

Run the core tests from the repository root with JDK 17 and Gradle 9.2.1, the versions used by [CI](.github/workflows/ci.yml).

```sh
gradle :toolkit-core:jvmTest :toolkit-core:jsNodeTest
```

## Explore by task

| I want to… | Start here |
| --- | --- |
| Focus a read or a write on part of a larger state | [Core](toolkit-core) · [Storage and memory](docs/STORAGE-AND-MEMORY.md) |
| Separate a change of state from the effect of dispatching a command | [Storage commands](docs/STORAGE-COMMANDS.md) · [Actions](toolkit-actions) |
| Describe an API independently of its HTTP adapter | [API](toolkit-api) · [Routing](toolkit-routing) · [Ktor](toolkit-ktorx) |
| Represent a graph and exchange a snapshot | [Graph](toolkit-graph) · [JSON adapter](toolkit-graph-json) |
| Separate the evolution of a system from its execution | [Evolution](toolkit-evolution) · [Runtime](toolkit-evolution-runtime) |

## Research

The [type algebra](docs/ARCHITECTURE.md) explores sums, products and composition of type constructors as Kotlin values. The [plugin model](docs/PLUGIN-COMPOSITION.md) separates dependency planning from loading and activation. Dynamic loading depends on the platform and runs with the host's authority.

For the design questions behind the implementation, see [storage composition](docs/STORAGE-COMPOSITION.md) and [action dispatch](docs/ACTION-DISPATCH-AND-STORAGE.md).

## Using a release

Check [release compatibility](docs/RELEASE-VERSIONING.md) and [Maven Central publication](docs/CENTRAL-PUBLISHING.md) for your version and target. A source tag alone does not establish artifact availability. Existing MathCat users can follow the [migration guide](docs/TOOLKIT-MIGRATION.md).

[Apache 2.0](LICENSE) · [Evoleq](https://evoleq.org/) · [Breed — human–AI collaboration](https://github.com/evoleq/breed)
