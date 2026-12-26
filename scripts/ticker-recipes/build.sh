#!/usr/bin/env bash
set -euo pipefail

# Build only. Never install a probe or launch a server from this script.
root="$(cd "$(dirname "$0")/../.." && pwd)"
out="${1:?Supply a new output directory}"
classpath="${2:?Supply the candidate, Legacy, server and library JARs as an absolute Java classpath}"
mkdir -- "$out"
mkdir "$out/classes"
javac --release 21 -proc:none -encoding UTF-8 -cp "$classpath" -d "$out/classes" \
    "$root/scripts/ticker-recipes/TickerRecipeProof.java"
cat > "$out/classes/plugin.yml" <<'YML'
name: TickerRecipeProof
version: '1'
main: proof.TickerRecipeProof
api-version: '1.21.11'
depend: [Slimefun, FinalTECH-Changed]
YML
jar --create --file "$out/TickerRecipeProof.jar" -C "$out/classes" .
