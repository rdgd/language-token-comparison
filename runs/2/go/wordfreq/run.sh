#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
if [ ! -x "$dir/wordfreq" ] || [ "$dir/main.go" -nt "$dir/wordfreq" ]; then
	(cd "$dir" && go build -o wordfreq .)
fi
exec "$dir/wordfreq" "$@"
