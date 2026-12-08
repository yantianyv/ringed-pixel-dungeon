#!/usr/bin/env bash
set -euo pipefail
export MSYS_NO_PATHCONV=1

ADB="${RPD_ADB:-/c/Program Files/Netease/MuMuPlayer/shell/adb.exe}"
"$ADB" forward tcp:8399 tcp:8399 >/dev/null

if [[ $# -eq 0 ]]; then
  echo "usage: adb_debug.sh state | cmd <command...>"
  exit 1
fi

if [[ "$1" == "state" ]]; then
  curl.exe --silent --show-error --max-time 30 http://127.0.0.1:8399/state
else
  curl.exe --silent --show-error --max-time 120 \
    -X POST --data-binary "$*" http://127.0.0.1:8399/cmd
fi
printf '\n'
