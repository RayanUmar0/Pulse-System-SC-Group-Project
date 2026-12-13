#!/usr/bin/env bash
# Applies database/migrations/*.sql to the EXISTING database, each file once (never drops data).
set -euo pipefail
cd "$(dirname "$0")"
./compile.sh
exec java -cp 'build/classes:lib/mysql-connector-j-26.10.0.jar' pulse.common.db.MigrationRunner
