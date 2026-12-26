# S2 · Local template evidence

S2.1–S2.3 inventory default and named template bytes, record their SHA-256, and run a pinned bounded literal check for instruction overrides. Local manifest entries bind exact names to intended uses and expected digests. The caller selects a source revision independently. The tokenizer digest covers the original encoded key/type/value triples for tokenizer metadata in file order, excluding chat templates and their name list.

Fixture tests exercised reviewed default, extra tool-use template, missing entry, wrong tokenizer, unknown field, duplicate JSON name, absent reference, requested missing file and omission of raw text. The offline reactor passed 14 tests with zero failures, errors or skips. Reproduce with `./mvnw -o -Dmaven.repo.local="$CUPPING_M2" clean verify`. S4 exercises mixed outcomes through the CLI.
