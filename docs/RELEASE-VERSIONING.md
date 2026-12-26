# Versioning and compatibility — initial implementation

ToolKit currently uses **one repository SemVer version for all publishable ToolKit modules**. The KSP test fixture is explicitly non-publishable. Runtime and build-time project dependencies are declared by Gradle and mirrored in [compatibility/modules.json](../compatibility/modules.json). Independent module versions, a cross-repository compatibility resolver, API/ABI checking and wire-compatibility claims are **not implemented** here.

## Local use

~~~bash
python3 -m unittest discover -s scripts/tests -v
python3 scripts/release.py validate
python3 scripts/release.py plan --output build/release-plan.json
gradle verifyReleaseCompatibility
gradle planRelease
~~~

The two Gradle tasks are adapters to the same standard-library release planner. planRelease writes build/release/plan.json. No command above tags, publishes or modifies Git history.

Use -PreleaseVersion=0.2.0 (or RELEASE_VERSION=0.2.0) to set the common Gradle artifact version explicitly. Untagged developer builds default to 0.0.0-SNAPSHOT; the Gradle build does **not** silently infer an artifact version from unverified working-tree tags.

## CI release policy

The existing CI tests JVM, JS, Wasm, Linux and Windows native, and compiles Android and iOS targets (macOS tests also run). The SemVer workflow only proceeds after the **whole CI workflow** succeeds for the current master commit. It additionally reruns the release planner tests, validates the module manifest, and creates a plan.

- Changes under module src/*Main/, module build.gradle.kts, common build/Gradle configuration, or the compatibility manifest are package-relevant. Other changes (docs, tests, workflow files) do not by themselves create releases.
- A reachable vMAJOR.MINOR.PATCH tag is the base for the next version. feat: increments MINOR; BREAKING CHANGE:/feat!: increments MAJOR, or MINOR while 0.x; other package-relevant changes increment PATCH. A new repository starts at v0.1.0. Conventional Commit messages describe intent, **not a proof of compatibility**.
- Changed modules and the transitive reverse-dependency impact are recorded in the plan. In this first phase, affected modules are verified together, but all modules share one version on release.
- A successful build of a package-relevant change creates an annotated Git tag and a GitHub source release with a machine-readable compatibility record attached. The record contains the module-version mapping and the exact passing CI run. The evidence covers CI only, **not** a formal proof of source, binary, behavior or wire compatibility.
- Releases are never created for stale CI commits, and tags are never replaced. GitHub Releases and tagged source commits are separate from Maven publication. JitPack can build tagged source releases on demand; see [experimental JitPack publishing](JITPACK-PUBLISHING.md). [Central publishing](CENTRAL-PUBLISHING.md) runs automatically after SemVer creates a tag and release. A separate manual workflow supports recovery.

### Graph modules in 0.8.0

The graph feature adds `org.evoleq.toolkit:toolkit-graph` for structural snapshots and `org.evoleq.toolkit:toolkit-graph-json` for JSON v1 exchange. Both follow the repository version. The host supplies application policy and typed payload bindings.

The merge queue uses rebase. Include the feature signal in a commit subject on the branch, since the planner reads Git history and the PR title alone may never reach master.

## Invariants implemented in the first phase

1. The manifest's module set matches Gradle's settings.gradle.kts module set.
2. Every declared internal module dependency matches the corresponding Gradle project(...) dependency, with no unknown modules; production and KSP dependencies have no cycles. Test edges are tracked separately as described below.
3. Internal dependencies in a release record resolve to the *same* repository release version.
4. A planned new tag is strictly above the highest reachable SemVer tag, and is only emitted for package-relevant changes.
5. Tagging runs only after a successful CI run against the exact current master commit.

The compatibility record is a **release snapshot**, not a computed compatibility matrix across historical versions. The validator recognizes static api(project(...))/implementation(project(...)) and ksp(project(...)) declarations. The release planner treats JVM src/main changes as package-relevant and excludes explicitly non-published test fixtures. Unusual dynamic dependency declarations require extending the adapter.

Static project dependencies inside `*Test.dependencies { ... }` source-set blocks
are mirrored separately in optional `testRequires` maps (default empty), including
their same-release versions in release records. These test edges are checked for
manifest drift and unknown/self references, but do not become published runtime
dependencies, contribute to release impact propagation, or enter the production
and KSP dependency cycle graph. An edge present in both production and tests must
appear in both maps. Production `requires` and KSP `buildRequires` validation and
cycle checks remain unchanged. This adapter recognizes the repository's static
source-set block syntax; other dependency syntax requires extending it explicitly.

## Next stages

Verify all platform artifacts on JitPack and Maven Central and add a BOM/version catalog; implement ABI baselines and serialization contract checks; define cross-repository compatibility and independently versioned modules only when release cycles diverge. Preserve checked evidence separately from declared compatibility constraints.
