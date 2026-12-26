# Breed Lab UI 004.0.b · ToolKit multiplatform graph module

**Historical planning intent follows; current R1 amendment is recorded below.** At preparation,
no dispatch, implementation, merge or publication was authorized, and the next proposed start
was independent reviewer planning through INITIAL_GATE only. The [second-reply study](../../toolkit-serialization/src/commonTest/kotlin/evoleq/toolkit/serialization/graph/typed/extension-study.md) remains deferred indefinitely and is no prerequisite.

## Current R1 amendment · owner decision after parent review

Authority: owner feedback `d95da46a-6cae-401a-a022-672735120ddb`, incorporating accepted R1
(DONE revision 38 at ToolKit `67de483333c49e390fea8de83bba07baa4d6b93b`) into joint plan
`c27d5e33-30c1-4dca-9d14-231e37d0bace`. This amends the historical proposal.
Parent review `d07fb9c0-9173-4d2a-a946-738dddb8a48e` identified both
request-dependent removal failures and a conflict between retained compatibility callbacks
and the original blanket exclusion. This decision resolves that exclusion only for the existing
compatibility surface. It grants no further API expansion, merge or release.

### Required graph contract and composition boundary

- Legacy `Snapshot.of(elements, policy)` retains its callback, validates structure before invoking
  it on detached rows, and propagates policy exceptions. `Snapshot.remove(ids)` retains that
  compatibility behavior: after structural success its candidate uses the retained callback once,
  including empty removal. Ordered structural equality and hashing exclude policy; equal values
  do not promise equivalent policy effects or update outcomes.
- Explicit checked operations (`validateSnapshot`, `createValidatedSnapshot`, `removeValidated`
  and validated JSON decoding) isolate foreign retained callbacks and apply the explicitly supplied
  current host policy after structural success. `GraphDecision<E>` carries acceptance or a typed
  rejection; `ValidatedGraphResult<E>` separates structural failure, typed veto and successful raw
  structure. Policy exceptions propagate. The host chooses policy and owns provenance, candidate
  acceptance, publication and later revalidation; neither equality nor acceptance grants authority.
- Both removal paths share one rule: lexicographically smallest unknown ID, then first repeated
  known ID by its second occurrence when all requests are known, then first surviving dangling
  reference in row and reference order. No partial deletion or policy effect on structural failure.
  Preserve input ownership, single traversal of the caller request, expected O(V+E+K) work and
  O(K) request storage under ordinary hash assumptions, excluding string and policy costs.
  A private index groups request positions by ID. Its keys provide membership, and the
  second position of each repeated ID determines which duplicate appeared first.
  This costs one stored position per request and a list per distinct ID. A lazy scan
  of surviving references preserves their order. No public API or dependency changes.
- JSON v1 remains structural (`version`, `elements`, `id`, `refs`); it carries no policy,
  payload, vocabulary, provenance, scope or execution authority. Host bindings cannot authenticate
  swapped endpoints merely because their supplied metadata match.
- The existing typed payload boundary is separate from structural validity: `TypedElement` and
  `PayloadSnapshot` attach values by identity without changing structural equality or JSON v1.
  `Option.None` means no payload; `Option.Some(null)` preserves a present nullable payload.
  Containers are detached while opaque payload objects remain shared and caller-owned; no payload
  equality or serialization contract is introduced. Payloads confer no policy authority.
  Policy composition evaluates the same candidate in order,
  stops at the first rejection or exception, and uses the accepting policy as identity for stable
  pure policies; it does not compose provenance or commit effects.

### Separately approved companion work

The owner separately approved type-algebra reuse, Either/Option, Monoid, Cont, State and
the mathematical notation proposal during R1. The graph uses the existing Option for
typed payloads. Removal ordering needs none of these additional APIs. The notation
proposal remains a design document. The L1 measurement follow-up remains open.

### Removal regression evidence

On `67de483`, the shared removal path reported `z` for `[z, a]` and duplicate `b`
for `[b, b, z, a]`. Both must report unknown `a` before invoking any policy.
`RemovalOrderTest` reproduces the failure on that baseline and passes on the corrected
JVM implementation. It exercises both APIs, request permutations, competing failures,
single input traversal, atomicity and policy invocation counts. The operator also checked
all 1,555 requests of length zero through four over six IDs against an independent oracle
for both APIs. The previous platform results cover `67de483` only. Physical iOS ARM64
execution and interchange remain deferred under the owner's documented exception.

## Starting point and authority

