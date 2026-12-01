#!/bin/sh
dir=$(cd "$(dirname "$0")" && pwd)
bin="$dir/.bin/main"
if [ ! -x "$bin" ] || [ "$dir/main.go" -nt "$bin" ]; then
	(cd "$dir" && go build -o "$bin" .) || exit 1
fi
exec "$bin" "$@"
