# Cupping architecture

**Design proposal 0.1 · 16 December 2026 · Based on the approved Cupping concept 0.1**

## A1. The decision Cupping supports

> Given one stable local file and a declared set of checks, Cupping returns reproducible evidence of what it examined, what it found and where its coverage ended.

Cupping is an independent Java 25 project. The library and CLI share a CPU-only scanner. A release engineer can compare a file with a reviewed reference offline. A server can apply its own admission policy to the same report. Neither needs an inference runtime to inspect the file.

### Division of responsibility

| Owner | Authority and obligation |
| --- | --- |
| Cupping | Read the supplied bytes, identify the artifact, evaluate checks and explain gaps. It cannot approve, quarantine, publish or repair a model. |
| Barista or another caller | Establish a trusted source, protect the file, choose required evidence and decide which uses to permit. Keep the decision and its history. |
| ExpressoInference (EI) | Validate each file independently, enforce resource bounds, identify the template actually selected and render it under restrictions. |
| Agent or client | Authorize each tool action. A model's provenance conveys no authority to act. |

### First release

The initial profile covers single-file, little-endian GGUF v3. The reference workload is Llama 3.1 8B Instruct Q4_K_M, including Q6_K tensors. A5 and A6 define proposed coverage. S3 publishes the tested matrix. One shard of a split model, unsupported formats and partially checked regions remain visible in the report.

### Design limits

A scan cannot establish publisher honesty, exclude learned backdoors or predict a response. Even a complete scan can miss harmful content. Cupping makes no network requests, executes no model or template, and writes no extracted content. Automatic repair, hosting, downloads and policy enforcement stay outside the scanner.

## A2. Components and dependencies

The Maven build produces two user-facing artifacts. The `cupping` library owns every check and the report format. The `cupping-cli` launcher depends on it. Keep internal boundaries as Java packages until another format or consumer justifies a separate artifact.

```mermaid
flowchart TD
    CLI["CLI or isolated worker"] --> API["Java scan API"]
    APP["Embedded caller"] --> API
    API --> PLAN["Coordinator and limits"]
    PLAN --> SOURCE["Read-only source"]
    SOURCE --> ID["File digest"]
    SOURCE --> MAP["GGUF layout"]
    MAP --> META["Template checks"]
    MAP --> DATA["Region and weight checks"]
    ID --> E["Evidence and coverage"]
    META --> E
    DATA --> E
    E --> RESULT["Report and canonical JSON"]
```

### Internal contracts

| Package | Owns |
| --- | --- |
| `api` and `scan` | Immutable requests, a per-call budget, the check plan, cancellation, final status and the public result. |
| `io` and `gguf` | One bounded source, checked reads, type descriptors and the validated byte ranges. Only the source opens the model. |
| `checks` and `rules` | Compiled detectors and immutable rule data. A detector receives only its bounded view, parameters and evidence sink. |
| `report` | Typed findings, gap accounting, validation, canonical encoding and bounded human summaries. |

The CLI converts arguments and results. Its worker mode uses the same scan path. Neither production artifact imports Barista, EI, GPU libraries or Python. Test fixtures and the Radar comparison job stay outside the runtime classpath.

## A3. Java and command-line contracts

The following signatures describe the proposed public surface. Freeze names and compatibility tests in S0. Both entry points accept a single explicit local path. File contents determine format, so Barista can scan a staged file named `upload-42.part`.

```java
ScanResult scan(ScanRequest request, Cancellation cancellation)
byte[] canonicalJson(ScanReport report)
```

### Java callers

`ScanRequest` contains a path, profile ID, bounded limits and an optional, locally supplied reference. Resolve configuration once. Keep the scanner reusable across calls and give each call its own channel, counters and digest. The scanner closes its own resources on every return, including cancellation.

`ScanResult` contains the run outcome, a report when one can be safely finalized, and bounded diagnostics. A read failure can leave partial findings. Preserve them with an explicit failure outcome. A process killed before finalization may produce no report. Callers treat that as a failed scan.

### Command line

```sh
cupping scan ./model.gguf
cupping scan ./upload-42.part --reference ./reviewed.json --json
cupping version
```

