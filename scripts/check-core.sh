#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/compile-core.sh demo/*.java
java -cp target/demo demo.CoreChecks
