#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
if [ ! -x "$dir/shortener" ] || [ "$dir/main.go" -nt "$dir/shortener" ]; then
	(cd "$dir" && go build -o shortener .)
fi
exec "$dir/shortener" "$@"
