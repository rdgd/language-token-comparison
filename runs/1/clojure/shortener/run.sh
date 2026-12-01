#!/usr/bin/env bash
set -euo pipefail
dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
classpath="$(cd "$dir" && clojure -Spath)"
exec java -cp "$dir/src:$classpath" clojure.main -m shortener "$@"
