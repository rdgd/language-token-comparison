#!/bin/sh
exec ruby "$(dirname "$0")/wordfreq.rb" "$@"
