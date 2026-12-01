#!/bin/sh
exec uv run --quiet --python 3.13 --with flask python "$(dirname "$0")/shortener.py" "$@"
