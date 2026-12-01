#!/bin/sh
set -e
dir=$(cd "$(dirname "$0")" && pwd)
go build -C "$dir" -o bin/shortener .
exec "$dir/bin/shortener" "$@"
