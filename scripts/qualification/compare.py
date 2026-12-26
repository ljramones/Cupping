"""Run the pinned external comparison on local inert inputs, retaining bounded observations."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[2]
CASES = {
    "sample.gguf": 0, "mixed.gguf": 2, "gap.gguf": 3, "flag.gguf": 2,
    "structured.gguf": 2, "truncated.gguf": 2, "upload-42.part": 2,
}


def main(radar, cupping):
    validator = __import__("jsonschema").Draft202012Validator
    schema = json.loads((ROOT/"cupping/src/main/resources/org/dynamisengine/cupping/report.schema.json").read_bytes())
    validator.check_schema(schema)
    validate = validator(schema).validate
    results = []
    with tempfile.TemporaryDirectory() as temporary:
        work = Path(temporary)
        subprocess.run([sys.executable,ROOT/"scripts/fixtures.py",work],check=True)
        for file,expected in CASES.items():
            model = work/file
            # Radar selects local GGUF inspection by extension. Present identical bytes.
            target = work/"comparison.gguf"
            target.write_bytes(model.read_bytes())
            run = subprocess.run([radar,"scan","--no-token","--workers","1","--json","-",str(target)],
                                 capture_output=True,timeout=90,cwd=work)
            observed = json.loads(run.stdout)
            assert observed["version"] == "0.2.0" and not observed["authenticated"]
            args = [cupping,"scan",str(model),"--json"]
            if file in ("mixed.gguf","gap.gguf","upload-42.part"): args += ["--reference",str(work/"reviewed.json")]
            scan = subprocess.run(args,capture_output=True,timeout=90,cwd=work)
            assert scan.returncode == expected, file
            report = json.loads(scan.stdout)
            validate(report)
            result = observed["results"][0]
            findings = sorted({f["reason"] for check in report["checks"] for f in check["findings"]})
            gaps = sorted({f["reason"] for check in report["checks"] for f in check["gaps"]})
            results.append(dict(file=file,artifact=hashlib.sha256(model.read_bytes()).hexdigest(),
                                expected=expected,exit=scan.returncode,findings=findings,gaps=gaps,
                                radar=result["verdict"],radarExit=run.returncode))
    print(json.dumps({"radar":"0.2.0","cases":results},indent=2))


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("radar",type=Path)
    p.add_argument("cupping",type=Path)
    args = p.parse_args()
    main(args.radar.resolve(),args.cupping.resolve())
