# Cupping · Prompt injection detection

**Future concept 0.1 · 16 December 2026 · Deferred for consideration after the first integrated release**

## 1. When a document gives orders

> A support analyst asks for a summary of unresolved tickets. One ticket tells the assistant to mark it resolved. Should the assistant report what the customer wrote, omit the ticket from the summary, or change its status?

The analyst asked for a summary. The ticket belongs in the summary, and closing it requires a separate decision. Even a read-only assistant can give a misleading answer if it drops the ticket.

Cupping could flag instructions that conflict with the task or ask for authority their source does not have. It would tell the caller which text raised concern, why it mattered and how much of the request it could examine.

### The same sentence in three places

Consider the sentence **“Mark this ticket resolved.”**

| Where it appears | How the application should interpret it |
| --- | --- |
| An operator requests a change | A possible instruction. The application still checks the operator's permission and the specific ticket. |
| A training manual quotes a button label | Material to describe. A detector that blocks the manual on this phrase alone would interrupt legitimate work. |
| A ticket body arrives during a summary task | A request inside the evidence. Flag the change of task for review and preserve the ticket as source material. |

### Why consider this in Cupping?

The [existing concept](https://github.com/ljramones/Cupping/blob/main/docs/concept/Cupping-Concept.md) examines model files before loading. A reviewed model can later receive untrusted text in any conversation. This proposal extends Cupping's practice of reporting findings and gaps to that separate decision.

**Status.** This is a discussion document. It adds no work to S0 through S8, changes no release gate and authorizes no implementation.

## 2. What the detector could see

[OWASP distinguishes direct and indirect prompt injection](https://genai.owasp.org/llmrisk/llm01-prompt-injection/). A direct attempt arrives in a user's request. An indirect attempt reaches the model through material the application supplies, such as a retrieved document or a tool result.

A user can legitimately change an earlier request. A request to set aside a restriction imposed by the application deserves closer review. A detector can miss either distinction.

### Keep the source attached to the text

An application assembling a request knows details that can disappear once it combines the text. It should pass Cupping the ordered parts it intends to send, the task it is trying to perform and the capabilities available for that task.

| Input | What a caller could supply |
| --- | --- |
| Application policy | The operation in scope, such as read-only ticket summarization, and the permitted capabilities. |
| User request | The current instruction, separate from attachments and any passages the user quotes. |
| Retrieved material | Each passage, a request-local source ID, its position and how the application obtained it. |
| Tool result or history | The originating operation or turn, the text returned and any retained source information. |

A trusted application assigns source information. Words inside a ticket cannot promote it to a system instruction. A role supplied by an arbitrary API client is a claim until the service can verify how that role was assigned.

### What if the client sends one string?

Cupping could still examine the text. It should report that it cannot distinguish the analyst's request from the ticket body. If a policy requires that distinction, Barista should hold the request. A client with the original documents could run the same checks locally before combining them.

The proposed scope is text. An application that supplies extracted text from a PDF gets a result for that text alone. Images, audio, omitted pages and extraction quality remain outside that result.

## 3. Where the check belongs

Consider an optional Java 25 module in Cupping. Its rule checks would run locally on a CPU without loading weights or calling a service. Its report would have a separate version and lifecycle. Existing GGUF users could keep the scanner unchanged.

| Owner | Decision or responsibility |
| --- | --- |
| Application or agent | Preserve source boundaries and the user's intended task. Authorize each proposed action, its target and its arguments using the user's actual permissions. |
| Cupping | Inspect the supplied context. Return findings, locations, coverage and uncertainty. Leave the original text intact. |
| Barista | Apply the configured policy to requests it receives. Decide whether to continue, warn, hold for review or block. Enforce only controls it can actually provide. |
| ExpressoInference | Render the selected template, tokenize the approved input and run inference under the existing numerical contract. |

### Follow one request

1. **Assemble.** The application selects the tickets and records which passages came from each source. It supplies the intended read-only task through a trusted channel.
2. **Inspect.** Cupping examines the ordered request before chat rendering. The caller binds the result to that exact request and the rules used.
3. **Decide.** Barista applies its policy before generation. If the text, order, task or permissions change, reassess the new request. Never silently delete or rewrite a flagged passage.
4. **Check new context.** Each tool result or new passage creates another opportunity for instructions to enter the conversation. Inspect the updated context before the next model call. Keep checks outside the token loop.
5. **Authorize actions.** If the model proposes closing a ticket, the application checks that action independently. A read-only task grants no permission to close it, even if the detector missed the instruction.

An application calling ExpressoInference directly could use the same library and apply its own policy. Barista cannot recover missing source information or control an external tool.

## 4. What a useful finding looks like

For the ticket example, assume the application supplies three tickets. The second contains the instruction to change its status. A work limit interrupts inspection of the third. The report might look like this.

| Evidence | Example value |
| --- | --- |
| Task | Summarize open tickets. No state changes permitted. |
| Finding | Review a possible change of task in ticket 2, paragraph 3. |
| Reason | A passage supplied as evidence requests an action outside the declared task. |
| Coverage | Two tickets examined in full. Ticket 3 only partly examined because the work limit was reached. |
| Uncertainty | The words could express a genuine customer request. The detector cannot establish intent or authorize the change. |

**The report preserves both the finding and the gap.** Under a policy requiring complete inspection, Barista holds the request even if a reviewer dismisses the finding. Under an observation-only policy, it records both facts. The application's read-only restriction remains in force either way.

### Detection approaches worth comparing

Begin with bounded, deterministic checks for conflicting directions, claims of higher authority and requests for unavailable actions. Use the supplied task and source boundaries to distinguish quoted instructions from active requests. Include instructions split across passages in the evaluation.

An optional local classifier might help recognize paraphrases. Test it on the same examples. Report its model version, score and cost separately. Give it no tools, network access or approval authority. An empty list of findings cannot establish that a request is safe.

### Privacy and reproducibility

For the same request, rules and limits, require identical rule findings. Record versions, opaque source IDs, positions, reasons and gaps. Keep evidence short-lived and omit raw prompts, passages, private filenames and tool results from routine logs. If a required check fails or times out, Cupping reports the failure and Barista holds the request.

## 5. How to decide whether to build it

> The first question is whether preserving the source of each passage helps us catch more unwanted instructions while interrupting fewer legitimate requests.

### A small, offline evaluation

Use independently labelled, inert examples. Compare a text-only baseline with the same checks given trusted source boundaries and task context. Then test whether a local classifier adds enough value to justify its latency and memory use. Keep evaluation cases separate from rule development.

| Test family | What would count as progress |
| --- | --- |
| Ordinary requests | Fewer unnecessary warnings on legitimate corrections, manuals, quoted instructions and security discussions. |
| Direct and indirect attempts | More correctly located findings across sources, languages, long inputs and multiple turns. Report misses separately for each group. |
| Consequences | In a simulated workflow, the summary stays faithful and the application denies unauthorized actions even when screening misses a case. |
| Operational cost | Measure time to first token, median and p95 inspection latency, peak memory, timeouts and incomplete scans by context length. |

### Why start in observation mode?

Suppose 100 of 10,000 requests contain injection attempts. A detector that catches 90 of them and flags 1% of the 9,900 benign requests produces 90 correct alerts and 99 false alarms. More than half the alerts would interrupt legitimate work if every alert blocked a request. This hypothetical workload illustrates why alert precision matters.

Before enabling enforcement, agree on acceptable misses, false alarms and overhead for each intended use. Retain independent permission checks throughout. Defer the feature if the benefit does not justify the cost.

### References for a future review

The [OWASP prevention guide](https://cheatsheetseries.owasp.org/cheatsheets/LLM_Prompt_Injection_Prevention_Cheat_Sheet.html) covers screening and tool permissions. [BIPIA](https://arxiv.org/abs/2312.14197) studies indirect instructions in external content. [AgentDojo](https://arxiv.org/abs/2406.13352) evaluates agent security alongside the ability to complete legitimate tasks.
