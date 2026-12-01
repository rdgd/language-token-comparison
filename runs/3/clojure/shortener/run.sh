#!/usr/bin/env bash
set -euo pipefail
dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cp="$(cd "$dir" && clojure -Spath)"
exec java -cp "$dir/$cp" clojure.main -m shortener "$@"
