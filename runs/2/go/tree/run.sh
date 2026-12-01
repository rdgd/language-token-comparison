#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
if [ ! -x "$dir/tree" ] || [ "$dir/main.go" -nt "$dir/tree" ]; then
	(cd "$dir" && go build -o tree .)
fi
exec "$dir/tree" "$@"
