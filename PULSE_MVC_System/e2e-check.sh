#!/usr/bin/env bash
# Walks through every use case via the real Controllers + MySQL, then deletes its own "Zz"/e2e-* test rows.
set -euo pipefail
cd "$(dirname "$0")"
./compile.sh
mkdir -p build/e2e-classes
javac -encoding UTF-8 -cp 'build/classes;lib/mysql-connector-j-26.10.0.jar' -d build/e2e-classes \
  src/test/java/pulse/e2e/EndToEndCheck.java
java -cp 'build/classes;lib/mysql-connector-j-26.10.0.jar' pulse.common.db.MigrationRunner
exec java -cp 'build/classes;build/e2e-classes;lib/mysql-connector-j-26.10.0.jar' pulse.e2e.EndToEndCheck
