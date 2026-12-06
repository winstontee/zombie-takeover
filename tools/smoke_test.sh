#!/usr/bin/env bash
# End-to-end check on a real dedicated server:
#  1. fresh Zombie City world -> /zombietakeover selftest, wait, selftest_ai, status
#  2. restart the same world -> status must show the match persisted and population not re-spawned
#  3. a normal world -> no match
#  4. an older config file gets its balance settings reset once (tools/config_reset_test.sh)
set -u
cd "$(dirname "$0")/.."
LOG=run-server/console.log
fail() { echo "SMOKE FAIL: $*"; exit 1; }

tools/run_server.sh --fresh "zombietakeover selftest" "sleep:8" "zombietakeover selftest" "sleep:20" "zombietakeover selftest_ai" "zombietakeover status" >/dev/null
cp $LOG run-server/smoke-1.log
grep -E "SELFTEST (PASS|FAIL)|STATUS" run-server/smoke-1.log | sed 's/.*\]: //'
grep -q "SELFTEST DONE ok" run-server/smoke-1.log || fail "selftest reported failures"
grep -q "SELFTEST FAIL" run-server/smoke-1.log && fail "a selftest check failed"
grep -q "SELFTEST_AI DONE" run-server/smoke-1.log || fail "selftest_ai did not run"
H1=$(grep -o 'STATUS city=true.*' run-server/smoke-1.log | tail -1 | grep -o 'humans=[0-9]*' | cut -d= -f2)

tools/run_server.sh "sleep:3" "zombietakeover status" >/dev/null
cp $LOG run-server/smoke-2.log
S2=$(grep -o 'STATUS city=true.*' run-server/smoke-2.log | tail -1)
echo "after restart: $S2"
echo "$S2" | grep -q "started=true populated=true" || fail "match did not persist across restart"
# selftest_ai smashes the turret last: it must stay gone (and not respawn) after the restart.
echo "$S2" | grep -q "turrets=0 turret=DESTROYED" || fail "a smashed antidote turret came back after restart"
H2=$(echo "$S2" | grep -o 'humans=[0-9]*' | cut -d= -f2)
[[ -n "$H1" && -n "$H2" && "$H2" -le "$H1" ]] || fail "population changed on restart ($H1 -> $H2)"

tools/run_server.sh --fresh --level-type minecraft:normal "zombietakeover status" >/dev/null
cp $LOG run-server/smoke-3.log
grep -q "STATUS city=false" run-server/smoke-3.log || fail "normal world was treated as a city"
echo "normal world: no match"

tools/config_reset_test.sh || fail "config balance reset"

for f in run-server/smoke-*.log; do
  if grep -E "Exception|ERROR" "$f" | grep -vE "yggdrasil|Yggdrasil|minecraftservices|UnknownHost|authlib" | grep -q .; then
    grep -nE "Exception|ERROR" "$f" | grep -vE "yggdrasil|Yggdrasil|minecraftservices|UnknownHost|authlib" | head -5
    fail "errors in $f"
  fi
done
echo "SMOKE PASS"
