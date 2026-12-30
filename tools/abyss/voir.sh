#!/bin/bash
# Dessine le donjon de l'abime hors du jeu et ecrit des images : bash tools/abyss/voir.sh <dossier de sortie> <liste de vues> [graine]
# Java 21 seulement. Le controle (trous, salles superposees, couloirs, acces a pied) s'affiche a chaque fois.
cd "$(dirname "$0")/../.."; S=src/main/java/fr/luc/therift/dimension/abyss; O=$(mktemp -d)
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
mkdir -p "$1"
javac -d "$O" $S/Abyss{Cells,Style,Build,Well,Quarters,Worlds,Finish,Draw}.java tools/abyss/AbyssTool.java && java -Xmx5g ${W:+-Dw=$W} ${TRACE:+-Dtrace=$TRACE} -cp "$O" fr.luc.therift.dimension.abyss.AbyssTool src/main/resources/assets/therift "$1" "${3:-2026}" "$2"
rm -rf "$O"
