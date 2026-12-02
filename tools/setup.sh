#!/usr/bin/env bash
# Installs what every implementation's run.sh expects to find locally.
set -eu
cd "$(dirname "$0")/.."
maven=https://repo1.maven.org/maven2/com/fasterxml/jackson/core
for run in runs/*; do
  version=$([ "$run" = runs/2 ] && echo 2.17.2 || echo 2.18.2)
  mkdir -p "$run/java/lib"
  for artifact in jackson-annotations jackson-core jackson-databind; do
    jar="$run/java/lib/$artifact-$version.jar"
    [ -f "$jar" ] || curl -fsSL -o "$jar" "$maven/$artifact/$version/$artifact-$version.jar"
  done
  for dir in "$run"/typescript/*/; do (cd "$dir" && npm ci --silent); done
  for dir in "$run"/clojure/*/; do (cd "$dir" && clojure -P > /dev/null); done
done
(cd runs/3/python/shortener && uv sync --frozen --quiet)
for dir in runs/*/ruby/shortener; do (cd "$dir" && bundle config set --local path vendor/bundle && bundle install --quiet); done
