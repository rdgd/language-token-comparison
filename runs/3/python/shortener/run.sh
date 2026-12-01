#!/bin/sh
dir="$(cd "$(dirname "$0")" && pwd)"
exec uv run --quiet --frozen --project "$dir" python "$dir/app.py" "$@"
