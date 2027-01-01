#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p dist
rm -rf target/demo
bash scripts/compile-core.sh demo/{Demo,DemoMcp,QmdPreview,LocalFile,MemoryStore,WireJson}.java
java -m jdk.jartool/sun.tools.jar.Main --create --file dist/mcphere-demo.jar --main-class demo.Demo \
  -C target/demo . -C . LICENSE -C src/main/resources templates -C src/main/resources static
