# S5 · Packaged scanner and consumer handoff

S5.1–S5.2 deliver the JVM library and CLI in `target/cupping-0.1.0-SNAPSHOT.zip`. It contains the launcher, dependency inventory and notices, installation guide, verified library JARs, SHA-256 manifest and three inert smoke-test inputs. See the [offline installation instructions](../../implementation/offline.md).

The [packaged equivalence suite](../../../scripts/qualification/packaged.py) builds an independent Java client outside the source tree and checks each JSON byte, exit code, expected finding, gap, artifact digest and unchanged fixture. It also exercises human output, version, argument failures and staged files without a GGUF suffix. The [consumer suite](../../../scripts/qualification/handoff.py) exercises valid evidence, empty, truncated, oversized and trailing responses, mismatched pins, contradictory exit status and worker termination. Run both scripts with the unpacked distribution directory as their argument.

| B9 consumer fixture | Expected outcome |
| --- | --- |
| [Reviewed default and extra tool-use template](reviewed-default-extra-tool.json) | Exit 2. Preserve the matching default and request review of the added template. |
| [Weight coverage gap](weight-gap.json) | Exit 3. Hold when the missing detector is required. |
| [Failed worker](failed-worker.json) | Exit 1. The requested reference is unavailable. A supervisor also treats an absent or truncated report as failure. |
| [Simultaneous finding and gap](../S4/mixed-report.json) | Exit 2. Preserve both observations. |

The [report schema](../../../cupping/src/main/resources/org/dynamisengine/cupping/report.schema.json) and [reference schema](../../../cupping/src/main/resources/org/dynamisengine/cupping/reference.schema.json) are embedded in the library JAR.

Barista B9 owns S5.3/S5.4 and its service qualification. These fixture reports, the schemas, `ReportVerifier`, and the pinned distribution are Cupping’s handoff. Barista B4 can cite the same run for Q1/Q5. Store the service decision separately and join it to the scan report by digest. Chat selection, restricted rendering and cache eligibility require evidence from their respective owners.

**Receipt, 16 December 2026.** Barista B9 matched the scanner library in its packaged server to the S6 library digest and replayed the consumer suite from a fresh extraction of the pinned scanner ZIP. All three labelled reports matched. The suite accepted one valid response, rejected ten invalid responses and reaped a cancelled worker. Barista’s six admission tests and twelve coordinator tests passed. The receiving record is `docs/gates/verification.md` at Barista commit `6eb991455235b9c441ed8e86c9b90f280eb2e603`. All 18 prototype paths matched the existing Barista adoption commit `7e7372b`, and the isolated prototype worktree is clean. The production service checks remain with B9.
