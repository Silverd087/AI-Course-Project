# Bug prediction on the Unified Bug Dataset

Predicts whether a Java class contains a bug from its static code metrics, and uses the model as a CI check on pull requests.

| Part | Where |
|---|---|
| EDA and preprocessing | `bug_preprocessing.ipynb` → writes `processed/` |
| Modeling, evaluation, J48 comparison, deployment model | `bug_modeling.ipynb` → writes `models/` |
| Inference (features + prediction + CI gate) | `inference/bugrisk.py` |
| Metric extraction for new code | `inference/run_osa.sh` (OpenStaticAnalyzer 5.1.0) |
| CI check | `.github/workflows/bug-risk.yml` |
| Demo Java code checked by the CI | `mock-java-repo/` |

## Results (held-out test set)

| Model | PR-AUC | ROC-AUC |
|---|---|---|
| **Random forest** | **0.576** | **0.837** |
| XGBoost | 0.568 | 0.833 |
| MLP | 0.504 | 0.804 |
| Decision tree | 0.465 | 0.768 |
| Logistic regression | 0.443 | 0.771 |

A random guess scores PR-AUC 0.185 (the share of buggy classes). On projects the model has never seen, PR-AUC drops to 0.39 (notebook section 8).

## The CI check

On every pull request that changes Java code in `mock-java-repo/`:

1. OpenStaticAnalyzer measures every class (the same tool the dataset was built with).
2. `inference/bugrisk.py` turns the metrics into the model's features and predicts a bug probability per class.
3. Classes in **changed files** are gated: probability ≥ 0.75 fails the check (🔴), ≥ 0.49 is a warning (🟡).

The report appears in the run's job summary, and failing classes are annotated in the pull request. Details: `mock-java-repo/README.md`.

## Running the notebooks

The dataset is not in this repository (1.5 GB). Download the Unified Bug Dataset 1.2 and unzip it into `UnifiedBugDataset-1.2/` in this folder, or point `BUG_DATA_DIR` at it. Then run `bug_preprocessing.ipynb`, then `bug_modeling.ipynb`. The inference code needs the library versions in `inference/requirements.txt` (Python 3.13).
