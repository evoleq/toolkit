# UI 004.0.a.1 · Direct comments and independent arrows

Test-only alternative C on ToolKit `ac68d0a`. The [A/B comparison](README.md) remains
unchanged. The owner selected generalized C for further planning.

## Owner decision after the comparison

Both a comment and a graph are interpretations of an addressable element.
The application supplies their meaning. A direct reference can attach an
element to a subject. A relationship that needs independent identity uses
an identified arrow. Labels and graphs can be endpoints when allowed by
the applicable rules.

For example, one element can occur as the target of an arrow and as the
owner of a collection through explicit containment relations. Use the same
identity in both roles. Keep group membership distinct from graph containment.
Keep graph scope explicit so equal local IDs remain distinguishable.
The interpretation defines which relations count as containment and which
invariants apply. A group remains a special node in the editor.

This decision describes the next design. The measured fixture below still
uses Comment, GraphRef and explicit graph lists. Its local and direct-child
resolution checks establish the tested scope. They do not establish a
universal restriction or verify a generalized implementation.

## Original comparison and recommendation

Prefer **C** for planning if comments on labels and graph endpoints belong in
scope. Only C supports both directly. It keeps A's record count for simple
comments and gives a challenge or supersession its own addressable arrow.
The cost is two ways to express a relationship and a wider set of references
for readers and domain policies to check.

Prefer **A** if the two original consumer workflows suffice. It has narrower
rules and the smallest JSON in these probes. Prefer **B** if every attachment
needs its own identity and a source that can survive detachment. B uses a
uniform arrow query at the cost of an extra node per comment in these fixtures.
Neither current A nor B covers direct label or graph endpoints.

## What has identity?

A [Comment](CGraph.kt) has one local identity, a type and one direct subject.
Its text and optional event occurrence live in [Content](Scene.kt). A reference
contains only a graph ID or a scoped element ID. Renaming a label, editing a
comment or moving an anchor leaves every reference unchanged.

A reply to the comment can target its ID. There is **no separate ID for the
fact that the comment concerns that subject**. A separately addressable
association takes an ordinary arrow ID with the comment as its source.
[The independent link test](CStructureTest.kt) adds such an association to a
child graph. Removing it and its reply leaves the comment on its original
label. C always requires a primary subject. Adding an arrow to that same
subject would duplicate the association and deleting the arrow would still
leave the direct reference. A detachable primary attachment needs another
representation.

## Trace the comparison

1. [CComparisonTest](CComparisonTest.kt) puts a justification and review on
   one approval, or two inspections on the first of two parallel supplies.
   The return pipe is independent. A directed arrow goes from the review to
   the justification or from the later inspection to the earlier one.
   Incoming incidence includes both direct comments and incoming arrows.
   Outgoing incidence reports arrows with an explicit source. Follow a
   comment's subject through its record or the dependency walk.
2. [checkC](CGraph.kt) copies lists, checks a single-parent forest and unique
   live and retired keys, then resolves forward references. Elements are local.
   A graph endpoint names the containing graph or one direct child. It never
   grants access to child elements. Graph references end the dependency walk.
   Element cycles terminate by visited identity. A group can have arrows.
   Its flat membership records create neither incidence nor graph ownership.
   Labels have one local arrow owner. Membership IDs cannot be endpoints.
3. [CConsumers](CConsumers.kt) adapts the two existing [vocabularies](Consumers.kt).
   Structural validation alone permits the comparison arrow to target a pipe.
   The supplied rules reject that target. These fixtures name only node,
   comment and arrow types. Label and graph examples exercise the structural
   contract separately. A caller can supply a different pure policy, including
   stricter same-subject or ordering checks. No approval or operating decision
   follows from topology. The policy sees detached lists on construction,
   reload and removal. Its own captured state must remain stable.
4. Removing the earlier comment alone leaves a dangling arrow. Removing both
   retires both IDs and preserves the later comment. Removing a label can
   also strand a direct comment. After structural removal, [checkReferences](CExchange.kt)
   still rejects surviving text or a closed view's anchor. This check covers
   only supplied documents. The host must establish complete, current inventory
   before committing. C omits the A/B scene editor, inventory transaction,
   general replacement, graph deletion, rendering and migration.

## Cost for the same change

