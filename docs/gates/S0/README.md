# S0 · Baseline and executable expectations

Work began on `implementation/s0-s6` from clean commit `27afcb8c4f37d9d7726625e645055c91d31c4fc1`. The local revision 0.1 Markdown documents govern this build.

| Source | SHA-256 |
| --- | --- |
| [Concept](../../concept/Cupping-Concept.md) | `d7766c656513e1092d84e1083978dfc2a0fad046f30846b5db6dcf6d639fad90` |
| [Architecture](../../architecture/Cupping-Architecture.md) | `b6f50d524b35ec10b99bffc22e60af3775a01d3d931582f1c7473f4eeea6d151` |
| [Roadmap](../../roadmap/Cupping-Roadmap.md) | `08c67976ae1d5fecb5ae546b3105f129913771bd1fcb6dae6624403aabea651f` |

S0.1 uses Maven Wrapper 3.2.0, pinned Maven 3.9.4, Temurin 25.0.4, JUnit 5.11.0 and a 512 MiB test heap. S0.2–S0.3 freeze the [trust boundary, limits and outcome vectors](../../implementation/contracts.md). Run `./mvnw -o clean verify` against a prepared Maven repository.

S0.4 verified the 4,920,738,944-byte Llama 3.1 8B Instruct Q4_K_M file against SHA-256 `667b0c1932bc6ffc593ed1d03f895bf2dc8dc6df21db3042284a6f4416b06a29`, published in Barista's `docs/engine-compatibility.md` at `b6c951a4343a56bd892b1d2981fb260cd0f22435`. Independent `llama-gguf "$GGUF" r n` from Homebrew llama.cpp 1.1.1 found 193 Q4_K, 33 Q6_K and 66 F32 tensors. Keep the model outside Git. Synthetic fixtures cover the A5 layout, A12 mixed outcomes, truncated inputs and inert positive/negative content controls.

The default cache contained artifacts indexed under unavailable repository IDs. Prepared a fresh cache once with `./mvnw -Dmaven.repo.local="$CUPPING_M2" clean verify`, then repeated with `-o`. Both builds passed. Nine outcome tests passed with zero failures, errors or skips. The CLI module at this checkpoint is a build target. [Fixture generator](../../../scripts/fixtures.py) creates seven inert inputs and one local reference. [Report schema](../../../cupping/src/main/resources/org/dynamisengine/cupping/report.schema.json) and [reference schema](../../../cupping/src/main/resources/org/dynamisengine/cupping/reference.schema.json) pin the initial wire contract.

The later Cupping roadmap alignment at `4b799dc517b4b1f5de69bc66964549d6f9f1b029` has Markdown SHA-256 `4ab3dff321366f40eb52956f9929fb238b68a4d4ce9f6d065f20b54cbc5bccb0`. The roadmap PDF remains the original 0.1 proposal.
