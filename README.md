# Cupping

Cupping is a planned **JDK 25** library and command-line tool for inspecting local GGUF model files before loading them into an inference engine. Both interfaces will use the same scanner, designed to run offline on a CPU. The scanner will open each file read-only and inspect its bytes without running the model or rendering its chat templates.

## Proposed architecture

The design calls for two Maven artifacts. The `cupping` library will validate the GGUF layout, stream checks over bounded byte ranges, and produce a canonical JSON report. The `cupping-cli` launcher will call the same Java API. The initial scan profile covers one little-endian GGUF v3 file at a time.

- **Project concept.** Use cases, scan scope, and first-release acceptance criteria. [Concept (Markdown)](docs/concept/Cupping-Concept.md) · [Concept (PDF)](docs/concept/Cupping-Concept.pdf)
- **Architecture proposal.** Scanner components, report format, CLI exit codes, and how Barista uses an isolated worker during model import. [Architecture (Markdown)](docs/architecture/Cupping-Architecture.md) · [Architecture (PDF)](docs/architecture/Cupping-Architecture.pdf)

## What a scan will report

- **File identity and layout.** Compute the file’s SHA-256 digest and byte length. Check metadata and tensor boundaries, alignment, and overlaps.
- **Unexpected data.** Locate unusual gaps and trailing bytes, and examine supported weight encodings for signs of hidden data.
- **Chat templates.** Inventory the default and named templates, hash their exact bytes, and compare them with locally reviewed references. A model update could retain its approved chat template while adding an unreviewed template for tool calls.
- **Coverage.** Record which checks ran, what they found, and which regions or encodings they could not examine. A release engineer can then see when a required check is incomplete.

## Planned usage

The proposed CLI will compare a candidate with a local reference and emit a versioned JSON report. The Java API will expose the same evidence.

```sh
cupping scan ./candidate.gguf --reference ./reviewed.json --json
```

The first release will target the Llama 3.1 8B Instruct Q4_K_M file used to qualify ExpressoInference, including its Q6_K tensors. Barista is the planned first integration. It will use Cupping’s report to decide whether to admit a specific model revision for a particular use, such as ordinary chat or tool calls.
