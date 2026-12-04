"""Bug-risk inference for Java classes, and a CI gate built on it.

The model was trained on class-level metrics from OpenStaticAnalyzer (the tool behind the
Unified Bug Dataset), so inference expects the same metrics: the class, interface, enum and
annotation CSVs that OpenStaticAnalyzer writes (``<project>-Class.csv`` and so on).

Usage as a CI gate::

    python -m inference.bugrisk --results osa-results --model models/bug_model.joblib \
        --changed-files changed.txt --report bug-risk.md

Exit code 0 means no gated class reached the fail threshold, 1 means at least one did,
and 2 means the input could not be processed.
"""
from __future__ import annotations

import argparse
import os
import sys
from pathlib import Path

import joblib
import numpy as np
import pandas as pd

KINDS = ("Class", "Interface", "Enum", "Annotation")
ID_COLS = ["Type", "LongName", "Path", "Line"]


def load_bundle(path):
    """Load the model bundle saved by the modeling notebook (section 9)."""
    return joblib.load(path)


def prepare_features(metrics: pd.DataFrame, bundle: dict) -> pd.DataFrame:
    """Raw OpenStaticAnalyzer metrics -> the exact feature matrix the model was trained on.

    Mirrors the preprocessing notebook: ratio features from the raw values, then log1p on
    the columns that were log-transformed in training. Missing values are left as NaN;
    the pipeline's own median imputer fills them.
    """
    out = metrics.copy()
    for name, (numerator, denominator) in bundle["ratio_features"].items():
        out[name] = out[numerator] / (out[denominator] + 1)
    missing = [c for c in bundle["features"] if c not in out.columns]
    if missing:
        raise ValueError(f"metrics are missing columns the model needs: {missing}")
    X = out[bundle["features"]].apply(pd.to_numeric, errors="coerce").astype(float)
    log_cols = bundle["log_cols"]
    if (X[log_cols] < 0).any().any():
        raise ValueError("negative metric values; log1p expects non-negative metrics")
    X[log_cols] = np.log1p(X[log_cols])
    return X


def read_osa_results(results_dir) -> pd.DataFrame:
    """Read every class-like metrics CSV that OpenStaticAnalyzer wrote under results_dir."""
    frames = []
    for kind in KINDS:
        for f in sorted(Path(results_dir).rglob(f"*-{kind}.csv")):
            frame = pd.read_csv(f)
            frame["Type"] = frame.get("Type", kind)
            frames.append(frame)
    if not frames:
        raise FileNotFoundError(f"no OpenStaticAnalyzer *-Class.csv files under {Path(results_dir).resolve()}")
    return pd.concat(frames, ignore_index=True)


def _relative(path) -> str:
    """OpenStaticAnalyzer writes absolute paths; show them relative to the working directory."""
    text = str(path)
    try:
        return Path(text).resolve().relative_to(Path.cwd().resolve()).as_posix()
    except (ValueError, OSError):
        return text.replace("\\", "/")


def predict(metrics: pd.DataFrame, bundle: dict) -> pd.DataFrame:
    """Probability that each class contains at least one bug, with a risk level."""
    X = prepare_features(metrics, bundle)
    proba = bundle["pipeline"].predict_proba(X)[:, 1]
    result = metrics[[c for c in ID_COLS if c in metrics.columns]].copy()
    if "Path" in result.columns:
        result["Path"] = result["Path"].map(_relative)
    result["probability"] = proba
    result["risk"] = np.select(
        [proba >= bundle["fail_threshold"], proba >= bundle["warn_threshold"]],
        ["high", "elevated"],
        default="low",
    )
    return result.sort_values("probability", ascending=False).reset_index(drop=True)


def _norm(path) -> str:
    return str(path).replace("\\", "/").strip().lstrip("./").lower()


def mark_gated(result: pd.DataFrame, changed_files=None) -> pd.DataFrame:
    """Gate only classes in changed files (if a list is given); otherwise gate everything."""
    result = result.copy()
    if changed_files is None:
        result["gated"] = True
        return result
    changed = [_norm(f) for f in changed_files if str(f).strip().endswith(".java")]
    paths = result["Path"].map(_norm)
    result["gated"] = paths.map(lambda p: any(p.endswith(c) or c.endswith(p) for c in changed))
    return result


def render_report(result: pd.DataFrame, bundle: dict, failed: bool, top: int = 15) -> str:
    gated = result[result["gated"]]
    lines = [
        "## Bug-risk check",
        "",
        f"**Result: {'FAILED' if failed else 'PASSED'}**. "
        f"{len(gated)} of {len(result)} classes checked (classes in changed files). "
        f"Fail at probability >= {bundle['fail_threshold']:.2f}, warn at >= {bundle['warn_threshold']:.2f}.",
        "",
        f"Model: {bundle['model_name']}, trained on the Unified Bug Dataset (class level). "
        "Probability = estimated chance the class contains at least one bug.",
        "",
    ]
    if gated.empty:
        lines.append("No Java classes in the changed files.")
        return "\n".join(lines)
    lines += ["| Class | File | Probability | Risk |", "|---|---|---|---|"]
    for _, row in gated.head(top).iterrows():
        icon = {"high": "🔴 high", "elevated": "🟡 elevated", "low": "🟢 low"}[row["risk"]]
        lines.append(f"| `{row['LongName']}` | `{row['Path']}` | {row['probability']:.2f} | {icon} |")
    if len(gated) > top:
        lines.append(f"\n_{len(gated) - top} more classes not shown._")
    return "\n".join(lines)


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--results", help="OpenStaticAnalyzer results directory")
    source.add_argument("--csv", help="a single metrics CSV with OpenStaticAnalyzer columns")
    parser.add_argument("--model", required=True, help="model bundle (.joblib)")
    parser.add_argument("--changed-files", help="text file with one changed path per line; omit to gate all classes")
    parser.add_argument("--fail-threshold", type=float, help="override the bundle's fail threshold")
    parser.add_argument("--report", help="write a Markdown report here")
    parser.add_argument("--predictions", help="write all predictions to this CSV")
    args = parser.parse_args(argv)

    try:
        bundle = load_bundle(args.model)
        if args.fail_threshold is not None:
            bundle["fail_threshold"] = args.fail_threshold
        metrics = read_osa_results(args.results) if args.results else pd.read_csv(args.csv)
        result = predict(metrics, bundle)
    except (OSError, ValueError, KeyError) as exc:
        print(f"bug-risk check could not run: {exc}", file=sys.stderr)
        return 2

    changed = None
    if args.changed_files:
        changed = Path(args.changed_files).read_text(encoding="utf-8").splitlines()
    result = mark_gated(result, changed)
    flagged = result[result["gated"] & (result["risk"] == "high")]
    failed = not flagged.empty

    report = render_report(result, bundle, failed)
    if args.report:
        Path(args.report).write_text(report + "\n", encoding="utf-8")
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as fh:
            fh.write(report + "\n")
    if args.predictions:
        result.to_csv(args.predictions, index=False)
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(errors="replace")  # e.g. a Windows console without UTF-8
    print(report)
    for _, row in flagged.iterrows():
        # GitHub Actions annotation on the file, shown in the PR diff.
        print(f"::error file={row['Path']},line={int(row.get('Line', 1) or 1)}::"
              f"High bug risk: {row['LongName']} (p={row['probability']:.2f})")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
