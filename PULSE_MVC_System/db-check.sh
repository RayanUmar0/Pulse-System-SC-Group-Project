#!/usr/bin/env bash
# Connects to MySQL with config/db.properties and checks that every PULSE table can be read.
set -euo pipefail
cd "$(dirname "$0")"
./compile.sh
mkdir -p build/db-check-classes
javac -encoding UTF-8 -cp 'build/classes:lib/mysql-connector-j-26.10.0.jar' \
  -d build/db-check-classes src/test/java/pulse/common/db/DatabaseCheck.java
exec java -cp 'build/classes:build/db-check-classes:lib/mysql-connector-j-26.10.0.jar' pulse.common.db.DatabaseCheck
