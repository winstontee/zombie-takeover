#!/usr/bin/env bash
# Boots the dev dedicated server with a Capybara Wetlands world, runs the given console commands, then stops.
# Usage: tools/run_server.sh [--fresh] [--level-type TYPE] "cmd1" "cmd2" ...   (log -> run-server/console.log)
#   "sleep:N" waits N seconds; "waitfor:TEXT:SECS" waits until the log contains TEXT (or SECS pass).
#   --fresh deletes the world and the mod config, so a run uses the code's defaults unless a caller writes one.
set -u
cd "$(dirname "$0")/.."
FRESH=0; LEVEL=capybarasurvival:wetlands
while [[ "${1:-}" == --* ]]; do
  case "$1" in --fresh) FRESH=1; shift;; --level-type) LEVEL="$2"; shift 2;; *) break;; esac
done
mkdir -p run-server
echo "eula=true" > run-server/eula.txt
[[ $FRESH == 1 ]] && rm -rf run-server/world && [[ -z "${KEEP_CONFIG:-}" ]] && rm -f run-server/config/capybarasurvival-common.toml
cat > run-server/server.properties <<P
level-type=$LEVEL
level-seed=${SEED:-capybara}
online-mode=false
view-distance=8
simulation-distance=8
spawn-protection=0
P
FIFO=$(mktemp -u); mkfifo "$FIFO"
( ./gradlew runServer -q < "$FIFO" > run-server/console.log 2>&1 ) &
PID=$!
exec 3>"$FIFO"
for i in $(seq 1 600); do grep -q 'Done (' run-server/console.log 2>/dev/null && break; kill -0 $PID 2>/dev/null || break; sleep 1; done
for c in "$@"; do
  if [[ "$c" == sleep:* ]]; then sleep "${c#sleep:}"
  elif [[ "$c" == waitfor:* ]]; then
    rest="${c#waitfor:}"; text="${rest%:*}"; secs="${rest##*:}"
    for i in $(seq 1 "$secs"); do grep -q "$text" run-server/console.log && break; kill -0 $PID 2>/dev/null || break; sleep 1; done
  else echo "$c" >&3; sleep 2; fi
done
echo "stop" >&3
for i in $(seq 1 120); do kill -0 $PID 2>/dev/null || break; sleep 1; done
kill $PID 2>/dev/null; exec 3>&-; rm -f "$FIFO"
grep -q 'Done (' run-server/console.log && echo "SERVER BOOTED" || echo "SERVER DID NOT BOOT"
