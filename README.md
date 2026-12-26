# Cupping

Cupping is a **JDK 25** library and CLI for inspecting local GGUF model files before loading them into an inference engine. Both interfaces use the same offline CPU scanner. It opens one file read-only, validates its layout, and inspects templates and tensor regions without rendering a template or executing a model.

## Build and run

With JDK 25 and a prepared Maven cache, run `./mvnw -o clean verify` from the repository root. Library sources and tests are in `cupping/`. The `cupping-cli/` launcher calls the Java API and returns the same canonical JSON. To assemble the offline distribution, run `python3 scripts/package.py`. The ZIP and checksum are written to `target/`. [Cache preparation and installation](docs/implementation/offline.md) · [Implementation and qualification status](docs/implementation/STATUS.md)

## Documentation

Browse all project documents in the [documentation index](docs/README.md).

- **Project concept.** Use cases, scan scope, and first-release acceptance criteria. [Concept (Markdown)](docs/concept/Cupping-Concept.md) · [Concept (PDF)](docs/concept/Cupping-Concept.pdf)
- **Architecture proposal.** Scanner components, report format, CLI exit codes, and how Barista uses an isolated worker during model import. [Architecture (Markdown)](docs/architecture/Cupping-Architecture.md) · [Architecture (PDF)](docs/architecture/Cupping-Architecture.pdf)
- **Phased roadmap.** S0–S6 take the scanner from its first contracts through release qualification. S7 evaluates native packaging and S8 evaluates a second model format. Both are optional follow-ups. [Roadmap (Markdown)](docs/roadmap/Cupping-Roadmap.md) · [Original 0.1 roadmap (PDF)](docs/roadmap/Cupping-Roadmap.pdf)
- **Future concept.** Request-time prompt-injection detection is a discussion topic for after the first integrated release. [Design note (Markdown)](docs/concept/Cupping-Prompt-Injection-Concept.md) · [Design note (PDF)](docs/concept/Cupping-Prompt-Injection-Concept.pdf)

After editing files under `docs/`, refresh the index locally with `python3 scripts/update-docs-index.py` (Python 3.11+). GitHub Actions also runs the generator when documentation changes reach `main`.

## What a scan reports

- **File identity and layout.** Compute the file’s SHA-256 digest and byte length. Check metadata and tensor boundaries, alignment, and overlaps.
- **Unexpected data.** Locate unusual gaps and trailing bytes, and examine supported weight encodings for signs of hidden data.
- **Chat templates.** Inventory the default and named templates, hash their exact bytes, and compare them with locally reviewed references. A model update could retain its approved chat template while adding an unreviewed template for tool calls.
- **Coverage.** Record which checks ran, what they found, and which regions or encodings they could not examine. A release engineer can then see when a required check is incomplete.

## Usage

From an unpacked distribution, compare the staged example with its local reference. The extra tool-use template produces a review finding and exit code 2.

```sh
bin/cupping scan examples/upload-42.part --reference examples/reviewed.json --json
```

The first release will target the Llama 3.1 8B Instruct Q4_K_M file used to qualify ExpressoInference, including its Q6_K tensors. Barista is the planned first integration. It will use Cupping’s report to decide whether to admit a specific model revision for a particular use, such as ordinary chat or tool calls.
