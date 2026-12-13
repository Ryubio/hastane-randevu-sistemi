#!/usr/bin/env bash
# Maven olmadan derleme: yalnızca JDK 17+ gerekir.
set -euo pipefail
cd "$(dirname "$0")"
rm -rf build/classes && mkdir -p build/classes
javac -encoding UTF-8 -d build/classes -cp "lib/*" $(find src/main/java -name "*.java")
cp -r src/main/resources/. build/classes/
echo "Derleme tamamlandı: build/classes"