Pin the reviewed [UI 004.0.a experiment](https://github.com/evoleq/toolkit/tree/7d3fd76be95196037e232e0add8650037bf57152/toolkit-serialization/src/commonTest/kotlin/evoleq/toolkit/serialization/graph) on top of ToolKit master 9434e6c8a95b7d82c020ea1da5d63177f6454ed0. Kotlin candidate 801b904. Breed UI prototype 64fbba06e4ac4bdcebacb151487b7c1926d82c50 remains separate. Treat the ToolKit planning branch as stacked until the owner decides integration. Before any run check remote heads, clean isolated workspace, AGENTS.md, compatibility matrix, build tools, budget and resource limits. Report drift before changing the baseline. No implicit rebase.

Apply the [Breed CSA policy](https://github.com/evoleq/breed/blob/64fbba06e4ac4bdcebacb151487b7c1926d82c50/docs/csa-policy.md) and pinned CSA Coding Manifest 0.2 with Kotlin and agent guidance supplied by the operator to both roles. Preserve private source boundaries. Supply exact source lines and one simpler alternative per consequential decision.

## Smallest useful delivery to plan

Propose an optional `toolkit-graph` KMP module under `evoleq.toolkit.graph`. All names here are proposals. Provide a pure commonMain structural model, commonTest contracts and two independent caller examples. Identify the minimum public surface by compiling an external consumer. Start from general/Snapshot.kt and general/Exchange.kt. Keep the existing experiments as characterization evidence. No wholesale promotion of test helpers.

- A finite collection pairs each unique nonblank opaque ID with an ordered list of existing IDs. Preserve duplicates in references, parallel relations, nested references, empty lists and cycles. Document enumeration order and equality. Snapshot inputs and outputs must not expose mutable aliases. Reject invalid construction and dangling updates atomically. Specify incoming reference queries and deletion semantics with complexity bounds.
- All entities can be referenced. A graph, arrow, label, comment, group or node is an application interpretation. Groups do not imply subgraphs. Keep containment, role constraints, geometry, styling, layout persistence and runtime authority outside the universal model. No Compose, IntelliJ, storage, network or platform types in the core.
- Compare a minimal validated factory with existing ToolKit result and composition contracts. Prefer explicit typed failures at public boundaries where callers need recovery. Justify exceptions, totality, deterministic order and capability boundaries. Check actual dependencies and test evidence before reusing Evolution, Store, Actions or optics. No speculative framework.
- Preserve structural JSON v1 interoperability using Kotlin serialization. Decide whether the codec belongs in an optional adapter or an existing module without creating cycles or forcing serialization onto every user. Keep versioned vocabulary and evidence separate. Unknown versions, mismatched revision, invalid references and malformed input need explicit tests. The host owns snapshot provenance. Swapping arrow endpoints while keeping both supplied bindings equal must never establish authenticity.
- Demonstrate a diagram and an equipment consumer. Retain Direct as the provisional reading example and Composed as research evidence. Keep local path validation independent from whole-document rules. A disconnected containment cycle preserves a valid local reading and fails global validation. Parallel supply p2 must never fall back to p1. No reader grants approval or execution rights.

## Gates and evidence

1. **INITIAL_GATE** — independent reviewer inventory, dependency and licensing evidence, public API alternatives, ownership of codec and validation, target gaps and cost estimate. Owner selects boundary and budget.
2. **PLAN_GATE** — agree on the smallest public contract, fixtures and regression oracle. Map settings.gradle.kts, compatibility/modules.json, CI, Gradle publications and smoke consumers. Resolve version and namespace constraints. Preserve history. Stop for explicit implementation approval.
3. **Implementation checkpoints after approval** — record actual red, green and refactor evidence for construction, mutation isolation, laws, error order and wire interchange. Keep old clients passing. Check both example consumers without role vocabulary in the structural artifact. Verify local publication and external resolution only when authorized.
4. **Verification and FINAL_GATE** — pin a single candidate and obtain independent source review, test evidence, consumer proof, CI and owner decision. Distinguish declaration, compilation, execution and cross-runtime exchange on JVM, JS IR Node, Wasm Node, Android host, linuxX64, mingwX64, macosX64, macosArm64, iosX64, iosSimulatorArm64 and iosArm64 device. The earlier six execution deferrals expire at the experiment boundary. Require suitable hosts or a fresh explicit exception for missing evidence. No merge or release implicit in acceptance.

Use one local build and one worker at a time, memory and disk preflight, bounded resources and pressure stop. Prefer existing CI receipts at the same revision. Measure operator, implementor and reviewer separately including model, provider, effort, transport, cached input subset, output, elapsed time, retries and missing data. Compare hidden assumptions and navigation as well as code size. Do not infer savings from one example.

Out of scope are the reply study, graph rendering, UI changes, the bridge, configuration editing, automatic approvals, Protobuf, schema migrations and publishing to registries.

## Carry-over evidence for preflight

[CI 51555121499](https://github.com/evoleq/toolkit/actions/runs/51555121499) passed on the second attempt. [Windows](https://github.com/evoleq/toolkit/actions/runs/51555121499/job/159336338005) ran the serialization test task. [Apple](https://github.com/evoleq/toolkit/actions/runs/51555121499/job/159345022151) reported the serialization macosX64Test task as SKIPPED. Require actual test reports on compatible hosts. None of the six deferred wire probes can be inferred from that workflow.

## L1 follow-up: validated snapshot indexing

Measure duplicate identity-index creation in fresh validated snapshots before proposing an
optimization. Compare the smallest reuse of the validated index against current construction
costs and ownership guarantees. Preserve isolation from foreign legacy policies: structural
projections and host-selected validation must never acquire or execute another snapshot's
retained policy. This is a measurement follow-up only; no L1 implementation is included.
