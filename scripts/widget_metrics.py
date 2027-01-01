"""Validate per-provider measurements without collecting text, photos or live widget values."""
import argparse
import json
import math
from pathlib import Path
import re
from statistics import median


def providers():
    registry = Path(__file__).resolve().parents[1] / "registry/widget-parity-manifest.json"
    data = json.loads(registry.read_text())
    return {data["canonicalPackage"] + "." + item["provider"] for item in data["widgets"]}


def parse(log, scale):
    prefix = "INSTRUMENTATION_RESULT: widget_"
    rows = {}
    scales = []
    for line in log.splitlines():
        if line.startswith(prefix + "host_font_scale="):
            scales.append(float(line.split("=", 1)[1]))
        if not line.startswith(prefix + "metrics_"):
            continue
        match = re.fullmatch(r"([a-zA-Z0-9_.]+)_(initial|resized)=(\d+),(\d+),(\d+),(\d+)",
                             line[len(prefix + "metrics_"):])
        if not match:
            raise ValueError("Malformed metric")
        key = (match[1], match[2])
        ms, labels, ellipsis, overflow = map(int, match.groups()[2:])
        if key in rows or max(ellipsis, overflow) > labels:
            raise ValueError("Duplicate or impossible label counts")
        rows[key] = (ms, labels, ellipsis, overflow)
    if scales != [scale]:
        raise ValueError(f"Expected font scale {scale}, got {scales}")
    expected = {(p, phase) for p in providers() for phase in ("initial", "resized")}
    if len(expected) != 70 or rows.keys() != expected:
        raise ValueError("Expected exactly both measurements for every registered provider")
    return rows


def summary(rows, scale):
    for phase in ("initial", "resized"):
        values = [row for (_, stage), row in rows.items() if stage == phase]
        latencies = sorted(v[0] for v in values)
        p95 = latencies[math.ceil(len(latencies) * .95) - 1]
        yield (f"- Host {scale}× {phase} across {len(values)} providers, observed median "
               f"{median(latencies)} ms, p95 {p95} ms. Review {sum(v[2] for v in values)} "
               f"ellipsized and {sum(v[3] for v in values)} vertically constrained labels.")
    for (provider, phase), (_, _, ellipsis, overflow) in sorted(rows.items()):
        if ellipsis or overflow:
            yield f"  - {provider.rsplit('.', 1)[-1]} {phase} · ellipsis {ellipsis}, height {overflow}"


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("log", type=Path)
    cli.add_argument("scale", type=float, choices=(1.0, 2.0))
    args = cli.parse_args()
    print(*summary(parse(args.log.read_text(), args.scale), args.scale), sep="\n")
