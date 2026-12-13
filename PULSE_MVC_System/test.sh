#!/usr/bin/env bash
# Plain-Java checks (no JUnit): Validator rules, slot splitting, file signatures, migration splitting.
set -euo pipefail
cd "$(dirname "$0")"
./compile.sh
mkdir -p build/test-classes
javac -encoding UTF-8 -cp 'build/classes:lib/mysql-connector-j-26.10.0.jar' -d build/test-classes \
  src/test/java/pulse/common/validation/ValidatorTest.java
java -ea -cp 'build/classes:build/test-classes:lib/mysql-connector-j-26.10.0.jar' pulse.common.validation.ValidatorTest
