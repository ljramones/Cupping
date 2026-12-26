"""Exercise the packaged scanner/consumer boundary and compare frozen labelled reports."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import tempfile
import os

ROOT = Path(__file__).resolve().parents[2]
GATE = ROOT/"docs/gates/S5"


def main(dist, freeze):
    dist = dist.resolve()
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        src = work/"Consumer.java"
        shutil.copy(ROOT/"scripts/qualification/Consumer.java",src)
        cp = str(dist/"lib/*")
        subprocess.run(["javac","-cp",cp,src.name],cwd=work,check=True)
        consumer = ["java","-cp",cp+os.pathsep+str(work),"Consumer"]
        subprocess.run(["python3",ROOT/"scripts/fixtures.py",work],check=True)
        cli = dist/"bin/cupping"
        cases = [("reviewed-default-extra-tool", "upload-42.part","reviewed.json",2),
                 ("weight-gap","gap.gguf","reviewed.json",3),("failed-worker","sample.gguf","absent.json",1)]
        for name,model,ref,exit_code in cases:
            run = subprocess.run([cli,"scan",model,"--reference",ref,"--json"],cwd=work,capture_output=True)
            assert run.returncode == exit_code
            target = GATE/(name+".json")
            if freeze:
                target.write_bytes(run.stdout)
            assert target.read_bytes() == run.stdout
        ok = subprocess.run([cli,"scan","sample.gguf","--json"],cwd=work,capture_output=True,check=True)
        trusted = json.loads((ROOT/"docs/gates/S4/mixed-report.json").read_bytes())
        pins = ["0",hashlib.sha256((work/"sample.gguf").read_bytes()).hexdigest(),trusted["build"],
                trusted["rulesSha256"],trusted["limitsSha256"],"-"]
        def verify(payload, args, expected):
            result = subprocess.run([*consumer,*args],cwd=work,input=payload,capture_output=True)
            assert result.returncode == expected, result.stderr
        verify(ok.stdout,pins,0)
        for broken in (b"",ok.stdout[:-1],ok.stdout+b"{}",b" "*(8*1024*1024+1)):
            verify(broken,pins,1)
        for i in range(len(pins)):
            bad = pins.copy()
            bad[i] = "2" if i == 0 else "f"*64
            verify(ok.stdout,bad,1)
        # Reap a cancelled JVM scanning a bounded-memory sparse local artifact.
        sparse = work/"large.part"
        with sparse.open("wb") as f:
            f.write(b"unsupported")
            f.truncate((4<<30)+1)
        process = subprocess.Popen([cli,"scan",sparse.name,"--json"],cwd=work,stdout=subprocess.PIPE,stderr=subprocess.PIPE)
        try:
            process.communicate(timeout=0.25)
            raise AssertionError("expected the sparse-file scan to be in progress")
        except subprocess.TimeoutExpired:
            process.kill()
            out,_ = process.communicate(timeout=5)
            assert process.returncode != 0 and not out
        print("3 golden reports, 1 accepted response, 10 rejected responses, 1 cancelled worker reaped")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("dist",type=Path)
    p.add_argument("--freeze",action="store_true",help="Record reviewed fixture bytes for a new candidate")
    args = p.parse_args()
    main(args.dist,args.freeze)
