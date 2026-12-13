#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/classes
find src/main/java -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 \
  -cp 'lib/mysql-connector-j-26.10.0.jar' -d build/classes
printf 'PULSE compiled into build/classes\n'
