#!/usr/bin/env bash
# End-to-end check on a real dedicated server:
#  1. fresh Capybara Wetlands world -> /capybara selftest, status
#  2. restart the same world -> runs persisted
#  3. a normal world -> the mod stays out of the way
set -u
cd "$(dirname "$0")/.."
LOG=run-server/console.log
fail() { echo "SMOKE FAIL: $*"; exit 1; }

tools/run_server.sh --fresh "sleep:5" "capybara selftest" "waitfor:SELFTEST DONE:240" "capybara status" >/dev/null
cp $LOG run-server/smoke-1.log
grep -E "SELFTEST (PASS|FAIL|DONE)|STATUS" run-server/smoke-1.log | sed 's/.*\]: //'
grep -q "SELFTEST DONE ok" run-server/smoke-1.log || fail "selftest reported failures"
R1=$(grep -o 'RUNS .*' run-server/smoke-1.log | tail -1)

tools/run_server.sh "sleep:3" "capybara status" >/dev/null
cp $LOG run-server/smoke-2.log
R2=$(grep -o 'RUNS .*' run-server/smoke-2.log | tail -1)
echo "runs before restart: $R1 / after: $R2"
[[ -n "$R1" && "$R1" == "$R2" ]] || fail "runs did not persist across restart"
echo "$R2" | grep -q "best_total=0" && fail "no best run was saved"

tools/run_server.sh --fresh --level-type minecraft:normal "capybara status" "capybara selftest" "waitfor:SELFTEST DONE:60" >/dev/null
cp $LOG run-server/smoke-3.log
grep -q "STATUS wetlands=false" run-server/smoke-3.log || fail "normal world was treated as Wetlands"
grep -E "SELFTEST (PASS|FAIL|DONE)" run-server/smoke-3.log | sed 's/.*\]: //'
grep -q "SELFTEST DONE ok" run-server/smoke-3.log || fail "a player in a normal world was changed"
echo "normal world: wetlands=false, player untouched"

for f in run-server/smoke-*.log; do
  if grep -E "Exception|ERROR" "$f" | grep -vE "yggdrasil|Yggdrasil|minecraftservices|UnknownHost|authlib" | grep -q .; then
    grep -nE "Exception|ERROR" "$f" | grep -vE "yggdrasil|Yggdrasil|minecraftservices|UnknownHost|authlib" | head -5
    fail "errors in $f"
  fi
done
echo "SMOKE PASS"
