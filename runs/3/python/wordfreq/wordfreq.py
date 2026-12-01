import re
import sys
from collections import Counter


def main(n: int) -> None:
    text = sys.stdin.buffer.read().decode("ascii", errors="replace").lower()
    counts = Counter(word for word in re.findall(r"[a-z]+", text) if len(word) >= 3)
    ranked = sorted(counts.items(), key=lambda item: (-item[1], item[0]))
    for word, count in ranked[:n]:
        print(f"{word} {count}")


if __name__ == "__main__":
    main(int(sys.argv[1]))
