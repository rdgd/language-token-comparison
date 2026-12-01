#!/bin/sh
dir=$(cd "$(dirname "$0")" && pwd)
cp=$(cd "$dir" && clojure -Spath)
exec java -cp "$dir/src:$cp" clojure.main -m shortener "$@"
