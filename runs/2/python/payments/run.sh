#!/bin/sh
exec python3.13 "$(dirname "$0")/payments.py" "$@"
