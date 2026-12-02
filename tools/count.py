"""Counts tokens, non-blank lines and characters in every implementation's source file, across all runs.

Usage: uv run --with tiktoken python tools/count.py > results/counts.md
Also writes every per-file measurement to results/measurements.csv.
"""
import os
import statistics
import sys

import tiktoken

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANGS = {"clojure": ".clj", "python": ".py", "typescript": ".ts", "java": ".java", "go": ".go", "ruby": ".rb"}
TASKS = ["payments", "wordfreq", "ledger", "shortener", "tree"]
SKIP = {"node_modules", "lib", "target", ".cpcache", ".bin", "bin", ".venv", "vendor", ".bundle"}
RUNS = sorted(os.listdir(os.path.join(ROOT, "runs")), key=int)
encs = {name: tiktoken.get_encoding(name) for name in ("o200k_base", "cl100k_base")}


def sources(run, lang, task):
    found = []
    for dirpath, dirnames, files in os.walk(os.path.join(ROOT, "runs", run, lang, task)):
        dirnames[:] = [d for d in dirnames if d not in SKIP]
        found += [os.path.join(dirpath, f) for f in files
                  if f.endswith(LANGS[lang]) and not f.endswith(".d.ts")]
    return found


def measure(run, lang, task):
    files = sources(run, lang, task)
    if len(files) != 1:
        sys.exit(f"expected one source file in runs/{run}/{lang}/{task}, found {files}")
    text = open(files[0]).read()
    return {
        "file": os.path.relpath(files[0], ROOT),
        "o200k": len(encs["o200k_base"].encode(text)),
        "cl100k": len(encs["cl100k_base"].encode(text)),
        "lines": sum(1 for line in text.splitlines() if line.strip()),
        "chars": len(text),
    }


rows = {(r, l, t): measure(r, l, t) for r in RUNS for l in LANGS for t in TASKS}


def cell(values):
    med = statistics.median(values)
    return f"{med:g} ({min(values)}–{max(values)})" if len(values) > 1 else f"{med:g}"


for metric in ("o200k", "cl100k", "lines", "chars"):
    print(f"\n## {metric}: median (min–max) over runs {', '.join(RUNS)}\n")
    print("| task | " + " | ".join(LANGS) + " |")
    print("|---|" + "---:|" * len(LANGS))
    for task in TASKS:
        print(f"| {task} | " + " | ".join(cell([rows[(r, l, task)][metric] for r in RUNS]) for l in LANGS) + " |")
    totals = {l: [sum(rows[(r, l, t)][metric] for t in TASKS) for r in RUNS] for l in LANGS}
    print("| total | " + " | ".join(cell(totals[l]) for l in LANGS) + " |")
    base = statistics.median(totals["clojure"])
    print("| total vs clojure | " + " | ".join(f"{statistics.median(totals[l]) / base:.2f}x" for l in LANGS) + " |")
    no_http = {l: [sum(rows[(r, l, t)][metric] for t in TASKS if t != "shortener") for r in RUNS] for l in LANGS}
    base = statistics.median(no_http["clojure"])
    print("| without shortener vs clojure | " + " | ".join(f"{statistics.median(no_http[l]) / base:.2f}x" for l in LANGS) + " |")

with open(os.path.join(ROOT, "results", "measurements.csv"), "w") as out:
    out.write("run,language,task,file,o200k_tokens,cl100k_tokens,nonblank_lines,chars\n")
    for (run, lang, task), row in rows.items():
        out.write(f"{run},{lang},{task},{row['file']},{row['o200k']},{row['cl100k']},{row['lines']},{row['chars']}\n")
