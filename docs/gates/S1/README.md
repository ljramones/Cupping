# S1 · Identity and bounded layout

S1.1–S1.3 use one read-only channel, checked directory arithmetic and a per-scan cursor. The A5 fixture resolves to [1024,1168) and [1184,1394) in 1408 bytes under 1-, 17- and 65,536-byte parser windows. The unit tests verify digest, read-only handling, symlink refusal, cancellation, overlap and budget outcomes. Unknown extents and shard markers leave explicit gaps. Checkpoint build ran 12 tests, all passed.

The [baseline probe](../../../scripts/qualification/Baseline.java) checks independently established identity and tensor count on the qualified file using the public API. Run `java -Xmx512m -cp "$CUPPING_CP" scripts/qualification/Baseline.java "$GGUF"` with the library and its three Jackson dependencies on the classpath.

The probe passed with a 512 MiB heap. The initial scanner returned INCOMPLETE because later content checks had not run. The verified model itself supplies the above-4-GiB test.
