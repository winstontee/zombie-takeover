#!/usr/bin/env bash
# The balance reset on a real server: an older config file (no configVersion) gets its balance settings reset to the
# shipped defaults once, keeps everything else, and a current file is left alone.
set -u
cd "$(dirname "$0")/.."
CFG=run-server/config/zombietakeover-common.toml
fail() { echo "CONFIG RESET FAIL: $*"; exit 1; }
val() { grep -E "^\s*$1\s*=" "$CFG" | head -1 | sed 's/.*=\s*//; s/\s*$//'; }
VER=$(grep -o 'BALANCE_VERSION = [0-9]*' src/main/java/com/zombietakeover/Config.java | grep -o '[0-9]*$')

mkdir -p run-server/config
printf 'timerMinutes = 20\nwaveSize = 9\nstartingZombies = 5\ncivilianLootChance = 7\n' > "$CFG"
KEEP_CONFIG=1 tools/run_server.sh --fresh "zombietakeover status" >/dev/null
[[ "$(val startingZombies)" == 30 ]] || fail "old file: startingZombies=$(val startingZombies), expected the default 30"
[[ "$(val civilianLootChance)" == 20 ]] || fail "old file: civilianLootChance=$(val civilianLootChance), expected the default 20"
[[ "$(val timerMinutes)" == 15 ]] || fail "old file: timerMinutes=$(val timerMinutes), expected the new 15-minute default"
[[ "$(val waveSize)" == 9 ]] || fail "old file: waveSize=$(val waveSize), a non-balance setting must be kept"
[[ "$(val configVersion)" == "$VER" ]] || fail "old file: configVersion=$(val configVersion), expected $VER"
echo "old config: balance and timer reset, waveSize kept"

printf 'configVersion = %s\nstartingZombies = 7\n' "$VER" > "$CFG"
KEEP_CONFIG=1 tools/run_server.sh --fresh "zombietakeover status" >/dev/null
[[ "$(val startingZombies)" == 7 ]] || fail "current file: startingZombies=$(val startingZombies), a player's own setting must be kept"
echo "current config: left alone"
rm -f "$CFG"
echo "CONFIG RESET PASS"
