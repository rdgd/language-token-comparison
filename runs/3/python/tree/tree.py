import json
import sys
from collections.abc import Iterator
from typing import Any


def leaves(node: Any, path: str) -> Iterator[tuple[str, Any]]:
    if isinstance(node, dict) and node:
        for key, value in node.items():
            yield from leaves(value, f"{path}.{key}" if path else key)
    elif isinstance(node, list) and node:
        for index, value in enumerate(node):
            yield from leaves(value, f"{path}[{index}]")
    else:
        yield path, node


def main() -> None:
    document = json.load(sys.stdin)
    lines = [(path.encode(), f"{path} {json.dumps(value)}") for path, value in leaves(document, "")]
    for _, line in sorted(lines):
        print(line)


if __name__ == "__main__":
    main()
