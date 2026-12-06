#!/usr/bin/env bash
# Runs N AI-only matches (no players, full timer, /tick sprint) on fresh Zombie City worlds and records each result.
# Usage: tools/balance.sh N [key=value ...]   e.g. tools/balance.sh 20 startingZombies=7 turretInfectionsTrigger=10
# Config overrides go into the mod's common config for every run; everything else is the code's default.
# Rows are appended to run-server/balance.csv; the zombie win rate of this batch is printed at the end.
set -u
cd "$(dirname "$0")/.."
N="${1:?usage: tools/balance.sh N [key=value ...]}"; shift
OVERRIDES=("$@")
CSV=run-server/balance.csv
mkdir -p run-server/config
[[ -f $CSV ]] || echo "batch,overrides,result,ticks,zombies,humans,infections,cures,turret,turretOnline" > "$CSV"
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
  KEEP_CONFIG=1 tools/run_server.sh --fresh "zombietakeover sim" "waitfor:MATCH END:900" >/dev/null
  LINE=$(grep -o 'MATCH END.*' run-server/console.log | tail -1)
  if [[ -z "$LINE" ]]; then echo "run $run: no MATCH END (timeout or crash), skipped"; continue; fi
  get() { echo "$LINE" | grep -o "$1=[^ ]*" | cut -d= -f2; }
  echo "$BATCH,\"$TAG\",$(get result),$(get ticks),$(get zombies),$(get humans),$(get infections),$(get cures),$(get turret),$(get turretOnline)" >> "$CSV"
  done_n=$((done_n + 1)); [[ "$(get result)" == ZOMBIES ]] && wins=$((wins + 1))
  echo "run $run/$N ($(( $(date +%s) - START ))s): $LINE"
done
rm -f run-server/config/zombietakeover-common.toml
echo "BALANCE [$TAG] zombies won $wins of $done_n"
