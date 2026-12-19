#!/bin/bash
set -e
mkdir -p bin
javac -encoding UTF-8 -d bin src/game/*.java
echo "Сборка завершена. Запуск: java -cp bin game.Main"
