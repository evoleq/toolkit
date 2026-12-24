# Generalized C · UI 004.0.a

For a reader deciding where a new relationship belongs, start with the
[owner decision](../CComparison.md#owner-decision-after-the-comparison)
(lines 6–24). This is an isolated commonTest experiment on ToolKit
`0a06f23bd681128285170ea765ead7dcab098798`. A, B and C remain separate.

## What has identity?

[Snapshot.kt](Snapshot.kt#L3-L35) represents one finite set E of opaque,
nonblank IDs and one total function r: E → List(E). IDs are unique across
the document. A caller can qualify them as `left/x` and `right/x`. The
kernel assigns no meaning to the slash. Input row order survives export
for convenience. Only tuple positions carry structural order.

| r(e) | Reading |
| --- | --- |
| `[]` | Primitive. An absent ID returns `null` instead. |
| `[x]` | e directly refers to x. The association has no additional ID. |
| `[s,t]` | By convention e is a directed arrow from s to t. Parallel arrows have distinct IDs. |
| `[b,a,b,d]` | Order and repetition survive. The application defines the meaning. |

A set of targets would lose repetition and direction. A pair alone would
require an extra source for a direct attachment and another representation
for longer tuples. If an association must be removed while both endpoints
survive, give it its own binary element. Use direct references for an
attachment intrinsic to its source. Every ID can occupy any position.
`referringTo` returns each referring ID once across all positions. Inspect
its tuple for direction, position or multiplicity.

## Trace two interpretations

* [Diagram](InterpretationTest.kt#L8-L76). The same parent is the target of
  `route` and the container in `contains`. The arrow `comparison` connects
  those two arrows. Removing `membership` leaves containment and route
  intact. Follow `reply → note → label → route`. Removing the label and
  its independent link fails because the note still targets the label.
* [Diagram policy](Diagram.kt#L5-L39). This example assigns one role per
  live ID and ignores unused entries. Only containment records contribute
  to the single-parent forest. Reclassifying the reverse route as containment
  creates a cycle and fails even on reload. A label requires exactly one
  ordinary arrow owner. [Text and per-view positions](InterpretationTest.kt#L78-L91)
  change independently by ID.
* [Pump](InterpretationTest.kt#L93-L109). A sparse type map interprets two
  equal tuples as supplies. The inspection selects p2 by ID. Removing p2
  alone fails. Removing it with the inspection preserves p1. This example
  checks identity and references only. It supplies no operating rules.

## Validation and cost

[Construction and removal](Snapshot.kt#L13-L40) copy tuples, reject duplicate
IDs before overwrite, then check every position against the full index.
Forward references, self-reference and cycles work without recursive loading.
Removal requires known IDs and validates the survivors as one batch with
the original policy. No cascade occurs. Rejection throws
`IllegalArgumentException` and leaves the previous snapshot unchanged.

Reader and policy copies include nested lists. The caller must supply
stable inputs and a pure policy with stable captured data. Use `require`
to veto a candidate. Other exceptions propagate unchanged. Copies cannot
prevent external side effects or freeze a closure. [SnapshotTest.kt](SnapshotTest.kt#L9-L81)
exercises these boundaries, including attempts to mutate detached lists.

[JSON v1](Exchange.kt#L7-L22) carries only an ordered list of ID/refs rows
and a version. Decode checks the version and calls the same factory.
Malformed JSON and unsupported versions fail with `IllegalArgumentException`
([wire cases](SnapshotTest.kt#L83-L95)). Supply the policy again on reload.
Omitting it accepts any structurally valid document.

With ordinary hash collections, construction and removal take expected
O(|E| + total tuple length) time and space plus policy work for valid inputs.
Reading one tuple copies its entries. Reverse lookup scans the document.
The diagram policy follows parent links iteratively and skips verified paths.

Compared with [CGraph.kt](../CGraph.kt#L7-L37) and its
[resolver](../CGraph.kt#L88-L120), a new role needs no record kind or
resolver branch. Readers now need the external vocabulary to understand
positions. A fixed domain can benefit from C's named fields and typed errors.
No historical ID retirement, scope enforcement, saved-view checks, host
authorization, migration or publication is provided here. The host must
check all affected content and views before committing a deletion.

## ToolKit sources and evidence

At the pin, `toolkit-serialization/build.gradle.kts` lines 1–35 supplies
the plugin and commonTest JSON dependency. Under `src/commonMain/kotlin/evoleq/toolkit/`
and the matching commonTest tree, `serialization/Serializers.kt` lines 6–29
and `serialization/SerializersTest.kt` lines 11–43 cover class registration.
Two fixed wire types use generated serializers directly. In `toolkit-core`,
`core/collections/CollectionWriters.kt` lines 34–67 and commonTest
`collections/CollectionWritersTest.kt` lines 24–51 cover keyed replacement
and upsert. Neither checks surviving references. Reusing the factory for
removal avoids a second validator, registry, writer or runtime abstraction.

Operator JVM red on a clean export of the pin plus the four original files
ran 53 tests. All 40 existing tests passed and all 13 new tests failed at
runtime with `NotImplementedError`. No compiler or infrastructure failure.
With `export LC_ALL=C` in this directory, the red `sha256sum *.kt | sha256sum`
was `094ee51b651d8269ad79b0301d318a488d6e89468478876bf0174b90973377d6`.
The unchanged `sha256sum *Test.kt | sha256sum` is
`f8b48410b7ad4a0c85389b7c7d41c6f002b435cf6f7916f7241f9ecb6596fd7a`.

The operator verified both test files were unchanged for green. The Kotlin
digest (`sha256sum *.kt | sha256sum` under the same locale) was
`57ca40ddfd6a7ae553450eea93b9ded4d8ed5edaf92030a45de8b8e2d0b1c60a`.
JVM, JS IR Node, Wasm Node, Linux x64 and Android Host each compiled and
ran all 53 tests. All 53 passed on each target with no skips.

Two separate operator probes supplement those counts.

* On all five targets, the operator checked every document over three fixed
  IDs with tuple lengths 0–2. Each ID has 1 + 3 + 9 possible tuples, giving
  13³ = 2,197 documents. Checks covered reverse lookup, one bijective
  renaming combined with input reversal, whether removing the first ID
  left all references resolved, and preservation of the original snapshot.
* The four other targets decoded and re-encoded one JVM JSON fixture with
  Unicode and repeated tuple entries byte for byte.

Android coverage is host-only. Six declared targets remain unverified
(`mingwX64`, `iosX64`, `iosArm64`, `iosSimulatorArm64`, `macosX64` and
`macosArm64`). These local results establish only the cases exercised.
Independent consumer integration, migration and module adoption remain open.
Earlier A/B/C size measurements do not measure this model.
