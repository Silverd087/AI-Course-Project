"""Check that an OpenStaticAnalyzer version reproduces the Unified Bug Dataset metrics.

Run OpenStaticAnalyzer on the sources of one release from the dataset folder (for example
``UnifiedBugDataset-1.2/GitHub/src/JUnit.zip``), then compare its class metrics with that
release's CSV, class by class::

    python -m inference.compare_osa_metrics --results junit_results \
        --dataset-csv UnifiedBugDataset-1.2/GitHub/csv-class/JUnit-Unified.csv

For every metric produced by both, prints the share of classes with identical values.
Metrics in the dataset that the analyzer does not produce are listed separately.
"""
import argparse

import numpy as np
import pandas as pd

from inference.bugrisk import read_osa_results

POSITION_COLS = {"ID", "Type", "Name", "LongName", "Parent", "Component", "Path",
                 "Line", "Column", "EndLine", "EndColumn", "bug"}


def compare(results_dir, dataset_csv):
    new = read_osa_results(results_dir)
    old = pd.read_csv(dataset_csv)
    old_metrics = [c for c in old.columns if c not in POSITION_COLS and c[0].isupper() and c.isalnum()]
    merged = old.merge(new, on="LongName", suffixes=("_dataset", "_osa")).drop_duplicates("LongName", keep=False)
    common = [c for c in old_metrics if c in new.columns]
    rows = []
    for c in common:
        a = pd.to_numeric(merged[f"{c}_dataset"], errors="coerce")
        b = pd.to_numeric(merged[f"{c}_osa"], errors="coerce")
        rows.append({"metric": c, "share_identical": round(float(np.isclose(a, b, atol=1e-3).mean()), 3)})
    table = pd.DataFrame(rows).sort_values("share_identical")
    missing = [c for c in old_metrics if c not in new.columns]
    return len(old), len(new), len(merged), table, missing


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("--results", required=True, help="OpenStaticAnalyzer results directory")
    parser.add_argument("--dataset-csv", required=True, help="the release's CSV from the dataset")
    args = parser.parse_args()
    n_old, n_new, n_matched, table, missing = compare(args.results, args.dataset_csv)
    print(f"Classes: dataset {n_old}, analyzer {n_new}, matched by name {n_matched}")
    print(table.to_string(index=False))
    print("\nIn the dataset but not produced by the analyzer:", missing)


if __name__ == "__main__":
    main()
