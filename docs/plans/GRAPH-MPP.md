# Breed Lab UI 004.0.b · ToolKit multiplatform graph module

**Prepared only. No dispatch, implementation, merge or publication authorized.** The next authorized start would be independent reviewer planning through INITIAL_GATE only. The [second-reply study](../../toolkit-serialization/src/commonTest/kotlin/evoleq/toolkit/serialization/graph/typed/extension-study.md) is deferred indefinitely and is no prerequisite.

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
