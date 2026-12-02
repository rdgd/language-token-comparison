#!/bin/sh
dir="$(cd "$(dirname "$0")" && pwd)"
BUNDLE_GEMFILE="$dir/Gemfile" exec bundle exec ruby "$dir/shortener.rb" "$@"
