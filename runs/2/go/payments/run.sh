#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
if [ ! -x "$dir/payments" ] || [ "$dir/main.go" -nt "$dir/payments" ]; then
	(cd "$dir" && go build -o payments .)
fi
exec "$dir/payments" "$@"
