#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
if [ ! -x "$dir/ledger" ] || [ "$dir/main.go" -nt "$dir/ledger" ]; then
	(cd "$dir" && go build -o ledger .)
fi
exec "$dir/ledger" "$@"
