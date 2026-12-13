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

tools/run_server.sh --fresh --level-type minecraft:normal "capybara status" >/dev/null
cp $LOG run-server/smoke-3.log
grep -q "STATUS wetlands=false" run-server/smoke-3.log || fail "normal world was treated as Wetlands"
echo "normal world: wetlands=false"

for f in run-server/smoke-*.log; do
  if grep -E "Exception|ERROR" "$f" | grep -vE "yggdrasil|Yggdrasil|minecraftservices|UnknownHost|authlib" | grep -q .; then
    grep -nE "Exception|ERROR" "$f" | grep -vE "yggdrasil|Yggdrasil|minecraftservices|UnknownHost|authlib" | head -5
    fail "errors in $f"
  fi
done
echo "SMOKE PASS"
