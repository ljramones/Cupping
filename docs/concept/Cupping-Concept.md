# Cupping

**Project concept · Draft 0.1 · 16 December 2026**

## Offline security checks for AI model files

> Cupping is a Java library and CLI that inspects AI model files before you load them. It checks GGUF file structure, looks for hidden payloads, and flags suspicious chat templates without running the model or rendering its templates. Cupping works offline and produces JSON reports showing what it checked, what it found, and what it could not verify.

### Why inspect a model before loading it?

A team downloads a model update. The checksum matches the download page, but the file includes a new chat template for tool calls. Who reviewed the instructions that template will put into an agent's next conversation?

The checksum alone cannot answer that question. Cupping would show which templates changed and whether each matches an independently reviewed reference.

In November 2026, [Malspark](https://malspark.com/blog/malicious-gguf-models-hugging-face/) reported five malicious GGUF models on Hugging Face. The findings included hidden data and altered chat templates. A loader may ignore extra bytes, while a template can influence an agent through ordinary text.

### Who would use Cupping?

| User | Decision the report supports |
| --- | --- |
| Developer | Inspect a download locally before choosing whether to open it in an inference engine. |
| Release engineer | Compare a candidate with a reviewed revision and hold a release when required evidence is missing. |
| Server operator | Decide which model revision and chat features a local service may offer. |

### An independent Java project

The name comes from the [coffee tasting practice](https://sca.coffee/value-assessment/) of comparing samples under consistent conditions. A separate repository would let Cupping release scanner fixes independently of Barista. Its Java 25 library and standalone CLI would share one scanner. Both would run offline on a CPU without Python or an inference server. Barista would be the first integration.

## What Cupping inspects

A [GGUF file](https://github.com/ggml-org/ggml/blob/master/docs/gguf.md) can contain weights, tokenizer data, and chat templates that format conversations. Cupping treats every part of the file as untrusted input. The first version would inspect one local file at a time and report a lone shard of a larger model as incomplete.

### Five questions for each file

| Question | Evidence Cupping would collect |
| --- | --- |
| Which file is this? | Byte length and SHA-256 of the complete artifact. Compare the result with a trusted digest when one is available. |
| Does the layout make sense? | Check metadata and tensor boundaries, dimensions, byte counts, alignment, duplicate keys, and overlapping regions. Distinguish malformed files from unsupported formats. |
| What lies outside the tensors? | Account for expected padding, gaps, and trailing bytes. Identify unusual regions and report their locations without extracting their contents. |
| What can change a prompt? | Inventory the default and [named chat templates](https://github.com/Root0ne/gguf-radar/blob/main/docs/how-it-works.md). Hash the exact bytes, compare reviewed references, and flag suspicious instructions for review. |
| Which weights were examined? | Look for unexpected data within supported weight encodings. Record which detectors ran, which tensor formats they cover, and which regions remain unexamined. |

### Safe handling of untrusted inputs

Open the file read-only. Check [sizes and arithmetic](https://www.oracle.com/java/technologies/javase/seccodeguide.html) before allocating memory. Bound parsing, template analysis, and report size. Never execute a model, render a template, follow instructions from metadata, or write extracted content to disk. Report any limit that stops a check. For untrusted uploads, run the scanner in a worker with operating system limits on CPU, memory, and file access.

### Limits of a static scan

A valid layout can contain a harmful template. Even an exact template match is only as trustworthy as its reference. Cupping cannot certify a publisher, rule out learned backdoors, or predict how a model will answer. Automatic repair and rewriting are outside its scope.

## Reading a scan report

The CLI would print a short summary or return versioned JSON. The Java API would expose the same evidence. Here is how a release engineer could compare a candidate with a local reference.

```sh
cupping scan ./candidate.gguf --reference ./reviewed.json --json
```

### Example · A familiar model with a new template

The reference covers ordinary chat for a specific model revision and tokenizer. The candidate also contains a template named `tool_use`. A reviewer might see the following summary.

| Check | Example result |
| --- | --- |
| File structure | All supported tensor ranges validated. |
| Default chat template | Exact match with the reviewed reference. |
| Tool-use template | Present. No approved reference for this name and use. |
| Weight analysis | Incomplete. A detector for one tensor type is unavailable. |

**The additional template needs review.** The operator needs a trusted reference or a review of the new template before approving it for tool calls.

**The full file was hashed.** That identifies the file. One weight check remains incomplete. A release job requiring that check should hold the candidate even if every completed detector found nothing.

### A report that can be compared later

Keep findings and coverage separate. For each check, record its version, scope, outcome, and any reason it stopped. Preserve findings even if another check fails. The CLI should return distinct exit codes for a completed scan with no findings, a flagged scan, incomplete coverage, and failure. JSON preserves all applicable outcomes.

With the same file, references, rules, scanner build, and limits, completed scans should produce the same ordered evidence. Record the schema version and input digests. Keep timestamps, machine paths, and operator decisions outside that reproducible portion. Omit raw templates and model contents from routine output.

## How Barista uses the evidence

Cupping supplies the report. Barista decides whether to admit the model for a particular use. ExpressoInference remains responsible for every file it opens, including files supplied directly by other callers.

| Component | Responsibility |
| --- | --- |
| Cupping | Examine a stable local artifact, return findings, and explain limits. The scanner cannot publish, delete, or approve a model. |
| Barista | Select trusted references, enforce required checks, quarantine for review, and retain a receipt tying each decision to a digest and permitted use. |
| ExpressoInference | Validate the format independently, enforce resource limits, render only the selected approved template, and report its identity. |
| Agent or application | Decide whether a proposed tool action is authorized, regardless of the origin of the prompt. |

### At import

Barista stages the upload privately and verifies its digest. The proposed scan runs before [engine inspection](https://github.com/ljramones/Barista/blob/implementation/b0-b4/store/src/main/java/org/dynamisengine/barista/store/Catalog.java). Barista checks that the report covers those same bytes. The current [qualified-model restriction](https://github.com/ljramones/Barista/blob/implementation/b0-b4/docs/engine-compatibility.md) stays in force. A scan cannot qualify an unsupported model.

If required evidence is missing, Barista holds the import. It rejects invalid files and quarantines suspicious ones for review. Once policy and engine checks pass, Barista saves the report and publishes the new alias and receipt together. A failed replacement leaves the previous revision usable.

### At load and reuse

Barista must protect the scanned bytes [against replacement or modification](https://cwe.mitre.org/data/definitions/367.html) through the lifetime of the model. It verifies that the receipt still applies before a request starts, including when weights are resident. Barista reassesses affected checks when the scanner, rules, references, or policy change. Scanning stays outside token generation.

In the tool-use example, a policy requiring full weight checks blocks admission. Even after that gap closes, ordinary chat approval cannot authorize the new tool-use template. Barista must withhold any use the engine cannot reliably restrict.

## What the first release must prove

Begin with the Llama 3.1 8B Instruct Q4_K_M file used to qualify ExpressoInference, including its Q6_K tensors. Publish the supported checks and their limits alongside the release. Every expansion of coverage needs its own evidence.

### Proposed delivery sequence

| Stage | Outcome |
| --- | --- |
| S0 to S2 | Define the threat model and report, validate local GGUF structure, and compare default and named templates. Publish the remaining gaps. |
| S3 to S4 | Add payload and weight checks for qualified layouts. Version the rules and record their digest in each report. |
| S5 to S6 | Deliver the library and CLI, exercise Barista admission, and compare results with a pinned GGUF Radar release. Qualify the first release on this scope. |
| S7 to S8 | Evaluate GraalVM Native Image packaging and additional formats such as SafeTensors separately. |

### Acceptance evidence

- **Correctness.** Use independently labelled, inert samples covering ordinary files, malformed layouts, changed templates, missing checks, and partial inputs. Review false alarms and missed findings by check.
- **Reproducibility.** Compare CLI and library evidence byte for byte. Repeat offline on a CPU-only host. Confirm input bytes remain unchanged and resource limits produce explicit outcomes.
- **Integration.** Test stale receipts, file replacement, interrupted imports, and offline restart through Barista. Preserve approved prompt tokens and frozen logits. Measure import cost, memory, and cold load separately.

### Relationship to GGUF Radar

Use [GGUF Radar 0.2.0](https://pypi.org/project/gguf-radar/0.2.0/) as a comparison tool in a separate test job. Investigate disagreements against the source file and expected result. Publish [coverage differences](https://github.com/Root0ne/gguf-radar/blob/main/docs/limitations.md). Preserve the [MIT notice](https://github.com/Root0ne/gguf-radar/blob/main/LICENSE) for reused code and credit any adapted [CC BY 4.0 material](https://github.com/Root0ne/gguf-radar/blob/main/LICENSE-ASSETS), including rule changes.
