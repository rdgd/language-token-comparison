import json
import sys
from collections import defaultdict
from pathlib import Path


def format_cents(cents: int) -> str:
    return f"{cents // 100}.{cents % 100:02d}"


def main() -> None:
    payments = json.loads(Path(sys.argv[1]).read_text())

    counts: defaultdict[str, int] = defaultdict(int)
    totals: defaultdict[str, int] = defaultdict(int)
    for payment in payments:
        if payment["status"] != "settled":
            continue
        counts[payment["merchant"]] += 1
        totals[payment["merchant"]] += payment["amount_cents"]

    top = sorted(totals, key=lambda merchant: (-totals[merchant], merchant))[:5]
    for merchant in top:
        print(f"{merchant}\t{counts[merchant]}\t{format_cents(totals[merchant])}")
    print(f"TOTAL\t{sum(counts.values())}\t{format_cents(sum(totals.values()))}")


if __name__ == "__main__":
    main()
