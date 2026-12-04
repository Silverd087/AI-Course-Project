#!/usr/bin/env bash
# Extract class-level metrics with OpenStaticAnalyzer.
#
# Usage: run_osa.sh <OpenStaticAnalyzer install dir> <source dir> <results dir>
#
# Uses the settings the model was validated with: only the metrics and clone detection are
# run (PMD, SpotBugs and MetricHunter are slow and not needed), and the minimum clone length
# is 10 lines, which reproduces the Unified Bug Dataset's clone metrics; 5.1.0's default of
# 20 finds almost no clones.
set -euo pipefail

if [ "$#" -ne 3 ]; then
  echo "usage: $0 <osa dir> <source dir> <results dir>" >&2
  exit 2
fi

osa_dir="$1"
src_dir="$(cd "$2" && pwd)"
mkdir -p "$3"
results_dir="$(cd "$3" && pwd)"

analyzer="$(find "$osa_dir" -type f -name AnalyzerJava | head -n 1)"
if [ -z "$analyzer" ]; then
  echo "AnalyzerJava not found under $osa_dir" >&2
  exit 2
fi
chmod +x "$analyzer"

"$analyzer" \
  -projectName=repo \
  -projectBaseDir="$src_dir" \
  -resultsDir="$results_dir" \
  -runPMD=false -runFB=false -runMetricHunter=false \
  -runDCF=true -runMET=true -cloneMinLines=10 \
  -cleanProject=true -currentDate=run

if ! find "$results_dir" -name '*-Class.csv' | grep -q .; then
  echo "OpenStaticAnalyzer finished but wrote no class metrics" >&2
  exit 2
fi