| Interface | Observable behaviour |
| --- | --- |
| Default | Show file identity, profile, findings, uncovered checks and the next useful action. Escape terminal control characters. |
| `--json` | Write exactly one canonical report to stdout when available. Send progress and bounded diagnostics to stderr. No banner, colours, paths or trailing newline in the JSON stream. |
| `version` | List scanner, rule bundle, schema and profile versions. No network lookup or model access. |

Reject URLs, directories, ambiguous targets and malformed options before scanning. Optional references are explicit. Never search neighbouring files for configuration. A missing requested reference is an error. A6 defines how a valid reference with no matching entry differs.

## A4. Reading a stable artifact

Treat model bytes, lengths, strings, metadata and filenames as untrusted. Trust the installed scanner and its pinned rule bundle. The caller supplies the reference independently and protects it against modification. Cupping validates that reference as data. Never accept a reference location from the model.

### Scan lifecycle

1. **Bind the source.** Require a regular file under caller control. Refuse a final symbolic link. Open one read-only [FileChannel](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/channels/FileChannel.html), retain it across passes and sample observable size and identity. Never reopen by name during a scan.
2. **Build the layout.** Read bounded metadata and tensor descriptors. Validate counts and arithmetic before allocating. Plan only ranges with known bounds. A failed layout cannot authorize tensor inspection.
3. **Stream the bytes.** Walk the file in order using bounded windows. Update [SHA-256](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/security/MessageDigest.html) once per byte in this pass, including padding. Feed qualified checks only their assigned spans. Carry bounded state across window edges. Never allocate a buffer proportional to the file size.
4. **Finalize.** Compare bytes read with the expected length and check for observable mutation. On change, short read or I/O failure, return a failed run. Never label a prefix digest as the file identity. Close the channel and release every per-scan buffer.

### Resource accounting

