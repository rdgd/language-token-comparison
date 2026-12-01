import json
import sys
from collections import Counter


def format_cents(cents: int) -> str:
    return f"{cents // 100}.{cents % 100:02d}"


def main(path: str) -> None:
    with open(path, encoding="utf-8") as f:
        payments = json.load(f)

    counts: Counter[str] = Counter()
    totals: Counter[str] = Counter()
    for payment in payments:
        if payment["status"] != "settled":
            continue
        counts[payment["merchant"]] += 1
        totals[payment["merchant"]] += payment["amount_cents"]

    top = sorted(totals, key=lambda merchant: (-totals[merchant], merchant))[:5]
    for merchant in top:
        print(f"{merchant}\t{counts[merchant]}\t{format_cents(totals[merchant])}")
    print(f"TOTAL\t{counts.total()}\t{format_cents(totals.total())}")


if __name__ == "__main__":
    main(sys.argv[1])
