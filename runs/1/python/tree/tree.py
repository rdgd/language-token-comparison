import json
import sys
from collections.abc import Iterator
from typing import Any


def leaves(node: Any, path: str, is_root: bool = False) -> Iterator[tuple[str, Any]]:
    match node:
        case dict() if node:
            for key, value in node.items():
                yield from leaves(value, key if is_root else f"{path}.{key}")
        case list() if node:
            for index, value in enumerate(node):
                yield from leaves(value, f"{path}[{index}]")
        case _:
            yield path, node


def main() -> None:
    document = json.load(sys.stdin)
    for path, value in sorted(leaves(document, "", is_root=True), key=lambda leaf: leaf[0]):
        print(f"{path} {json.dumps(value)}")


if __name__ == "__main__":
    main()
