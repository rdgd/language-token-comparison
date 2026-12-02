#!/usr/bin/env bash
cd "$(dirname "$0")"
export APP_ENV=production
exec bundle exec ruby shortener.rb "$@"
