#!/usr/bin/env bash
# Mujeeb ke black box tests: (1) Search Lab Tests screen, (2) Mujeeb ke sab use cases (system).
# Asal Controllers + MySQL use hote hain. Test rows ("Zz Bb", bb-*@pulse.test) aakhir mein delete ho jati hain.
# Chalane ka tareeqa (project folder se):  ./blackbox-tests/mujeeb/run-blackbox-mujeeb.sh
set -uo pipefail
cd "$(dirname "$0")/../.."
./compile.sh || exit 1
CP='build/classes:lib/mysql-connector-j-26.10.0.jar'
mkdir -p build/blackbox-classes
javac -encoding UTF-8 -cp "$CP" -d build/blackbox-classes blackbox-tests/mujeeb/*.java || exit 1
status=0
echo "=== 1. Black box test: Search Lab Tests screen ==="
java -cp "$CP:build/blackbox-classes" pulse.blackbox.mujeeb.SearchLabTestBlackBoxTest || status=1
echo
echo "=== 2. Black box test: Mujeeb ke sab use cases (system) ==="
java -cp "$CP:build/blackbox-classes" pulse.blackbox.mujeeb.SystemBlackBoxTest || status=1
echo
echo "Result tables: blackbox-tests/mujeeb/RESULTS_SEARCH_LAB_TEST.md aur RESULTS_SYSTEM.md"
exit $status
