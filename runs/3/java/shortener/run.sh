#!/bin/sh
DIR="$(cd "$(dirname "$0")" && pwd)"
exec java --class-path "$DIR/../lib/*" "$DIR/Main.java" "$@"
