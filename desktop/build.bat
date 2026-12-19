@echo off
mkdir bin 2>nul
javac -encoding UTF-8 -d bin src/game/*.java
echo Build done.
