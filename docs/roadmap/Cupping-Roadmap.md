# Cupping phased roadmap

**Delivery proposal 0.1 · 16 December 2026 · Companion to Cupping architecture 0.1**

The working roadmap includes the 16 December cross-project handoffs. [Barista roadmap](https://github.com/ljramones/Barista/blob/main/docs/roadmap/Barista-Roadmap.md) · [ExpressoInference roadmap](https://github.com/ljramones/ExpressoInference/blob/main/docs/roadmap.md) · [Original 0.1 proposal (PDF)](Cupping-Roadmap.pdf)

## Plan. From a local scan to a release

> Deliver one offline Java 25 scanner through a library and CLI. Qualify what the scanner detects, how it reports gaps and how Barista handles that evidence before widening format support.

### Phase map

| Phase | Depends on | Exit product |
| --- | --- | --- |
| S0 | Approved concept | Threat model, scope, executable expectations and budgets |
| S1 | S0 | Bounded reader, SHA-256 and verified GGUF layout |
| S2 | S1 | Default and named template analysis with local references |
| S3 | S1 | Region and tensor checks with a per-type coverage matrix |
| S4 | S2 and S3 | Versioned rules, canonical evidence and stable outcome logic |
| S5 | S4 | Packaged library, CLI and Barista integration candidate |
| S6 | S5 standalone candidate to start | Separate decisions for scanner distribution, Barista admission and EI compatibility |
| S7 | S6 scanner | Native Image decision and optional distribution |
| S8 | S6 scanner | Independent evaluation of a second format |

After S1, S2 and S3 can proceed concurrently. Start packaging and Barista test doubles against the S0 contract, then qualify the actual artifacts at S5. S7 and S8 are independent extensions. Neither changes the S6 baseline.

### How to use the roadmap

Read the architecture sections cited in each phase. Work items have stable IDs for issues and test evidence. Close a phase against one identified build. Preserve failed and deferred tests with reasons. Unavailable hardware leaves only the corresponding hardware claim open.

Version 0.1 describes proposed work. No implementation, detection result or performance target has been certified. S0 records any changes to these defaults before qualification.

## S0. Set the scope and evidence rules

**Entry** · Approved concept. **Design** · A1, A3, A6 to A9. **Owner** · Cupping.

### Work

1. **S0.1 Establish the project.** Create an independent Maven build with a Java 25 library, CLI and test-only fixtures. Pin the wrapper, tools and dependencies. Demonstrate an offline verification run with a prepared dependency cache. Record third-party notices and the project license decision.
2. **S0.2 Define the trust model.** Specify controlled local files, untrusted uploads, trusted reference selection, mutable storage, worker isolation and the limits of static inspection. Assign each control to Cupping or its caller.
3. **S0.3 Freeze the first contract.** Define the request, result, reference schema, profile ID, check IDs, outcomes, exit priority and compatibility rules. Record baseline examples before developing detectors.
4. **S0.4 Build the test inventory.** Identify the qualified Llama 3.1 8B Instruct Q4_K_M file by its existing trusted digest. Inventory its actual tensor types. Pin independent format references and label benign and inert synthetic cases. Keep weights outside Git.

### Initial budgets for qualification

Proposed starting values are a 1 MiB read window, 8 MiB maximum report and 512 MiB Java heap for the CPU regression suite. Heap and process memory are measured separately. Set explicit directory, string, nesting, work, reference, wall-time and OS worker limits from the baseline inventory. Record the values and rationale in the versioned profile. Treat excess as an observable outcome.

### Exit and evidence

Commit the threat model, versioned schemas, budget table, dependency checks and fixture manifest. A contract test must distinguish the four CLI outcomes, a finding with a simultaneous gap, and a failed run with retained findings. Pin acceptance criteria before candidate measurements. Give S1 the signed-off scope. Give Barista the frozen contract and small labelled reports for its consumer tests, including expected outcomes for a reviewed default with an unreviewed named template, incomplete coverage and worker failure. This CPU handoff can proceed alongside B0–B2.

## S1. Identify and map a GGUF file

**Entry** · S0. **Design** · A4 and A5. **Owner** · Cupping.

### Work

1. **S1.1 Read a stable local source.** Bind one regular file, reject invalid targets, stream SHA-256 and track observed changes. Explicit paths without a GGUF extension must work, including Barista staging files.
2. **S1.2 Validate before allocation.** Parse the supported GGUF version and metadata within S0 limits. Handle duplicate keys, invalid strings, unsupported types, shards and directory bounds explicitly. Retain raw template locations for S2.
3. **S1.3 Account for bytes.** Build immutable ranges from checked dimensions, block widths, byte counts and data-relative offsets. Separate known tensor bytes, expected padding, unexpected regions and unknown extents. Publish this internal contract to S2 and S3.

### Acceptance cases

| Case | Expected result |
| --- | --- |
| Same bytes under two filenames | Same digest and range map. Paths are absent from canonical evidence. |
| A5 worked example | All 1408 bytes classified. The second tensor begins at 1184 and ends at 1394. |
| Malformed or ambiguous directory | Invalid finding. No dependent detector reads an unvalidated span. |
| Unsupported type or lone shard | Incomplete coverage. No guessed size and no complete-model claim. |
| Interrupted or changing input | Failed run. No partial hash represented as a complete file identity. |

### Exit and evidence

Compare the reference file digest with an independently computed value. Check the directory against the pinned independent reader and hand-calculated fixtures. Record every unexplained difference as a failure. Confirm unchanged input hashes after every scan. Exercise a logical file above 4 GiB on the bounded heap and retain read counts, peak memory and resource cleanup results. S1 can close without a GPU.

## S2. Review templates without rendering

**Entry** · S1. **Design** · A5 to A8. **Owner** · Cupping.

### Work

1. **S2.1 Inventory every template.** Locate the default field and each named template using the validated metadata ranges. Hash the original bytes before decoding text. Keep exact names distinct and detect ambiguous identities.
2. **S2.2 Compare local references.** Validate the independent manifest and compare the selected model revision, tokenizer identity, template name and intended use. Keep trusted expectations separate from statements made by the model.
3. **S2.3 Add bounded static checks.** Define reviewed patterns for unexpected instructions in templates. Record rule ID, scope, location and reason. Use only inert examples. Avoid template evaluation, general scripting and unbounded pattern matching.

### Acceptance cases

| Input | Expected evidence |
| --- | --- |
| Exact reviewed default | Match for the named context. Preserve results of independent static checks. |
| Reviewed default plus unreviewed `tool_use` template | Inventory both names and hash their exact bytes. Report the default match and a review finding for the addition. Supply this labelled case to B3/B9 and EI 5b-2. |
| Changed whitespace or encoding | Compare raw bytes. No normalization can turn a changed identity into a match. |
| No reference requested | Inventory and static checks run. The plan exposes the absence of a comparison. |
| Invalid requested reference | Fail explicitly. Never retry without that reference. |
| Analysis limit reached | Record a gap for every affected scope and preserve prior findings. |

### Exit and evidence

Publish the reference schema, reviewed samples, expected digests and actual per-template results. Verify that prompt text never appears in routine output. Demonstrate that no renderer or network access is required. The S2 build may support early integration tests. Keep outstanding weight coverage visibly incomplete.

## S3. Inspect regions and tensor data

**Entry** · S1. **Design** · A4 to A7. **Owner** · Cupping.

### Work

1. **S3.1 Inspect non-tensor regions.** Account for header padding, inter-tensor gaps and the final region. Differentiate expected alignment, unusual data and a qualified positive detection. Report byte locations without producing extracted files.
2. **S3.2 Qualify layout-specific checks.** Begin with Q4_K and Q6_K. Build separate controls for each encoding. Include the floating-point types present in the approved baseline and declare the narrower coverage of generic checks.
3. **S3.3 Make coverage measurable.** Reconcile expected and processed blocks or ranges per check. Carry detector state across I/O windows and terminate within the declared work budget. A missing implementation or uncertain range produces a gap.

### First coverage matrix

| Input family | Evidence needed before claiming support |
| --- | --- |
| Q4_K | Correct 256-value, 144-byte block accounting on labelled fixtures and the reference model. |
| Q6_K | Correct 256-value, 210-byte block accounting, including spans crossing a read boundary. |
| Supported floating point | Explicit list of content checks, their applicable byte ranges and known limitations. |
| Other or uncertain type | Reason and affected region. No extrapolation from the file's advertised quantization. |

### Coverage for new GGUF families

Before Barista advertises an EI Phase 6 or Phases 10–12 family, compare its actual tensor types, default and named templates, and package layout with the S2/S3 matrix. Extend and qualify the checks its intended use requires. Track gaps by family even for models that use the current GGUF container. S8 concerns adoption of a second format.

### Exit and evidence

Run the same labelled cases with multiple window sizes and shifted fixture boundaries. Locations and findings must agree. Compare normalized observations when the declared limits differ. Reconcile every supported span and explain every gap. Publish false alarms and missed labels by check. Any unreviewed discrepancy or silent skip blocks the claimed coverage.

Use inert fixtures. Pair a short signature that occurs by chance with an independently labelled, structured sample. Confirm that the rule distinguishes them. Keep executable payloads and proprietary weights out of the test distribution.

## S4. Freeze reproducible reporting

**Entry** · S2 and S3. **Design** · A6 to A8 and A11. **Owner** · Cupping.

### Work

1. **S4.1 Pin rule inputs.** Package validated, non-executable data with a manifest of check IDs, revisions, supported scopes and a bundle digest. Produce the change log and provenance record. Reject mismatched versions before executing a plan.
2. **S4.2 Finalize evidence.** Enforce the S0 schema, add semantic validators, order records deterministically, and emit canonical JSON from one writer. Test integer ranges and canonicalization with independent vectors. Reserve space for explicit truncation status.
3. **S4.3 Qualify outcomes.** Encode the precedence in A7. Treat all omitted required work as a gap or error. Invalid inputs, optional comparisons and absent scope each need a distinct reason.

### Required status vectors

| Run | Findings | Gaps | Exit |
| --- | --- | --- | --- |
| Finished | None | None | 0 |
| Finished | Present | None | 2 |
| Finished | None | Present | 3 |
| Finished | Present | Present | 2 |
| Failed | Any retained | Any | 1 |

Test the four combinations of findings and gaps under failure as well. A supervisor must treat termination without a complete response as a failure even when an earlier diagnostic appeared normal.

### Exit and evidence

Freeze report examples and expected SHA-256 values. Compare exact bytes between repeated scans of the same inputs and build, across path changes, locales, time zones and supported platforms. Exercise changed reference and rule pins. Any unexplained difference, contradictory summary or lost finding blocks S4. Package the report validator for S5 consumers.

## S5. Package and integrate

**Entry** · S4. **Design** · A2, A3, A9 to A11. **Owners** · Cupping and Barista.

### Cupping deliverables

1. **S5.1 Package the candidate.** Produce a versioned library, standalone CLI, offline installation guide, hashes, dependency inventory and bundled notices. Exercise an independent Java client and an unpacked CLI outside the source tree.
2. **S5.2 Prove equivalence.** Compare exact Java and CLI JSON bytes and outcome codes for the frozen suite. Verify diagnostics stay on stderr. Test empty output, oversized output, malformed reports, cancellation and worker cleanup.

### Barista deliverables

Barista B9 owns S5.3 and S5.4 after its B1 catalog, alongside B2/B3 and before B4 qualification. Assign one Barista session to edit the adapter. Cupping supplies the scanner and supporting qualification evidence, including labelled reports and consumer tests. Share these results with Barista B4 for Q1 and Q5.

**Burr adoption across S5.3, S5.4 and S6.** Keep static inspection independent of Burr. Barista passes the eligible GGUF revision to EI for its own validation, including construction of the tokenizer through Burr. Link EI's tokenizer identity and Burr version to integration evidence. Keep scanner coverage, admission and engine compatibility decisions separate.

3. **S5.3 Add the admission adapter.** Pin the candidate, enforce the restricted worker profile, validate the report before engine inspection and retain the existing qualified digest restriction. Use one policy path for CLI and HTTP. Write the receipt and publish the alias transactionally.
4. **S5.4 Exercise recovery.** Test interrupted staging, replacement, receipt persistence, restart, policy changes while queued and resident reuse. Previously installed entries without current evidence must be reassessed. A failed update must preserve the old revision.

### Exit and evidence

| Candidate | Pass condition |
| --- | --- |
| Standalone | A CPU-only, offline installation passes the library and CLI suite with no Python or engine dependency. |
| Service | Harmless probes confirm OS restrictions. Required failures reach neither EI inspection nor alias publication. Successful imports survive restart and show the expected receipt. |

Use the S2 mixed-template fixture through the packaged adapter. Barista withholds the unauthorized use. For approved chat, EI 5b-2 must demonstrate explicit template selection and restricted operations and report the selected digest, renderer version, exact token IDs and length. A match on prompt IDs alone leaves the restriction unverified. Withhold the affected capability until the evidence is available.

When EI adds a repacked-weight cache keyed by GGUF digest and kernel version, exercise a valid hit, stale key and damaged data. EI independently validates the artifact and rejects or rebuilds invalid cache entries. Check that Barista refuses a now-ineligible revision even on a warm hit. Limit Cupping’s report to the GGUF bytes actually scanned.

Use a scripted engine to test failure ordering and the real packaged adapter for supported use. Record the tested revisions separately. An unqualified service profile remains disabled. Scanner qualification can continue independently. Hardware and real rendering claims belong to the evidence lanes in S6.

## S6. Qualify the first release

**Entry** · S5 standalone candidate. **Design** · A7 to A11. **Owners** · Release maintainers.

### S6.1 Independent validation

Freeze the candidate build, toolchain, rule and profile digests, corpus revision and expected outcomes. Run the complete CPU suite from the packaged distribution. Keep held-out fixtures separate from tuning samples. Report counts by check and supported type, including false alarms, missed labels, errors and gaps. List exact denominators and every excluded item.

Run pinned [GGUF Radar 0.2.0](https://pypi.org/project/gguf-radar/0.2.0/) in an isolated comparison job on the same permitted local inputs. Compare like scopes. Record version, invocation, coverage and differences. Adjudicate each disagreement against independent labels. Agreement with Radar cannot replace the labelled tests.

### S6.2 Separate release decisions

| Evidence lane | Required demonstration |
| --- | --- |
| Scanner distribution | All mandatory S0 to S5 scanner cases pass on declared targets. No unclassified disagreements, hidden gaps or unexplained byte differences. Publish coverage and limitations. |
| Barista admission | S5 service checks plus packaged CLI and HTTP parity, offline recovery, enforced isolation and coherent receipts. Include existing Q1 and Q5 checks. |
| EI compatibility | On the approved M4 Max, compare direct and served prompt IDs, preserve all four frozen logit captures and run the registered Q6 procedure. Qualify chat only when EI exposes the required renderer evidence. |

Pin one scanner candidate, Barista build and EI bundle for the integrated checks. Join the deterministic report, admission decision and generation receipt by digest or stable ID. Record the model SHA-256, scanner rules and profile, tokenizer, selected template, renderer and policy versions. Cite the same run in S6 and B4. Each project can decide its own release from the applicable evidence without waiting for a peer to publish.

Barista B4 runs the direct reference, raw loopback comparison, streaming and cancellation, four frozen captures and paired Q6 on compatible builds. Larry Mitchell approved the B4 Q6 criterion on 16 December 2026. The registered paired protocol requires a median served/direct decode throughput ratio ≥ 0.98 separately at 4K and 32K on the same incremental path. Both depths must pass. The EI Phase 3 throughput measurements cover standalone decode.

### S6.3 Measure cost and publish

Report hashing-only, scan, complete import, recovery, cold load and resident reuse separately. Record file bytes, memory peak, cache state, host, repetitions, median and range. Interleave baseline and candidate. Measure service startup separately. Barista B5 uses the released service, B6 applies the local-import checks to downloads and rollback, and B7 checks each pinned revision before service. Keep scans outside token generation and batch execution.

Publish the standalone release only after its lane passes. Claim integrated support only for profiles whose service and applicable EI checks pass. Explicitly list pending cells, affected uses and rerun instructions. A missing GPU result cannot become a software pass.

## S7. Evaluate native packaging

**Entry** · S6 scanner release. **Design** · A2, A3, A8 and A9. **Owner** · Cupping.

### Decision to make

Would a native distribution deliver a meaningful installation, startup or memory benefit without changing the evidence or the scanner's security properties? Keep the qualified Java 25 distribution available as the reference and fallback.

### Work

1. **S7.1 Establish the comparison.** Pin Java and GraalVM toolchains, architecture, build flags and license choices. Compare the same scanner source, detector revisions and rule data. Inventory resources and [Native Image metadata](https://www.graalvm.org/jdk25/reference-manual/native-image/metadata/).
2. **S7.2 Check behaviour.** Repeat every mandatory scanner vector on each proposed target. Exercise missing resources, packaged reference loading, exit codes, cancellation and report limits. Repeat service isolation tests before enabling a native worker. EI 13.6 packages Barista’s server. Barista B8 owns the final distribution and deployment tests. A package containing the JVM worker must account for that runtime.
3. **S7.3 Measure deployment.** Compare installed bytes including the required runtime, cold startup, peak process memory, scan time and packaging complexity. Keep first-process costs separate from steady-state file I/O.

### Comparison rules

Repeated scans of one build must still match byte for byte. Across distinct builds, verify the declared build identities first. Compare all remaining canonical evidence exactly after removing only the explicit build identity field. Record this comparison separately from the stricter same-build test.

### Exit and evidence

Publish a per-platform ship or defer decision with measurements, distribution hashes and the full comparison log. A behaviour difference, missing resource or weaker isolation blocks the affected native package. A measured lack of benefit is a valid reason to defer. The JVM release remains unchanged.

## S8. Evaluate a second format

**Entry** · S6 scanner release. **Design** · A2, A5 to A8. **Owner** · Cupping.

### Decision to make

Test whether the existing evidence contract can describe a second local format without giving a misleading impression of complete model coverage. Start with [SafeTensors](https://github.com/huggingface/safetensors/blob/main/README.md) as a candidate. Treat format support as a separate, explicitly qualified profile.

### Work

1. **S8.1 Define the unit of inspection.** Distinguish one weights file from a package containing an index, shards, tokenizer data and templates. State which objects the caller supplied and which are outside the evidence boundary.
2. **S8.2 Prototype a bounded reader.** Reuse the source, digest, budget and reporting code. Independently validate header length, JSON key uniqueness, data types, shapes and byte spans according to the format. Do not reuse GGUF layout assumptions.
3. **S8.3 Test scope and regression.** Build format-specific inert fixtures, compare independent interpretations and rerun the GGUF suite. Reject implicit sibling-file discovery. A missing package component can never count as an inspected file.

### Scope examples

| Claim | Evidence required |
| --- | --- |
| One tensor file examined | Identity and applicable structural and content checks for that exact file. No claim about a tokenizer or prompt template. |
| Complete model package examined | A separately approved manifest, all component identities, explicit cross-file checks and a defined package report. Defer until those exist. |

### Exit and evidence

Publish a format-specific threat model, coverage matrix, performance results and support or defer decision. Only a qualified reader may advertise its profile. Compare GGUF results with S6, allowing only verified build ID changes. S7 is optional. Document any proposed schema change and provide migration vectors before allowing consumers to adopt it.

## Evidence. What closes a phase

Use one record per phase, such as `docs/gates/S4/README.md`. Link each result to its work item, input identity and tested revision. The record should let another engineer repeat the run and identify precisely which claims remain open.

### Minimum record

| Field | What to retain |
| --- | --- |
| Candidate | Source commit, package hashes, dependency versions, toolchain, OS and architecture. Include Barista and EI revisions only when involved. |
| Inputs | Corpus manifest and labels, model digest, reference and rule digests, profile, schema, budgets and comparison-tool pin. |
| Procedure | Exact build and run commands, test filters, isolation controls, timing conditions and the command for any deferred check. |
| Results | Expected and observed output, counts of passes, failures and skips, report digests, discrepancies, retained raw evidence and its location. |
| Decision | Scope that passed, open requirements, owner of each follow-up and reason to repeat a dependent test. State the limits of any public claim. |

### Stop and resume rules

- A silent skip, unstable completed report, unsafe publication or unexplained regression blocks the affected claim. Preserve the original failure when recording a fix.
- A blocked dependency leaves the corresponding test open. Continue unrelated CPU work. Never count a scripted engine result as a live service or hardware result.
- If the candidate changes, identify invalidated evidence. Rebuild and repeat affected checks on the new revision. Requalify the final distribution as a unit before release.
- Use only redistributable inert fixtures in the repository. Keep large permitted artifacts in controlled storage. Retain digests and retrieval instructions without private paths, credentials or raw model data.

### First handoff

Begin with S0.1 through S0.4. The first review should show the standalone build, agreed fixture inventory, proposed limits and expected report outcomes. It needs no GPU reservation and no changes to Barista or EI.
