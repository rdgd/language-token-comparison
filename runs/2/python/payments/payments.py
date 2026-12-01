import json
import sys
from collections import defaultdict


def format_cents(cents: int) -> str:
    return f"{cents // 100}.{cents % 100:02d}"


def main(path: str) -> None:
    with open(path, encoding="utf-8") as f:
        payments = json.load(f)

    counts: defaultdict[str, int] = defaultdict(int)
    totals: defaultdict[str, int] = defaultdict(int)
    for payment in payments:
        if payment["status"] != "settled":
            continue
        merchant = payment["merchant"]
        counts[merchant] += 1
        totals[merchant] += payment["amount_cents"]

    top = sorted(totals, key=lambda m: (-totals[m], m))[:5]
    for merchant in top:
        print(f"{merchant}\t{counts[merchant]}\t{format_cents(totals[merchant])}")
    print(f"TOTAL\t{sum(counts.values())}\t{format_cents(sum(totals.values()))}")


if __name__ == "__main__":
    main(sys.argv[1])
