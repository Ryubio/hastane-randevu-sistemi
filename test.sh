#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./build.sh
rm -rf build/test-classes && mkdir -p build/test-classes
javac -encoding UTF-8 -d build/test-classes -cp "build/classes:lib/*" $(find src/test/java -name "*.java")
java -cp "build/test-classes:build/classes:lib/*" com.hastane.BusinessRulesTest
