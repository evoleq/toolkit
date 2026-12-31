# ToolKit Release Matrix

This is a documentation snapshot of the declared publication contract, not a live availability report. The authoritative module inventory is [compatibility/modules.json](../compatibility/modules.json). All published modules share one repository SemVer under `org.evoleq.toolkit`.

| Module / artifact ID | Publication type | Availability |
| --- | --- | --- |
| `toolkit-type-algebra` | kmp | Release evidence required |
| `toolkit-core` | kmp | Release evidence required |
| `toolkit-store` | kmp | Release evidence required |
| `toolkit-actions` | kmp | Release evidence required |
| `toolkit-api` | kmp | Release evidence required |
| `toolkit-result` | kmp | Release evidence required |
| `toolkit-serialization` | kmp | Release evidence required |
| `toolkit-context` | jvm | Release evidence required |
| `toolkit-transform` | jvm | Release evidence required |
| `toolkit-ktorx` | kmp | Release evidence required |
| `toolkit-serialization-ksp` | jvm | Release evidence required |
| `toolkit-serialization-ksp-fixture` | none | Not published |
| `toolkit-middleware` | kmp | Release evidence required |
| `toolkit-plugins` | kmp | Release evidence required |
| `toolkit-plugins-actions` | kmp | Release evidence required |
| `toolkit-evolution` | kmp | Release evidence required |
| `toolkit-routing` | kmp | Release evidence required |
| `toolkit-evolution-runtime` | kmp | Release evidence required |
| `toolkit-graph` | kmp | Release evidence required |
| `toolkit-graph-json` | kmp | Release evidence required |

## Release evidence

| Stage | Required evidence |
| --- | --- |
| Source verification | Passing full CI for exact master commit |
| Version and compatibility | Annotated tag and attached compatibility record |
| Artifact assembly | Complete signed platform bundle and manifest validation |
| Upload | Portal deployment receipt |
| Publication | Portal PUBLISHED status |
| Independent consumer | Remote-only Gradle JVM consumer check and publication record |

See [release records](https://github.com/evoleq/toolkit/releases), [release versioning](RELEASE-VERSIONING.md), [platform verification](MULTIPLATFORM.md) and [Central publishing](CENTRAL-PUBLISHING.md). KMP bundle coverage includes configured Linux, Windows and Apple host variants; compile-only checks do not establish device runtime support. JVM consumer verification does not establish Android or Native consumer resolution.

A source tag, successful upload or visible individual POM is not sufficient proof of completed publication. No historical release status is asserted by this snapshot. Refresh the module table when the manifest changes; automated generation is a follow-up.
