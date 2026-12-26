# S3 · Region and weight coverage

S3.1–S3.3 inspect one validated span at a time during the full hash pass. Region checks classify expected padding, inspect it for nonzero bytes and identify unexpected gaps and trailers. Every supported tensor has an explicit checked byte span and type/block count.

| Encoding | Content checked |
| --- | --- |
| Q4_K | 144-byte blocks, both FP16 scale fields checked for nonfinite exponents, structured image-header check throughout |
| Q6_K | 210-byte blocks, FP16 scale at byte 208 checked for nonfinite exponents, same byte-pattern check |
| F16 and F32 | Structured image-header check only |
| Q8_0 | Size known, explicit content coverage gap |
| Unknown | Unknown extent, dependent region and weight checks incomplete |

An inert PNG prefix with IHDR length, type and two positive dimensions triggers review. A short coincidental signature alone does not. One 1408-byte control with three labelled locations produced all three findings at identical offsets for 1-, 7-, 19-, 128- and 1,048,576-byte windows. For those five runs, all 15 expected findings appeared with zero extras. Padding and trailer controls produced two distinct findings. The full offline build passed 17 tests. The 292-tensor qualified artifact completed the profile with zero findings and a verified full digest. These rules characterize a narrow content profile; see the [contract](../../implementation/contracts.md) for trust and admission responsibilities.
