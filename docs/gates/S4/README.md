# S4 · Canonical evidence and outcomes

S4.1–S4.3 pin rule bundle SHA-256 `e4d956f7d464a903b29ce488f686949b4299e63ad202cac5789a5059bc492607`. The packaged JSON schemas, bounded parser, semantic verifier and canonical writer share the scanner library. Rule revision 1 covers the checks listed in S2 and S3. Changing the bundle requires updating its digest, revision, corpus and acceptance evidence.

All eight failure/finding/gap combinations passed. The four A12 runs returned 2, 3, 2 and 0. Delayed cancellation preserved earlier findings. The verifier rejected an inconsistent covered-byte count, an inconsistent process status and trailing output. A Unicode/control-character vector passed. The offline reactor ran 22 tests with zero failures, errors or skips.

The [canonical mixed result](mixed-report.json) has SHA-256 `6bcacf856f58e0e6488c2e85e03bc35f012f9e9ddd39690226197da666a5b34d`. Python jsonschema 4.25.1 independently validated the Draft 2020-12 schemas, the local reference and this report. API and CLI agreed byte for byte on 14 packaged cases. Identical bytes under another path, locale and time zone gave identical evidence on macOS arm64. Only this OS/architecture was exercised.

Follow-up tests tightened report-budget handling, checked declared template names and reconciled complete tensor counts. The final candidate passed 26 unit cases. Comparing the previous golden at `0ba6e9d` with the current golden showed exactly one changed field, the scanner build ID.
