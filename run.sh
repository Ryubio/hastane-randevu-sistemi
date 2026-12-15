#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[ -d build/classes ] || ./build.sh
java -cp "build/classes:lib/*" com.hastane.Main "$@"
