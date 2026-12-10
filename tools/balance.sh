#!/usr/bin/env bash
# Runs N AI-only matches (no players, full timer, /tick sprint) on fresh Zombie City worlds and records each result.
# Usage: tools/balance.sh N [key=value ...]   e.g. tools/balance.sh 20 startingZombies=7 turretInfectionsTrigger=10
# LEVEL2=1 tools/balance.sh N ...  plays each game through Level 2 when it happens and records the final result
# (GAME OVER line) in run-server/balance-level2.csv instead.
# Config overrides go into the mod's common config for every run; everything else is the code's default.
# Rows are appended to run-server/balance.csv; the zombie win rate of this batch is printed at the end.
set -u
cd "$(dirname "$0")/.."
N="${1:?usage: tools/balance.sh N [key=value ...]}"; shift
OVERRIDES=("$@")
LEVEL2="${LEVEL2:-}"
CSV=run-server/balance.csv
[[ -n "$LEVEL2" ]] && CSV=run-server/balance-level2.csv
mkdir -p run-server/config
if [[ -n "$LEVEL2" ]]; then
  [[ -f $CSV ]] || echo "batch,overrides,level,result,ticks,zombies,humans,infections,cures" > "$CSV"
else
  [[ -f $CSV ]] || echo "batch,overrides,result,ticks,zombies,humans,infections,cures,turret,turretOnline" > "$CSV"
fi
level2s=0
BATCH=$(date +%s)
TAG="${OVERRIDES[*]:-defaults}"
wins=0; done_n=0
for run in $(seq 1 "$N"); do
  rm -rf run-server/world
  rm -f run-server/config/zombietakeover-common.toml
  # Stamp the current balance version, or the mod would reset these overrides to its defaults on load.
  grep -o 'BALANCE_VERSION = [0-9]*' src/main/java/com/zombietakeover/Config.java | sed 's/BALANCE_VERSION/configVersion/' > run-server/config/zombietakeover-common.toml
  for kv in "${OVERRIDES[@]}"; do echo "${kv%%=*} = ${kv#*=}" >> run-server/config/zombietakeover-common.toml; done
  START=$(date +%s)
  if [[ -n "$LEVEL2" ]]; then
    KEEP_CONFIG=1 tools/run_server.sh --fresh "zombietakeover sim" "waitfor:GAME OVER:2400" >/dev/null
    LINE=$(grep -o 'GAME OVER.*' run-server/console.log | tail -1)
  else
    KEEP_CONFIG=1 tools/run_server.sh --fresh "zombietakeover sim" "waitfor:MATCH END:900" >/dev/null
    LINE=$(grep -o 'MATCH END.*' run-server/console.log | tail -1)
  fi
  if [[ -z "$LINE" ]]; then echo "run $run: no end line (timeout or crash), skipped"; continue; fi
  get() { echo "$LINE" | grep -o "$1=[^ ]*" | cut -d= -f2; }
  if [[ -n "$LEVEL2" ]]; then
    echo "$BATCH,\"$TAG\",$(get level),$(get result),$(get ticks),$(get zombies),$(get humans),$(get infections),$(get cures)" >> "$CSV"
    [[ "$(get level)" == 2 ]] && level2s=$((level2s + 1))
  else
    echo "$BATCH,\"$TAG\",$(get result),$(get ticks),$(get zombies),$(get humans),$(get infections),$(get cures),$(get turret),$(get turretOnline)" >> "$CSV"
  fi
  done_n=$((done_n + 1)); [[ "$(get result)" == ZOMBIES ]] && wins=$((wins + 1))
  echo "run $run/$N ($(( $(date +%s) - START ))s): $LINE"
done
rm -f run-server/config/zombietakeover-common.toml
if [[ -n "$LEVEL2" ]]; then
  echo "BALANCE LEVEL2 [$TAG] zombies won $wins of $done_n ($level2s reached level 2)"
else
  echo "BALANCE [$TAG] zombies won $wins of $done_n"
fi
