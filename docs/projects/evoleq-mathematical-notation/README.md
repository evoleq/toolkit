# Evoleq Mathematical Notation

**Status — proposed, independent of Breed Lab UI 004 and ToolKit releases.** No implementation or distribution approved. Repository and owner to be decided.

## Aim

Let authors type and read symbolic composition directly, without backticks. Measure whether this reduces visual noise while retaining navigable, reviewable Kotlin. Use ToolKit as a consumer. Keep algebraic semantics in ordinary tested functions.

| Proposed spelling | Meaning | Example type |
| --- | --- | --- |
| `m >>= f` | bind | M A × (A → M B) → M B |
| `f >=> g` | left-to-right Kleisli composition | (A → M B) × (B → M C) → (A → M C) |
| `f <$> m` | map | (A → B) × M A → M B |
| `mf <*> ma` | applicative application | M (A → B) × M A → M B |

M denotes a fixed constructor in this sketch. For example, fix the answer type R in Cont<R, A>. The symbols are proposals, not accepted Kotlin syntax. Bind sequences a computation with an arrow. Kleisli composition produces an arrow. Confirm the intended instance explicitly for two-sided Either.

## First decision — presentation or source syntax?

1. Prototype one reversible IDEA editor projection for `>>=` and `>=>`. Store ordinary Kotlin. Resolve the actual symbol before projecting. Typing, selection, undo, paste, rename, debugging and screen readers must preserve meaning. Provide a plain-text view. Compare the same file with the plugin disabled.
2. If literal symbols in saved files are essential, separately assess a distinct source format with a parser, deterministic Gradle translation before Kotlin compilation, IDE support and source mapping. Specify precedence, associativity and conflicts with existing tokens first. Never rewrite strings or comments via global substitution.
3. Consider compiler maintenance only after measuring the other approaches. Kotlin defines a fixed operator vocabulary. KSP alone cannot introduce grammar. See [operator conventions](https://kotlinlang.org/docs/operator-overloading.html) and [compiler plugin stages](https://kotlinlang.org/docs/custom-compiler-plugins.html).

## Acceptance experiment

Use the same OK/Cancel calculation with named functions and symbolic rendering. Preserve value, effect order and cancellation. Check nested and parenthesized expressions, overloaded calls, comments, strings and unresolved code. Reject ambiguous mappings. Verify source positions for diagnostics and breakpoints. A clean checkout must build reproducibly on CI. The editor-only trial must leave a byte-identical file when toggled.

Counterbalance presentation order. Record correct predictions, elapsed time, navigation, corrections and subjective readability. Measure agent input, cached input, output and operator time separately where available. Keep observations distinct from claims about causation. Stop if presentation changes semantics or obscures review. Seek a human decision before any prototype, parser, new repository or publication.
