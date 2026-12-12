#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d); trap 'rm -rf "$classes"' EXIT
javac -d "$classes" hardware/src/main/java/devine/hyper/hardware/*.java tests/HardwareTest.java research/cit/reconstructed/BatterySoh.java
java -cp "$classes" HardwareTest
java -cp "$classes" BatterySoh
