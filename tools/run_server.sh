#!/usr/bin/env bash
# Boots the dev dedicated server with a Zombie City world, runs the given console commands, then stops.
# Usage: tools/run_server.sh [--fresh] [--level-type TYPE] "cmd1" "cmd2" ...   (log -> run-server/console.log)
set -u
cd "$(dirname "$0")/.."
FRESH=0; LEVEL=zombietakeover:zombie_city
while [[ "${1:-}" == --* ]]; do
  case "$1" in --fresh) FRESH=1; shift;; --level-type) LEVEL="$2"; shift 2;; *) break;; esac
done
mkdir -p run-server
echo "eula=true" > run-server/eula.txt
[[ $FRESH == 1 ]] && rm -rf run-server/world
cat > run-server/server.properties <<P
level-type=$LEVEL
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
  if [[ "$c" == sleep:* ]]; then sleep "${c#sleep:}"; else echo "$c" >&3; sleep 2; fi
done
echo "stop" >&3
for i in $(seq 1 120); do kill -0 $PID 2>/dev/null || break; sleep 1; done
kill $PID 2>/dev/null; exec 3>&-; rm -f "$FIFO"
grep -q 'Done (' run-server/console.log && echo "SERVER BOOTED" || echo "SERVER DID NOT BOOT"