S0 pins explicit budgets for descriptor counts, metadata bytes, string lengths, nesting, references, analysis steps, findings, report bytes and read buffers. Check [untrusted values](https://www.oracle.com/java/technologies/javase/seccodeguide.html) before conversion or allocation. Charge aggregate and per-item usage. Reserve space for a gap summary. If even that cannot fit, fail the run.

An analysis limit leaves an incomplete check. Cancellation and a worker deadline terminate the run. A full digest may still be available when analysis stops early. The two results have separate fields.

### Stability assumption

One handle protects the scanner from reopening a different path. In-place changes remain possible. A10 defines how an admission service protects the bytes across the later engine open and memory mapping.

## A5. GGUF layout and byte accounting

Use the [GGUF specification](https://github.com/ggml-org/ggml/blob/master/docs/gguf.md) and a pinned revision of the [GGML block definitions](https://github.com/ggml-org/llama.cpp/blob/master/ggml/src/ggml-common.h). Treat the file's quantization label as descriptive. Each tensor's type and dimensions determine its physical size.

### Build a range map

Verify magic, encoding, version, key types and uniqueness, counts, dimensions, alignment and directory bounds. Retain raw byte spans for relevant strings. Reject ambiguous duplicate keys and tensor names as invalid for this profile. Unsupported versions or unknown types yield explicit coverage gaps.

Compute the aligned data start after the directory. Tensor offsets are relative to that start. Use checked arithmetic for every addition, multiplication, conversion and alignment. Verify that each row's first dimension contains whole blocks. Sort known half-open ranges by absolute start and reject overlap or out-of-file ends. An unknown extent makes dependent gap and trailer classification incomplete.

### Worked example

Assume data begins at byte 1024, alignment is 32 and the file ends at 1408. Each tensor below contains one row of 256 values. Offsets use decimal bytes.

| Absolute range | Length | Meaning |
| --- | --- | --- |
| [0, 1024) | 1024 | Header, metadata, directory and initial padding |
| [1024, 1168) | 144 | First Q4_K block at relative offset 0 |
| [1168, 1184) | 16 | Expected alignment padding |
| [1184, 1394) | 210 | First Q6_K block at relative offset 160 |
| [1394, 1408) | 14 | Possible final padding, subject to content check |

All 1408 bytes have a location. The range map establishes where a check can read. Only completed content checks count toward content coverage. Report unexpected gaps, nonzero padding and extra trailing data separately from format errors. An unusual region alone does not establish malicious intent.

### Content checks

A short file signature can occur by chance in weights. Treat it as a lead. Check the surrounding structure within the validated span before reporting a stronger finding. Record the rule, offset and evidence category. If the check runs out of budget, preserve the lead and report the gap.

## A6. Checks, references and rule updates

Every check declares a stable ID, revision, scope, prerequisites and maximum work. The release manifest lists supported types and known limitations. Pin the profile ID, initially `gguf-local-v1`. The coordinator records each planned check even when a prerequisite prevents it from running.

| Check family | First-release behaviour |
| --- | --- |
| `identity` and `layout` | Compute file identity and validate the range map. Record split-model indicators. Compare a trusted expected digest only when supplied. |
| `template` | Inventory the default and [named templates](https://github.com/Root0ne/gguf-radar/blob/main/docs/how-it-works.md). Digest the original string bytes. Apply bounded static checks for suspicious instructions and record stable reason codes. Never evaluate Jinja. |
| `region` | Inspect header padding, gaps, tensor alignment and trailing data. Bound pattern matching, identify the affected span and retain no extracted content. |
| `weight` | Begin with dedicated Q4_K and Q6_K block checks. Apply declared byte-pattern checks to F16 and F32 tensors. Publish precisely which checks apply to each type. |

### References are caller inputs

A reference records its schema, source revision, tokenizer identity, optional artifact digest and reviewed entries keyed by exact template name and intended use. Validate unique entries and digest syntax. Bind the comparison to the selected revision and tokenizer. Do not let a model choose its own trusted reference.

A default match grants no information about `tool_use`. Compare exact bytes without whitespace or Unicode normalization. Changed, extra or missing expected templates produce review findings. Missing comparison prerequisites leave a gap. Without a requested reference, record that comparison was not requested. Inventory and static checks still run.

### Rules are release inputs

Bundle versioned, non-executable rule data with the scanner. Pin its digest and each detector revision. Reject an inconsistent bundle. Publish a change log and fixtures for every revision. No network updates, downloaded code, model-supplied rules or runtime plug-ins. A changed rule requires fresh evidence for the affected checks.

## A7. Findings and coverage

> A finding answers “What did the scanner observe?” Coverage answers “How much of the requested examination finished?” Preserve both, even if a later check fails.

### Check results

Each planned check records its scope, completed units and remaining gaps. Use byte intervals for region checks, tensor and block counts for weight checks, and individual identities for templates. Compare like units only. The same byte may be hashed and examined by several detectors.

| State | Meaning |
| --- | --- |
| `COMPLETE` | All applicable work for that check finished. Findings may be present. |
| `INCOMPLETE` | Some work was skipped, unsupported, truncated or blocked by an unmet prerequisite. Include the reason and affected scope. |
| `NOT_APPLICABLE` | The validated artifact has no relevant scope. Justify the exclusion. Unknown scope never qualifies. |
| `ERROR` | The check failed. Fail the run, mark unfinished work and retain earlier findings. |

For optional reference comparison, the plan records whether it was requested. A caller requiring this comparison must check the plan and reference identity. A malformed file yields an `INVALID` finding. A heuristic or unexplained difference yields `REVIEW`. A positive, qualified signature may yield `DETECTED`. Each finding names its rule and location. None authorizes serving.

### Exit codes in order of precedence

| Code | Condition |
| --- | --- |
| 1 | Failed run, including invalid invocation, I/O failure, cancellation or unusable report. |
| 2 | At least one finding, even with incomplete coverage. |
| 3 | No findings and at least one coverage gap. |
| 0 | No findings, all applicable planned checks complete and a full file digest available. |

The first matching row wins. A killed worker or missing response is a failure for its supervisor, regardless of the OS exit code. A zero exit applies only to the named profile. Automation validates the report, including the requested scope, before relying on the result.

## A8. Reproducible evidence

The report is an immutable value. Publish the wire contract as [JSON Schema 2020-12](https://json-schema.org/draft/2020-12). Separate structural validation from semantic checks such as range accounting, unique result IDs and consistency between the summary and its underlying results.

| Section | Required content |
| --- | --- |
| Identity | Schema version, scanner release and build ID, profile, rule digest, limits digest and reference digest or explicit absence. |
| Artifact | Format, byte count, full SHA-256 when available and identity completion state. Include a reason if unavailable. |
| Evidence | Ordered check IDs and revisions, scope, state, covered units, gaps, reason codes and bounded findings with locations. |
| Summary | Run outcome, aggregate coverage, finding counts, truncation indicators and derived exit code. |

### Canonical form

Use [RFC 8785](https://www.rfc-editor.org/rfc/rfc8785.html) UTF-8 JSON. Encode nonnegative sizes, offsets and counts as decimal strings without leading zeroes, except `0`. Use lowercase hexadecimal SHA-256. Reject duplicate JSON names, invalid Unicode and unknown schema versions. Avoid floating-point fields.

Sort checks by ASCII ID then revision. Sort evidence within a check by numeric start, length, reason and subject digest, with absent positions last. Break remaining ties by canonical record bytes. Never use completion order, locale or machine paths. Compute the report digest over the exact serialized bytes and store it separately.

### One report, two facts

A candidate has a matching default template, an unreviewed `tool_use` template and a tensor unsupported by a weight detector. The comparison runs to completion and raises `REVIEW`. The weight check is `INCOMPLETE`. The CLI returns 2. Removing the finding alone gives 3. Finishing the missing check alone leaves 2.

The same inputs and build must produce identical completed reports through the API and CLI. Keep duration, timestamps, host, absolute paths, operator identity and policy decisions in a separate receipt. Never emit raw templates, prompts, model bytes or arbitrary error strings.

## A9. Isolation for service imports

A CLI running under a developer's account and a worker handling an upload have different exposure. The library enforces parsing limits in both settings. A service accepting untrusted files must also enforce a process boundary. [Oracle's Java security guidance](https://www.oracle.com/java/technologies/javase/seccodeguide.html) informs this division.

### Two deployment paths

| Path | Boundary |
| --- | --- |
| Direct library or CLI | Suitable when the operator controls the environment and accepts the scanner's process privileges. Report these assumptions in the usage guide. |
| Service worker | The service starts one pinned CLI process per import under an OS-enforced restriction profile. The service owns staging, timeouts, cleanup and result validation. |

### Worker contract

1. **Prepare.** Select a controlled executable and immutable configuration. Pass an explicit argument vector, a minimal environment, read-only access to one staged file and any trusted reference. Deny network, catalog writes, credentials and unrelated files. Use a fixed working directory.
2. **Supervise.** Bound concurrent workers, wall time, CPU, memory and both output streams. Drain stdout and stderr independently. On timeout, cancellation or excessive output, terminate the worker and confirm its exit before discarding staged bytes.
3. **Validate.** Accept one bounded JSON document. Reject missing, extra or truncated output, schema errors, an inconsistent summary, wrong input digest, unexpected profile, rules or reference, and any disagreement with the process status. Preserve a bounded failure reason.
4. **Return.** Send evidence to the policy owner. This channel carries no executable instructions or model content. Never interpret a file supplied by the uploader as a worker report.

### Qualification by platform

A separate JVM alone provides no filesystem or network isolation. S5 proves each advertised restriction on the target OS using harmless access probes. Where enforcement is unavailable, keep that service profile disabled. Direct offline scans remain independently testable.

## A10. Barista admission and recovery

Barista invokes Cupping between staging and [engine inspection](https://github.com/ljramones/Barista/blob/implementation/b0-b4/store/src/main/java/org/dynamisengine/barista/store/Catalog.java). Retain the [existing model qualification restriction](https://github.com/ljramones/Barista/blob/implementation/b0-b4/docs/engine-compatibility.md). Barista applies the same transaction to CLI, HTTP and future verified downloads.

### Admission order

| Step | Barista action |
| --- | --- |
| Stage | Create a private object, compute its digest and check any trusted expectation. Close writers. Protect a stable snapshot for scanning and subsequent use. |
| Check | Enforce the model allowlist. Match returned evidence to the staged object, trusted configuration and required checks. Do not call EI on blocked input. |
| Inspect | Ask EI to validate eligible bytes independently. Compare security-relevant identities it exposes. Withhold capabilities whose required identity or selection cannot be verified. |
| Publish | Persist the content and report by digest. Durably publish the alias, pinned revision and linked admission receipt together. A failed replacement preserves the previous alias. |

Reject invalid structure or confirmed prohibited content. Quarantine suspicious findings for review. Hold requests with missing required evidence. Record all reasons when conditions overlap. No receipt authorizes a use beyond the policy, engine capabilities or qualified artifact.

### Recovery and reuse

On restart, preserve catalog digest checks. Reassess older entries without receipts before use. Ignore unfinished imports. An orphaned file or report cannot create an alias. Pin queued requests to their accepted revision and check eligibility again before serving, even on a resident hit.

Protect the bytes from [replacement and in-place mutation](https://cwe.mitre.org/data/definitions/367.html) until EI releases its mapping. A digest-shaped path, file size and [Java file key](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/attribute/BasicFileAttributes.html) provide insufficient protection. If another writer can change the object, require a separately protected snapshot or block loading. A rescan alone cannot secure a mutable path.

## A11. Change control and compatibility

Barista's admission receipt binds the artifact digest, report digest, reference, rules, profile, limits, scanner build, engine build, tokenizer, selected template and renderer, policy version and permitted uses. Explicitly mark inapplicable fields for raw text. Record who made a decision and when outside Cupping's canonical report.

### When evidence can be reused

| Change | Required response |
| --- | --- |
| New bytes or uncertain integrity | Withhold use. Establish a protected identity and rerun the complete scan before considering admission. |
| Scanner, rules, limits, profile or reference | Generate a fresh report with the new inputs. Version one reruns the full scan to avoid combining incompatible results. |
| Policy only | Evaluate the existing report against the new requirements. If evidence is insufficient, hold use until the required checks run. |
| Engine, tokenizer, renderer or permitted use | Revalidate compatibility, template selection and the use-specific receipt. Reuse unchanged scan evidence only where it still applies. |

A policy change stops new starts that no longer qualify. Barista controls cancellation of work already running and safe release. Scanner work never enters token generation. EI [Phase 5b-2](https://github.com/ljramones/ExpressoInference/blob/main/docs/roadmap.md) retains responsibility for exact rendering, restricted operations and token counts.

### Maintaining a release

Version the library, report schema, profile and bundle independently. Preserve check IDs across compatible updates. Change revision whenever detector semantics or scope change. Publish fixture deltas and a migration note before enabling a new pin. Reject unsupported report versions at the service boundary.

Use [GGUF Radar 0.2.0](https://pypi.org/project/gguf-radar/0.2.0/) only in an isolated comparison job. Maintain independent labels and document [differences in coverage](https://github.com/Root0ne/gguf-radar/blob/main/docs/limitations.md). Retain applicable [MIT notices](https://github.com/Root0ne/gguf-radar/blob/main/LICENSE) and credit adapted [CC BY 4.0 assets](https://github.com/Root0ne/gguf-radar/blob/main/LICENSE-ASSETS), including changes. No external scanner is required in production.

## A12. Worked decision for a mixed result

An operator compares a candidate with a reference that covers ordinary chat. There is an extra template and a missing detector. The excerpt below illustrates the proposed field names. It omits artifact identity, plan, counts, versions and unaffected checks for readability. It cannot serve as an admission record.

```json
{
  "checks": [
    {
      "id": "template.compare",
      "state": "COMPLETE",
      "findings": [
        {"kind": "REVIEW", "reason": "UNREVIEWED_TEMPLATE"}
      ]
    },
    {
      "id": "weight.inspect",
      "state": "INCOMPLETE",
      "gaps": [
        {"reason": "UNSUPPORTED_TENSOR_TYPE"}
      ]
    }
  ],
  "summary": {"run": "FINISHED", "coverage": "INCOMPLETE",
              "exitCode": 2}
}
```

### What the receiving service does

The complete evidence identifies the affected template and tensor by bounded identifiers. Barista checks the digest, worker identity and required profile first. If these are valid, the review finding calls for quarantine and the gap also prevents admission under a full-weight policy. Neither the missing detector nor the template difference alone proves malicious intent.

If the reviewer approves the template, update the reference and rescan. The remaining gap returns 3. If the detector becomes available first, rescan under the new build. The remaining finding returns 2. After both are resolved, a zero exit allows Barista to proceed with its own eligibility and engine checks.
