#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p res/drawable-nodpi out
c++ -std=c++17 -O3 art/sky.cpp -o out/sky
node glass.cjs
node art/encode.cjs
node art/dissolve.cjs
node art/highlight.cjs
node frames.cjs
