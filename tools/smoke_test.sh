#!/usr/bin/env bash
# End-to-end check on a real dedicated server:
#  1. fresh Zombie City world -> /zombietakeover selftest, wait, selftest_ai, status
#  2. restart the same world -> status must show the match persisted and population not re-spawned
#  3. Level 2: change-over, restart in the middle, win by wiping the zombies out; then Level 2 after a human win
#  4. a normal world -> no match
#  5. an older config file gets its balance settings reset once (tools/config_reset_test.sh)
set -u
cd "$(dirname "$0")/.."
LOG=run-server/console.log
fail() { echo "SMOKE FAIL: $*"; exit 1; }

tools/run_server.sh --fresh "zombietakeover selftest" "sleep:8" "zombietakeover selftest" "sleep:20" "zombietakeover selftest_ai" "zombietakeover status" "zombietakeover selftest_guns" >/dev/null
cp $LOG run-server/smoke-1.log
grep -E "SELFTEST (PASS|FAIL)|STATUS" run-server/smoke-1.log | sed 's/.*\]: //'
grep -q "SELFTEST DONE ok" run-server/smoke-1.log || fail "selftest reported failures"
grep -q "SELFTEST FAIL" run-server/smoke-1.log && fail "a selftest check failed"
grep -q "SELFTEST_GUNS ok" run-server/smoke-1.log || fail "gun trigger/magazine/reload checks failed"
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

# Level 2: run Level 1's clock out, check the change-over, restart mid-Level 2, then wipe the zombies out.
tools/run_server.sh --fresh "zombietakeover selftest_level2 1" "sleep:8" "zombietakeover selftest_level2 2" "sleep:28" "zombietakeover selftest_level2 3" "sleep:3" >/dev/null
cp $LOG run-server/smoke-4.log
grep -E "SELFTEST (PASS|FAIL)" run-server/smoke-4.log | sed 's/.*\]: //'
grep -q "SELFTEST_L2 STEP 3 ok" run-server/smoke-4.log || fail "level 2 change-over checks failed"
tools/run_server.sh "sleep:3" "zombietakeover status" "sleep:4" "zombietakeover selftest_level2 4" "sleep:8" "zombietakeover selftest_level2 5" >/dev/null
cp $LOG run-server/smoke-5.log
grep -E "SELFTEST (PASS|FAIL)" run-server/smoke-5.log | sed 's/.*\]: //'
grep -q "LEVEL2 BUILT" run-server/smoke-5.log && fail "the underground was rebuilt after a restart"
grep -q "SELFTEST_L2 STEP 4 ok" run-server/smoke-5.log || fail "level 2 checks after restart failed"
grep -q "GAME OVER level=2 result=HUMANS" run-server/smoke-5.log || fail "wiping out the zombies did not win level 2"
grep -q "SELFTEST FAIL" run-server/smoke-4.log run-server/smoke-5.log && fail "a level 2 check failed"
echo "level 2: ok"

# Level 2 after a human win: players come back as zombies, both sides topped up, time-out goes to the humans.
tools/run_server.sh --fresh "zombietakeover selftest_level2 6" "sleep:8" "zombietakeover selftest_level2 7" "sleep:28" "zombietakeover selftest_level2 8" "sleep:3" "zombietakeover selftest_level2 9" "zombietakeover selftest_level2 10" "zombietakeover start" "sleep:6" "zombietakeover selftest_level2 11" >/dev/null
cp $LOG run-server/smoke-6.log
grep -E "SELFTEST (PASS|FAIL)" run-server/smoke-6.log | sed 's/.*\]: //'
grep -q "SELFTEST FAIL" run-server/smoke-6.log && fail "a level 2 after-human-win check failed"
grep -q "SELFTEST_L2 STEP 9 ok" run-server/smoke-6.log || fail "level 2 after a human win did not finish"
grep -q "GAME OVER level=2 result=HUMANS" run-server/smoke-6.log || fail "the zombies' comeback running out of time did not go to the humans"
grep -q "SELFTEST_L2 STEP 11 ok" run-server/smoke-6.log || fail "a new match in the same world did not start again"
echo "level 2 after a human win: ok"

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
