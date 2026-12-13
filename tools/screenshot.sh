#!/usr/bin/env bash
# Dev only: plays a screenshot script in a real client on a virtual display and copies the screenshots out.
# Usage: tools/screenshot.sh SCRIPT OUT_DIR      (script format: see client/dev/ShotDirector.java)
# Needs Xvfb and software OpenGL. Uses a flat world made once by the dedicated server (no match runs there).
set -u
cd "$(dirname "$0")/.."
SCRIPT=$(realpath "$1"); OUT=$(realpath -m "$2"); mkdir -p "$OUT"
SAVE=run-client/saves/zt_shots
if [[ ! -d $SAVE ]]; then
  tools/run_server.sh --fresh --level-type minecraft:flat "time set noon" >/dev/null
  mkdir -p run-client/saves && cp -r run-server/world "$SAVE"
fi
mkdir -p run-client
cat > run-client/options.txt <<'OPT'
version:3955
overrideWidth:1280
overrideHeight:720
guiScale:2
renderDistance:6
simulationDistance:6
pauseOnLostFocus:false
onboardAccessibility:false
skipMultiplayerWarning:true
tutorialStep:none
joinedFirstServer:true
fov:0.0
narrator:0
soundCategory_master:0.0
OPT
rm -rf run-client/screenshots
pkill -f "Xvfb :77" 2>/dev/null; sleep 1
Xvfb :77 -screen 0 1280x720x24 >/dev/null 2>&1 &
XPID=$!
sleep 2
DISPLAY=:77 LIBGL_ALWAYS_SOFTWARE=1 timeout 600 ./gradlew runClient -q -PquickPlay=zt_shots -Pshots="$SCRIPT" > run-client/shots-console.log 2>&1
kill $XPID 2>/dev/null
cp run-client/screenshots/*.png "$OUT"/ 2>/dev/null
grep -E "SHOTS|Exception" run-client/shots-console.log | sed 's/.*\]: //' | tail -20
ls "$OUT"
