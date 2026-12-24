# Typed readings · UI 004.0.a

Test-only comparison on ToolKit `20cd675b7421c8428a1b219d3b5d60625adb06ad`.
The application pairs a policy-free [snapshot](../general/Snapshot.kt) with
its trusted binding and an external [interpretation](Contracts.kt#L5-L19).
Structural v1 carries no binding. The host must associate the correct snapshot
with its document and revision. Structural rejection still throws at
construction or decode. No reader parses exceptions.

[Context](Context.kt#L19-L46) copies scopes, assignments and the ordered prefix
on capture and export. The binding selects fixed diagram or equipment rules
at version 1. Replay needs the original pair and prefix, including repeats
and unknowns. Check binding, supported vocabulary, explicit scope, existence,
unique assignment, recognition, expected role, arity, then immediate references
in order. Only visited IDs matter locally. A terminal endpoint needs a valid
role and arity. Its own references are outside the path.

## Trace the same fixtures

| Case | Local | Whole diagram | Combined |
| --- | --- | --- | --- |
| note → label → route | route from child to parent | Valid | Both observations |
| Same tuples, route is CONTAINS | WrongRole at OWNER | WrongRole at OWNER | Local rejection |
| Unrelated x ↔ y containment | Same directed owner | Cycle(x) | Cycle(x) |
| Comment on parent graph | Expected LABEL | Valid | Local rejection |

[Validation](Validation.kt) visits live IDs in Kotlin string order, checks
duplicate parents in containment record order, then walks sorted children
until the first repeated ID. Only CONTAINS contributes to the forest.
The combined read uses one context, local first. Construction and copying
of validated results are private. These are observations only. Breed retains
all actor, phase, revision, target and feedback checks. No result authorizes
approval, execution, mutation or deletion.

[ReadingTest](ReadingTest.kt) also asks which parallel supply was inspected.
Both readers follow inspect → p2 → (pump, tank). RETURN on p2 must reject at
SUPPLY even with a valid p1. [DiagramTest](DiagramTest.kt) separates local
and global failures. [SequencingTest](SequencingTest.kt) covers identity,
regrouping, call order and untouched rejection. [Reading.then](Contracts.kt#L54-L57)
follows [Check.then](../Graph.kt#L38-L49). Historical Problem/Ref and
toolkit-result's message, exception and HTTP failures cannot carry these
diagnostics directly.

## Source counts for the reader

Count variant-specific functions and calls between them, excluding shared
checks, constructors and test helpers. These are static counts.

| Task | Direct functions / calls | Composed functions / calls |
| --- | --- | --- |
| Owner or wrong role | 1 / 0 | 4 / 3 |
| Reply including owner path | 2 / 1 | 5 / 5 |
| Supply | 1 / 0 | 3 / 2 |

* [Raw access](../general/InterpretationTest.kt#L78-L109) has two unchecked
  unary reads, one per consumer. It stops at label or pipe ID. Completing
  the owner query requires two unary positions, ordered endpoints and the
  external role rules. Raw access has no matched typed rejection.
* [Direct](Direct.kt) and [Composed](Composed.kt) each add one reader file
  to Contracts, Context and the existing Snapshot. Add Validation for the
  combined query. Both callers use named fields, zero tuple positions and
  zero adapters. Both call `row` and `rowWithReferences` in Context. The note
  visits five IDs, reply six and inspection four. Each reply adds one lookup
  and delegates ownership unchanged. Composed reuses readComment and adds
  three intermediate types across the two consumers and one continuation.
* Separately count fixture setup in FixturesTest and the two codecs for replay.
  Context preparation is linear in scopes, assignments and prefix with ordinary
  hash maps. Each lookup copies the inspected tuple. Global work includes
  copying all rows, sorting IDs and children, and scanning rows, references
  and parent paths. For N rows and R references expect O(N log N + R) time
  and O(N + R) temporary space with fixed roles and ordinary hash costs.

Post-red implementation took roughly five minutes of elapsed role time.
Role receipts cover the experiment as a whole. Separate timings and
operator effort per variant are unavailable. These static counts
do not establish reduced effort or justify adoption.

## Operator evidence

JVM baseline 53 passed. The operator verified the isolated red export,
76 executed, 56 passed including three characterizations, 20 runtime
`NotImplementedError` failures, no skips, compiler or infrastructure errors.
Under `export LC_ALL=C` in this directory, `sha256sum *.kt | sha256sum` gave
`bcf516cb9011e3286c6db2d43c4ce0ecfeb9d3b7e0cecd6d70abedb37a4c99e4` at red.
The five frozen files still give `sha256sum *Test.kt | sha256sum` =
`c3eb2ea5a59f03522e880598524c5842f6f3989bfb8c6ba05f5fef5870bd0603`.
At operator checkpoint `6bac334`, `sha256sum *.kt | sha256sum` gave
`84889c9ee6b4ef1fe26d11864d4abb26196a0b8582539bb2d75217d309e12e45`.
The operator reported 76/76 passing on JVM, JS IR Node, wasmJs Node and
Android host. On linuxX64, 63/76 passed. Nine casts from LabelSubject to
NoteOnLabel failed and four expected OWNER rejections returned Read(LabelSubject).

At the operator's suggestion, the only Kotlin change removes `inline` from
`Reading.then`. The cause remains unknown. The new Kotlin digest is
`53421cae586ee7df207ca4c078e8a62f8a2d6566de89ecad6484ba9bdec17a94`.

### Verified checkpoint `801b904`

The operator verified the correction with frozen tests. All 76 tests passed
on each of JVM, JS IR Node, Wasm Node, Linux x64 and Android Host, with no
skips. Android evidence is host execution. No compiler cause has been established
for the earlier Linux failures.

A separate exchange probe passed on each of these five targets. It used
JVM-generated structural and external JSON pairs for the diagram with an
ordered prefix and for equipment. Checks covered re-encoding, typed results
from both readers and the external interpretation. These results are separate
from the 76-test counts.

All eleven targets are declared. Gradle test compilation succeeded with test
KLIBs for mingwX64, macosArm64, macosX64, iosX64, iosSimulatorArm64 and iosArm64.
The mingwX64 and macosArm64 tasks were up-to-date from an interrupted build.
Execution and exchange remain unverified on these six targets. Compilation
alone establishes neither.

## Independent comparison and limits

The supplied independent, read-only Breed comparison on `801b904` found no
blocking source contradiction. For these two uses it favored Direct with the
shared Context and separate global validation. Composed requires more
navigation but reuses `readComment`. Retain it for comparison. No reduction
in reasoning time or total effort has been established.

The host must bind the actual snapshot to its document and revision identity.
A reversed route passes with the same binding. The binding alone does not
establish snapshot correspondence. Local results remain path-specific. Global
validation is separate, and neither grants execution authority.

## Round 34 owner decision

Direct is the provisional reference. Composed remains available for comparison.
The owner deferred execution and exchange on the six outstanding targets
for this experiment only. Production and release readiness remain open.

The [extension study](extension-study.md) awaits owner approval.

### Separate cross-runtime probe

In the same test package use the imports from [ContextTest](ContextTest.kt).
On JVM export two UTF-8 strings from
`val c = fixture(prefix = listOf("transfer", "unknown", "transfer"))`.
Use `c.snapshot.encode()` as structural and
`Json.encodeToString(c.interpretation())` as external. Transfer those exact
strings to each receiver and run the following separately from the 76 tests.

```kotlin
val input = Json.decodeFromString<Interpretation>(external)
val replay = Context(Snapshot.decode(structural), diagram, input)
assertEquals(structural, replay.snapshot.encode())
assertEquals(external, Json.encodeToString(replay.interpretation()))
assertEquals(listOf("transfer", "unknown", "transfer"), replay.interpretation().prefix)
for (reader in listOf(Direct, Composed)) {
    val result = reader.readValidatedNote(replay, "note").observed()
    assertEquals(expectedNote, result.note)
    assertEquals(diagram, result.diagram.binding)
}
```
