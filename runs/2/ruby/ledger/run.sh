#!/bin/sh
exec ruby "$(dirname "$0")/ledger.rb" "$@"
