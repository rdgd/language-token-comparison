#!/bin/sh
exec uv run --quiet --no-project --python 3.13 --with flask==3.1.3 python "$(dirname "$0")/shortener.py" "$@"
