#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d); trap 'rm -rf "$classes"' EXIT
javac -d "$classes" glass/src/main/java/devine/hyper/glass/{GlassStyle,BoxBlur}.java platform/src/main/java/devine/hyper/platform/ElfInspector.java tests/HostTest.java
java -cp "$classes" devine.hyper.glass.HostTest "$@"
