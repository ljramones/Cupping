"""Create redistributable inert GGUF test inputs. Run with an output directory."""
import hashlib
from pathlib import Path
import struct
import sys


def text(value):
    raw = value.encode()
    return struct.pack("<Q", len(raw)) + raw


def fixture(*, named=False, tensor_type=14, marker=False, nonfinite=False, trailer=b""):
    # Two one-row tensors at absolute offsets 1024 and 1184 (architecture A5).
    metadata = [("tokenizer.ggml.model", 8, text("test")),
                ("tokenizer.chat_template", 8, text("ordinary chat"))]
    if named:
        metadata.append(("tokenizer.chat_template.tool_use", 8, text("ordinary tools")))
    fields = b"".join(text(k) + struct.pack("<I", t) + v for k, t, v in metadata)
    pad_key = text("test.padding") + struct.pack("<I", 8)
    def descriptor(name, encoding, offset):
        return text(name) + struct.pack("<IQIQ", 1, 256, encoding, offset)
    descriptors = descriptor("a", 12, 0) + descriptor("b", tensor_type, 160)
    header = struct.pack("<4sIQQ", b"GGUF", 3, 2, len(metadata) + 1)
    padding = 1024 - len(header + fields + pad_key + descriptors) - 8
    directory = header + fields + pad_key + text("x" * padding) + descriptors
    sizes = {14: 210, 8: 272, 0: 1024, 1: 512}
    data = bytearray(160 + sizes[tensor_type])
    if marker:
        data[33:57] = bytes.fromhex("89504e470d0a1a0a0000000d494844520000000100000001")
    if nonfinite:
        data[0:2] = bytes.fromhex("007c")
    result = directory + data
    return result + bytes(-len(result) % 32) + trailer


if __name__ == "__main__":
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    for name, data in {
        "sample.gguf": fixture(), "upload-42.part": fixture(named=True),
        "mixed.gguf": fixture(named=True, tensor_type=8),
        "gap.gguf": fixture(tensor_type=8), "flag.gguf": fixture(nonfinite=True),
        "structured.gguf": fixture(marker=True), "truncated.gguf": b"GGUF",
    }.items():
        (out / name).write_bytes(data)
    import json
    token = text("tokenizer.ggml.model") + struct.pack("<I", 8) + text("test")
    ref = {"schemaVersion": "1", "revision": "test-v1",
           "tokenizerSha256": hashlib.sha256(token).hexdigest(),
           "templates": [{"name": "default", "use": "chat",
                          "sha256": hashlib.sha256(b"ordinary chat").hexdigest()}]}
    (out / "reviewed.json").write_text(json.dumps(ref), encoding="utf-8")
