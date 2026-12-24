# Flat graph comparison · UI 004.0.a

Test-only candidate on ToolKit `9434e6c8a95b7d82c020ea1da5d63177f6454ed0`.
Breed observations at `64fbba06e4ac4bdcebacb151487b7c1926d82c50` are source readings.
Local Breed refs for PR #15 (`3cbed16`), IDEA graph (`6eafbed`), replay (`b6389f4`) and UI 004
(`91158d3`) are ancestors of that pin. No remote freshness or host verification is implied.

## Recommendation for the owner

Prefer **A with identified dependencies** for these two consumers. A plain annotation alone
cannot express the directed challenge or supersession. One shared `Dependency` rule covers both,
and neither adapter needs its own incidence, traversal or deletion logic. For simple comments A
avoids allocating, naming and eventually removing a separate source node.

The reviewer's initial preference, **B**, gives every relation the same two-ended shape.
It removes A's two special endpoint checks and can address the challenge itself if the vocabulary
allows it. Reconsider B if either consumer needs that further level or independently meaningful
source nodes. Both models support label identity, ownership and placement. Neither permits a
direct link to a label. The owner decision and any production module adoption remain open.

## Trace for a reviewer

* [ComparisonTest](ComparisonTest.kt#L71) attaches to one approval occurrence or parallel supply.
  Rename one label, move desk from 25 to 80, keep archive at 65, compare unrelated JSON and
  reverse the disjoint edits. [Scene](Scene.kt#L29) joins by graph, element and view. A hit includes
  label and owner. Breed's GraphDesignPreview.kt 59–60, 284–294 couples one string and hit to the edge.
* [Directed dependency](ComparisonTest.kt#L122) queries both directions of a challenge or supersession.
  Removing the first attachment alone breaks a reference. Removing the relation too keeps the
  later attachment and original edge. [GraphContractTest](GraphContractTest.kt) covers scopes,
  separate containment and membership, aliasing, strict replacement, retired IDs and cycles.
* [Closed view](ComparisonTest.kt#L152) isolates another failure. Removing the edge and labels is
  structurally valid here. Clearing text and desk still leaves the archive anchor. [Deletion](Scene.kt#L71)
  checks generation, revisions and exact view set, validates edits, subtracts only named references
  and checks the join. A host must supply a trustworthy inventory. Two equally incomplete inputs
  cannot establish completeness. No commit occurs.
* [BreedProjectionTest](BreedProjectionTest.kt) separates definition, observations and replay prefix.
  [BreedProjection](BreedProjection.kt) checks occurrence support against a single step's ordered
  evidence. Unknowns stay separate. A synthetic gate takes independent current facts. The scene
  cannot authenticate history or authorize execution. Compare Breed DemoGraph.kt 38–65,
  ReplayProjection.kt 91–126, LocalMissions.kt 65–81 and Cooperation.kt 224–236, 293–325.
  The pump vocabulary constrains equipment direction. Operating policy stays external.

## Same task, different work

Counts below are additions to the same base topology. References count endpoint slots only.
Text, evidence, labels and views have identical work in both fixtures.

| Change or obligation | A · ordinary arrows | B · arrows as endpoints |
| --- | --- | --- |
| One attachment | One Annotation, one target | One note node and one Arrow, two ends |
| Two attachments plus directed comparison | Three records, four references. Dependency needs two annotations | Five records, six references. The third Arrow uses two arrows |
| Read or validate | Annotation has no source. Check annotation → arrow and dependency → annotations separately | One arrow rule allows nodes and arrows. Readers must handle cycles and consult the supplied vocabulary |
| Delete relation and first attachment | Two explicit IDs | Two IDs leave the source node. Removing it too requires a third explicit ID |

One test module, no added dependency. For either path inspect the same five files beyond the test.
[Consumers](Consumers.kt) supplies two vocabularies and one shared attachment adapter. B derives
a source ID under `note/` and must reject collisions. [Graph](Graph.kt) defines flat inputs and
the validated boundary. [Structure](Structure.kt) separates identity, references, kinds and domain
rules. A's two extra record kinds share incidence and traversal through `ends`. Neither consumer
implements its own traversal. B removes those special cases but widens valid endpoint shapes.
[Scene](Scene.kt) and [Exchange](Exchange.kt) share the same validation for both. JSON v1 requires
explicit fields including null events, group flags and retired IDs. Ordered lists retain duplicates
until validation. Byte comparisons cover the fixture writer, without a canonicalization claim.

Expected hash-based construction, full batch validation and copying are linear in records (including
retired IDs), references and vocabulary. Lookup is expected constant time. Incidence scans all
records. Traversal visits reachable references with a work queue. Scene validation and copies add
all text, view and anchor records even on a single edit. Neither model maintains a reverse index.

The operator measured JVM JSON for topology alone, with two nodes, one edge and 256 attachments
(`a1` through `a256`). Counts include the three base records. The additional 256 records in B
are the note nodes created by this adapter.

| Consumer | A records | B records | A bytes | B bytes |
| --- | ---: | ---: | ---: | ---: |
| Breed | 259 | 515 | 30,504 | 59,984 |
| Pump | 259 | 515 | 29,731 | 59,211 |

These sizes depend on the fixture, IDs and encoding. Latency, memory and human effort are unmeasured.

## Evidence and outstanding gates

The operator used clean exports of the pinned ToolKit checkout with JDK 21 and Gradle 9.8.0.
On JVM red, ten existing tests passed and all 16 new tests failed at runtime with
`NotImplementedError` from the stubs. The three test files stayed byte-identical. Six files
replace the stub contracts. `Snapshot.model` disambiguates exchange even before any attachment.

Green covered the nine Kotlin files in this directory. The operator verified SHA-256
`5207200ae75f06c1e5dd736bc2f163ff97acc3a2d1ba6cd64db7994999dc5c28`
(`export LC_ALL=C; sha256sum *.kt | sha256sum`). Each executed `:toolkit-serialization` task
below passed all 26 tests including the 16 graph tests, with zero failures, errors or skips.
The redundant `else` warning in [Structure](Structure.kt#L96) remains in the tested source.

All eleven targets are mandatory and declared in [the module](../../../../../../../build.gradle.kts).
Candidate compilation and execution are separate evidence.

| Target | Compiled | Executed |
| --- | --- | --- |
| JVM | yes | `jvmTest` 26/26 |
| JS IR | yes | `jsNodeTest` 26/26 |
| wasmJs | yes | `wasmJsNodeTest` 26/26 |
| linuxX64 | yes | `linuxX64Test` 26/26 |
| Android SDK 36 | yes | `testAndroidHostTest` 26/26, host only |
| mingwX64 | pending | Windows pending |
| iosX64 | pending | simulator pending |
| iosArm64 | pending | device pending |
| iosSimulatorArm64 | pending | simulator pending |
| macosX64 | pending | matching host pending |
| macosArm64 | pending | matching host pending |

A separate external operator probe round-tripped four JVM-produced JSON fixtures (A/B × Breed/pump)
byte-for-byte on JS, Wasm, Linux and Android host. Each reader passed four additional tests,
excluded from the table. Other producer directions and the six pending targets remain unverified.
No target exception is assumed.

Before adoption require the remaining KMP and exchange checks, independent JVM and portable
consumers via local substitution, resolved variants and transitives, duplicate class and plugin
packaging checks, license notices, same-release compatibility and both release smoke checks.
Core exposes new vocabulary.
A dedicated module adds release, manifest, CI and smoke work. Strict edits can fail on absent
keys, unlike UpdateAllBy or UpsertAllBy. Total lenses miss coupled references. Typed failures
retain a problem and key. Static DTOs need no registry. Pure checks need no dispatch or storage.

Keep Breed's writer and host transitions. CreateGraphGroupTest, DetachNodeTest, FixedGroupBoundaryTest,
GraphLayoutStoreTest and GraphPositionEvolutionTest document receipts, rollback, retry, frames,
legacy reads and cancellation. Future gates include lossless schemas 1–4 (absent versus Free,
hidden or unavailable groups, titles, dp, unrelated entries), atomic switching and recovery,
provisional position behavior, draining and disposal. Measured outlines, Tail/Body/Tip, local anchors,
tangents, corners, degenerate paths, polylines, renderer and gesture reuse remain design checks.
