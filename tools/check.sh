#!/usr/bin/env bash
# Usage: tools/check.sh [runs/N]
# Runs every implementation of the CLI tasks in a run on the shared inputs and diffs
# each output against runs/1/clojure, whose output was checked by hand against the spec.
set -u
cd "$(dirname "$0")/.."
run_dir=${1:-runs/1}
langs=(clojure python typescript java go ruby)
out=$(mktemp -d)
status=0
run() {
  local r=$1/$2/run.sh
  case $2 in
    payments) "$r" inputs/payments.json ;;
    wordfreq) "$r" 10 < inputs/words.txt ;;
    ledger)   "$r" < inputs/ledger.txt ;;
    tree)     "$r" < inputs/tree.json ;;
  esac
}
for task in payments wordfreq ledger tree; do
  run runs/1/clojure "$task" > "$out/ref.$task" 2>/dev/null
  for lang in "${langs[@]}"; do
    run "$run_dir/$lang" "$task" > "$out/$lang.$task" 2> "$out/$lang.$task.err" || echo "  $lang/$task exited non-zero"
    if ! diff -q "$out/ref.$task" "$out/$lang.$task" > /dev/null; then
      echo "MISMATCH $run_dir $task: $lang"; diff "$out/ref.$task" "$out/$lang.$task" | head -20; status=1
    fi
  done
  echo "$run_dir $task: checked"
done
exit $status