| Added work | A | B | C |
| --- | --- | --- | --- |
| One comment | 1 annotation, 1 end | 1 note node + 1 arrow, 2 ends | 1 comment, 1 end |
| Two comments and a comparison | 3 records, 4 ends | 5 records, 6 ends | 3 records, 4 ends |
| Remove first comment and comparison | 2 IDs | 3 IDs including note | 2 IDs |
| Address the comparison | No | Arrow, subject to policy | Arrow, subject to policy |
| Direct label or graph target | No | No | Explicit typed reference |

A has the narrowest endpoint rules and a separate dependency kind. B gives
every relation two ends and uniform incidence. C avoids a synthetic source
and A's special comparison kind. Readers still distinguish two incidence
shapes, handle cycles and resolve graph scope. C reuses [Graph](Graph.kt)
values and failures, [Scene](Scene.kt) data and fixture rules. A/B's private
resolver and codec assume their own record shapes. C pays for a separate
resolver, a small join check and a versioned topology codec. Static serializers
and pure checks require no registry, effects or new dependencies.

With hash lookup, validation and batch removal are expected linear in records,
references and scopes plus policy work. The snapshot keeps a dependency index.
Copies for policy and readers add linear work. Incidence scans arrows and,
for incoming queries, comments. The iterative walk follows reachable references.
No latency, heap or effort comparison has been measured.

## Matched topology sizes

Use `internal fun cMatchedProbeJson(pump: Boolean): String` in
`evoleq.toolkit.serialization.graph`. Pass `false` for Breed and `true` for pump.
Each produces topology alone under `main` with `from`, `to`, `edge` and
`a1` through `a256`. The original `cProbeJson` retains descriptive test IDs.
The operator confirmed both 256-comment outputs matched the full probes.
The table gives JVM JSON sizes in UTF-8 bytes for two nodes and one approval
or supply arrow with varying numbers of attachments. It excludes text and views.

| Consumer | Attachments | A bytes | B bytes | C bytes |
| --- | ---: | ---: | ---: | ---: |
| Breed | 0 | 404 | 404 | 438 |
| Breed | 1 | 520 | 632 | 559 |
| Breed | 256 | 30,504 | 59,984 | 32,073 |
| Pump | 0 | 399 | 399 | 433 |
| Pump | 1 | 512 | 624 | 551 |
| Pump | 256 | 29,731 | 59,211 | 31,300 |

At 256 attachments A and C each have 259 records and B has 515. For both
consumers C uses 1,569 more bytes than A and 27,911 fewer than B. Even the
empty attachment case costs C 34 extra bytes. C v1 uses required lists per
kind and tagged references. A/B use one discriminated record list. These
results depend on the IDs and codecs. The experiments offer no migration
guarantee.

## Operator evidence and limits

The operator confirmed JVM red on the pin with 26 existing passes and 12 new
runtime failures from `NotImplementedError`. Both red test files are unchanged.
[CBoundaryTest](CBoundaryTest.kt) adds two checks after red for policy and
reader isolation, removal and the matched IDs.

The operator verified the graph package on ToolKit
`ac68d0a0aacb49b1b9162635e97f50b92085657e` with Kotlin file digest
`22e0fd32db0d6ef875df29b37213e9ce6454866880cf51ab5de1a5ed1edd570e`
(`export LC_ALL=C; sha256sum *.kt | sha256sum`). Each task compiled and
executed all 40 tests, including 14 for C, with no skips. The first offline
JS attempt stopped at Yarn dependency resolution before tests. The online
retry passed.

| Target | Compiled | Executed in toolkit-serialization |
| --- | --- | --- |
| JVM | yes | `jvmTest` 40/40 |
| JS IR on Node | yes | `jsNodeTest` 40/40 |
| Wasm on Node | yes | `wasmJsNodeTest` 40/40 |
| Linux x64 | yes | `linuxX64Test` 40/40 |
| Android | yes | `testAndroidHostTest` 40/40, host only |

In a separate exchange probe JS, Wasm, Linux and Android host each validated
and re-encoded five JVM-produced C examples byte-for-byte. These covered both
small fixtures, both 256-comment fixtures and a nested graph with a label,
comment and reply. Other producer directions remain unverified.

All eleven KMP targets remain mandatory. Compilation and execution are still
open for mingwX64, iosX64, iosArm64, iosSimulatorArm64, macosX64 and macosArm64.
The examples share a test module. Independent consumer integration, packaging,
compatibility, host behavior and migration remain open. The model decision
grants no production or module adoption.
