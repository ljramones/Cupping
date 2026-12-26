# Implementation status

The standalone JDK 25 GGUF scanner passed the local CPU qualification on macOS arm64. The tested source on `implementation/s0-s6` is `3c7c3f2fe7e7e1aed20bda899e5f3b64991bef62`. A fresh archive of that revision produced the same package bytes as the workspace build. The local distribution is `target/cupping-0.1.0-SNAPSHOT.zip`. [Installation](offline.md) · [Package hashes, test results and replay](../gates/S6/README.md)

| Phase | Source checkpoint | Evidence |
| --- | --- | --- |
| S0.1–S0.4 | `359d2c5` | [Build, trusted inputs, contracts and budgets](../gates/S0/README.md) |
| S1.1–S1.3 | `ee22511` | [Bounded GGUF parser and full-file identity](../gates/S1/README.md) |
| S2.1–S2.3 | `3eeea18` | [Template and reference checks](../gates/S2/README.md) |
| S3.1–S3.3 | `0829447` | [Content checks and type coverage](../gates/S3/README.md) |
| S4.1–S4.3 | `0ba6e9d`, tightened in `3c7c3f2` | [Canonical reports and validation](../gates/S4/README.md) |
| S5.1–S5.2 | `3c7c3f2` | [Packaged scanner and B9 consumer handoff](../gates/S5/README.md) |
| S6.1–S6.3 | `3c7c3f2` | [Three qualification decisions and performance records](../gates/S6/README.md) |

**B9 handoff received, 16 December 2026.** Barista verified the scanner ZIP and the exact library in its packaged server, replayed Cupping’s consumer suite and passed 18 receiving tests. Barista commit `6eb991455235b9c441ed8e86c9b90f280eb2e603` records the receipt on `implementation/b9-admission`. Barista owns S5.3/S5.4. Production admission and EI compatibility await their integrated runs. Larry retains external release and project license decisions. [S5 evidence](../gates/S5/README.md)

The 0.1 documents in the S0 record identify the original baseline. The current working roadmap incorporates the Cupping updates `8b000de` and `4b799dc`. The [prompt-injection design note](../concept/Cupping-Prompt-Injection-Concept.md) is deferred until after the first integrated release.
