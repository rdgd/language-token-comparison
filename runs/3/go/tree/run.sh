#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
go build -C "$dir" -o bin/tree .
exec "$dir/bin/tree" "$@"
