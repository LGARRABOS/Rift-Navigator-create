#!/bin/bash
# Draws the abyss dungeon outside the game and writes images: bash tools/abyss/voir.sh <output folder> <list of views> [seed]
# Java 21 only. The check (holes, overlapping rooms, corridors, access on foot) is printed every time.
cd "$(dirname "$0")/../.."; S=src/main/java/team/useless/therift/dimension/abyss; O=$(mktemp -d)
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
mkdir -p "$1"
javac -d "$O" $S/Abyss{Cells,Style,Build,Well,Quarters,Worlds,Finish,Prison,Factory,Draw}.java tools/abyss/AbyssTool.java && java -Xmx5g ${W:+-Dw=$W} ${MARCHE:+-Dmarche=$MARCHE} ${COLONNE:+-Dcolonne=$COLONNE} ${FREE:+-DprisonFree=true} ${TRACE:+-Dtrace=$TRACE} -cp "$O" team.useless.therift.dimension.abyss.AbyssTool src/main/resources/assets/therift "$1" "${3:-2026}" "$2"
rm -rf "$O"
