#!/usr/bin/env bash
set -e
mkdir -p out
javac -encoding UTF-8 -d out src/ru/mirea/configlang/*.java
java -cp out ru.mirea.configlang.Main
