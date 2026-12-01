"""Breaks each language's tokens down by kind, for the four tasks without the HTTP service.

Usage: uv run --with tiktoken python tools/composition.py > results/composition.md
"""
import collections
import csv
import os
import re

import tiktoken

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
enc = tiktoken.get_encoding("o200k_base")


def kind(token):
    stripped = token.strip()
    if not stripped:
        return "whitespace"
    if re.fullmatch(r"[()\[\]{}]+", stripped):
        return "brackets"
    if re.fullmatch(r"[^\w\s]+", stripped):
        return "other punctuation"
    return "words and identifiers"


KINDS = ["whitespace", "brackets", "other punctuation", "words and identifiers"]
stats = collections.defaultdict(collections.Counter)
with open(os.path.join(ROOT, "results", "measurements.csv")) as f:
    for row in csv.DictReader(f):
        if row["task"] == "shortener":
            continue
        text = open(os.path.join(ROOT, row["file"])).read()
        tokens = [enc.decode([t]) for t in enc.encode(text)]
        counts = stats[row["language"]]
        counts["tokens"] += len(tokens)
        counts["chars"] += len(text)
        for token in tokens:
            counts[kind(token)] += 1

print("o200k tokens over all three runs of payments, wordfreq, ledger and tree.\n")
print("| language | tokens | chars | chars per token | " + " | ".join(KINDS) + " |")
print("|---|---:|---:|---:|" + "---:|" * len(KINDS))
for language, c in stats.items():
    shares = " | ".join(f"{c[k] / c['tokens']:.0%}" for k in KINDS)
    print(f"| {language} | {c['tokens']} | {c['chars']} | {c['chars'] / c['tokens']:.2f} | {shares} |")

print("\nExamples:\n")
for sample in ["(defn merchant-totals [payments]", "def merchant_totals(payments):",
               "(let [{:keys [merchant total]} row]", "merchant-totals", "merchant_totals"]:
    print(f"- `{sample}` → {[enc.decode([t]) for t in enc.encode(sample)]}")
