#!/usr/bin/env bash
# Build web/life-of-cork.jar for the browser version (CheerpJ runs Java 17 at most).
set -e
cd "$(dirname "$0")"
if javac -version >/dev/null 2>&1; then run=""; else run="mise exec java@temurin-21 --"; fi
out="$(mktemp -d)"
$run javac --release 17 -d "$out" src/*.java
$run jar --create --file web/life-of-cork.jar --main-class LifeOfCork -C "$out" .
rm -rf "$out"
echo "Built web/life-of-cork.jar"
