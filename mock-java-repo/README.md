# Mock shop: the code the bug-risk CI checks

A small Java codebase used to demonstrate the CI check in `.github/workflows/bug-risk.yml`. For every class in a pull request, the check predicts the probability that the class contains a bug, and it fails if a changed class is high risk.

The model is the random forest from `bug_modeling.ipynb` (section 9), trained on the class-level Unified Bug Dataset.

## How the check works

1. **List changed files.** These are the Java files under `mock-java-repo/` changed against the pull request's base commit, or every file on the first push.
2. **Extract metrics** with OpenStaticAnalyzer 5.1.0 (`inference/run_osa.sh`). This is the same tool family the dataset was built with, so the model sees the inputs it was trained on. Only metrics and clone detection run, with a minimum clone length of 10 lines; the analysis takes a few seconds.
3. **Predict and gate** (`inference/bugrisk.py` with `models/bug_model.joblib`). Each class gets a probability and a risk level:

   | Risk | Probability | Effect |
   |---|---|---|
   | 🔴 high | ≥ 0.75 | **fails the check** and annotates the file in the PR |
   | 🟡 elevated | ≥ 0.49 | warning in the report |
   | 🟢 low | < 0.49 | none |

   Only classes in changed files can fail the check, so existing code does not block unrelated pull requests. The report appears in the job summary and as a downloadable artifact.

## The demo

| Branch | Change | Result |
|---|---|---|
| `main` | Domain model, `OrderProcessor`, the workflow | ✅ passes (`OrderProcessor` is elevated, 0.51) |
| `feature/sales-reports` | Adds `ReportService`: about 780 lines, many copy-pasted export methods | ❌ fails (high risk, 0.77) |
| `fix/money-rounding` | One-line change in `Money` | ✅ passes (only `Money` is checked, 0.37) |

## Where the thresholds come from

Both thresholds were chosen from out-of-fold predictions on the training data only. On the held-out test set:

| Threshold | Precision | Recall | Classes flagged |
|---|---|---|---|
| fail, 0.75 | 73% | 20% | 4.9% |
| warn, 0.49 | 49% | 61% | 23% |

So a failing check is right about three times in four, but it catches only a fifth of buggy classes. It is a "look closely at this" signal, not proof of a bug. Details are in `models/model_card.json`.

## Limitations

- **Missing metrics.** OpenStaticAnalyzer 5.1.0 no longer computes 5 of the metrics in the original model (`NL`, `CBOI`, `TNLA`, `TNLPA`, `TNPA`). The CI uses a model retrained without them (test PR-AUC 0.559 instead of 0.576). The other metrics were checked against the dataset on JUnit: 38 are identical for every class, and the clone metrics match for about 97% of classes.
- **New project.** This code is not in the dataset, so the cross-project estimate applies (PR-AUC about 0.39, notebook section 8).
- **What the model learned.** Large classes are flagged most. Fully documented public APIs and duplicated code also raise the score. The documentation effect is probably not causal: mature projects document more and also track their bugs better.
- **Version pins.** The model file loads only with the pinned library versions (`inference/requirements.txt`) and Python 3.13.

## Updating the model

Re-run the two notebooks. They write `models/bug_model.joblib` and `models/model_card.json`, which the CI uses directly.
