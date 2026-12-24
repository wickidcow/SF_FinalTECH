#!/usr/bin/env bash
set -euo pipefail

# Build only. Never install a probe or launch a server from this script.
root="$(cd "$(dirname "$0")/../.." && pwd)"
out="${1:?Supply a new output directory}"
classpath="${2:?Supply the candidate, Legacy, server and library JARs as an absolute Java classpath}"
mkdir -- "$out"
mkdir "$out/classes"
git -C "$root" show cfd78995a061339a7f9160d9f6056440706737ae:src/main/java/io/taraxacum/libs/slimefun/dto/ItemValueTable.java |
    sed 's/^package .*/package proof;/;s/ItemValueTable/BaselineTable/g' > "$out/BaselineTable.java"
javac --release 21 -proc:none -encoding UTF-8 -cp "$classpath" -d "$out/classes" \
    "$out/BaselineTable.java" "$root/scripts/value-table/ValueProof.java"
cat > "$out/classes/plugin.yml" <<'YML'
name: ValueProof
version: '1'
main: proof.ValueProof
api-version: '1.21.11'
depend: [Slimefun, FinalTECH-Changed]
YML
jar --create --file "$out/ValueProof.jar" -C "$out/classes" .
