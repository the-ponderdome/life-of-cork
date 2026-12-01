#!/usr/bin/env bash
# Compile and launch Life of Cork (needs Java 11+)
cd "$(dirname "$0")"
mkdir -p out
javac -d out src/*.java && java -cp out LifeOfCork
