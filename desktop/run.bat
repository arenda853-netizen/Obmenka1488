@echo off
cd /d %~dp0
if not exist bin call build.bat
java -cp bin game.Main
