#!/bin/sh
exec ruby "$(dirname "$0")/payments.rb" "$@"
