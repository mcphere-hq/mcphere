#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p target/demo
j=src/main/java/ru/mcphere
java -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -d target/demo \
  "$j"/{catalog,identity,compatibility,configuration,discovery}/*.java "$j/sources/Samples.java" "$j/sources/RegistryPage.java" "$j/sources/GitHubReadme.java" "$j/sources/GitHubClaims.java" "$@"
