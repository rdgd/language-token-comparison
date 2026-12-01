import json
import sys
from collections.abc import Iterator
from typing import Any


def leaves(value: Any, path: str) -> Iterator[tuple[str, str]]:
    if isinstance(value, dict) and value:
        for key, child in value.items():
            yield from leaves(child, f"{path}.{key}" if path else key)
    elif isinstance(value, list) and value:
        for index, child in enumerate(value):
            yield from leaves(child, f"{path}[{index}]")
    else:
        yield path, json.dumps(value)


def main() -> None:
    document = json.load(sys.stdin)
    lines = sorted(leaves(document, ""), key=lambda item: item[0].encode())
    for path, value in lines:
        print(f"{path} {value}")


if __name__ == "__main__":
    main()
