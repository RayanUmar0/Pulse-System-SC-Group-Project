#!/usr/bin/env bash
# Read-only look inside the PULSE database (uses config/db.properties, only runs SELECT).
#   ./db-view.sh                 every table with its row count
#   ./db-view.sh users           all user accounts (password hashes hidden)
#   ./db-view.sh <table_name>    newest 50 rows of that table
set -euo pipefail
cd "$(dirname "$0")"
./compile.sh > /dev/null
mkdir -p build/db-check-classes
javac -encoding UTF-8 -cp 'build/classes;lib/mysql-connector-j-26.10.0.jar' \
  -d build/db-check-classes src/test/java/pulse/common/db/DatabaseViewer.java
exec java -cp 'build/classes;build/db-check-classes;lib/mysql-connector-j-26.10.0.jar' pulse.common.db.DatabaseViewer "$@"
