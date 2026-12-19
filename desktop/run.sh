#!/bin/bash
cd "$(dirname "$0")"
if [ ! -d bin ]; then ./build.sh; fi
java -cp bin game.Main
