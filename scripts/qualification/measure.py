"""Measure interleaved local SHA-256 and packaged Cupping runs on the approved artifact."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import statistics
import subprocess
import sys
import time

DIGEST = "667b0c1932bc6ffc593ed1d03f895bf2dc8dc6df21db3042284a6f4416b06a29"


def main(model, launcher):
    with model.open("rb") as f:
        assert hashlib.file_digest(f,"sha256").hexdigest() == DIGEST
    ops = {"hash": ["/usr/bin/openssl","dgst","-sha256","-r",str(model)],
           "scan": [str(launcher),"scan",str(model),"--json"]}
    raw = {op: [] for op in ops}
    for trial in range(5):
        for op in (["hash","scan"] if trial % 2 == 0 else ["scan","hash"]):
            start = time.monotonic()
            run = subprocess.run(["/usr/bin/time","-l",*ops[op]],capture_output=True,check=True)
            elapsed = time.monotonic()-start
            if op == "scan":
                report = json.loads(run.stdout)
                assert report["artifact"]["sha256"] == DIGEST and report["summary"]["exitCode"] == 0
                identity = hashlib.sha256(run.stdout).hexdigest()
            else:
                assert run.stdout.split()[0].decode() == DIGEST
            peak = re.search(rb"(\d+)\s+maximum resident set size",run.stderr)
            raw[op].append({"seconds":round(elapsed,4),"maxRssBytes":int(peak[1])})
    summary = {}
    for op, trials in raw.items():
        times = [t["seconds"] for t in trials]
        summary[op] = dict(medianSeconds=statistics.median(times),rangeSeconds=[min(times),max(times)],
                           peakRssBytes=max(t["maxRssBytes"] for t in trials))
    print(json.dumps(dict(platform=platform.mac_ver()[0]+" "+platform.machine(),
        cache="warm after independent SHA-256; fresh process per operation", bytes=model.stat().st_size,
        artifact=DIGEST,report=identity,build=report["build"],rule=report["rulesSha256"],
        limits=report["limitsSha256"],summary=summary,trials=raw),indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("model",type=Path)
    parser.add_argument("launcher",type=Path)
    args = parser.parse_args()
    main(args.model.resolve(),args.launcher.resolve())
