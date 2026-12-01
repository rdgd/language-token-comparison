import re
import sys
from collections import Counter


def main(n: int) -> None:
    text = sys.stdin.buffer.read().lower()
    words = Counter(w.decode() for w in re.findall(rb"[a-z]{3,}", text))
    ranked = sorted(words.items(), key=lambda item: (-item[1], item[0]))
    for word, count in ranked[:n]:
        print(f"{word} {count}")


if __name__ == "__main__":
    main(int(sys.argv[1]))
