"""Assemble a reproducible offline JVM distribution from verified local Maven outputs."""
import argparse
import hashlib
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
VERSION = "0.1.0-SNAPSHOT"


def build(repository):
    files = {"bin/cupping": (ROOT / "bin/cupping").read_bytes(),
             "THIRD-PARTY.md": (ROOT / "THIRD-PARTY.md").read_bytes(),
             "INSTALL.md": (ROOT / "docs/implementation/offline.md").read_bytes()}
    for module in ("cupping", "cupping-cli"):
        name = f"{module}-{VERSION}.jar"
        files[f"lib/{name}"] = (ROOT / module / "target" / name).read_bytes()
    pins = {"jackson-annotations": "873a606e23507969f9bbbea939d5e19274a88775ea5a169ba7e2d795aa5156e1",
            "jackson-core": "721a189241dab0525d9e858e5cb604d3ecc0ede081e2de77d6f34fa5779a5b46",
            "jackson-databind": "c04993f33c0f845342653784f14f38373d005280e6359db5f808701cfae73c0c"}
    for artifact, pin in pins.items():
        name = f"{artifact}-2.17.2.jar"
        path = repository / "com/fasterxml/jackson/core" / artifact / "2.17.2" / name
        data = path.read_bytes()
        if hashlib.sha256(data).hexdigest() != pin:
            raise ValueError(f"Runtime dependency digest differs for {name}")
        files[f"lib/{name}"] = data
    fixtures = ROOT / "cupping/src/test/resources/fixtures"
    for source, name in [("a5.part","sample.gguf"),("named.part","upload-42.part"),
                         ("reviewed.json","reviewed.json")]:
        files[f"examples/{name}"] = (fixtures/source).read_bytes()
    archive = ROOT / "target" / f"cupping-{VERSION}.zip"
    archive.parent.mkdir(exist_ok=True)
    manifest = "".join(f"{hashlib.sha256(data).hexdigest()}  {name}\n" for name,data in sorted(files.items()))
    files["SHA256SUMS"] = manifest.encode()
    with zipfile.ZipFile(archive, "w") as package:
        for name, data in sorted(files.items()):
            info = zipfile.ZipInfo(name)
            info.create_system = 3
            info.external_attr = (0o100755 if name == "bin/cupping" else 0o100644) << 16
            package.writestr(info, data)
    digest = hashlib.sha256(archive.read_bytes()).hexdigest()
    archive.with_suffix(".zip.sha256").write_text(f"{digest}  {archive.name}\n")
    print(f"{digest}  {archive.name}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--repository", type=Path, default=Path.home()/".m2/repository")
    build(parser.parse_args().repository)
