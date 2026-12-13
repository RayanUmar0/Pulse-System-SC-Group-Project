#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./compile.sh
exec java -cp 'build/classes:lib/mysql-connector-j-26.10.0.jar' pulse.Main
