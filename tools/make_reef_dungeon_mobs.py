"""Creatures du donjon des recifs : lit leurs .bbmodel dans blockbench/creatures, ecrit client/ReefDungeonModels.java et copie les textures.
Les animations sont dans client/ReefDungeonClient. Lancer depuis la racine : python tools/make_reef_dungeon_mobs.py"""
import json
import shutil

from make_reef_creatures import ASSETS, ROOT, SRC, camel, mesh

OUT = ROOT / 'src/main/java/fr/luc/therift/dimension/client/ReefDungeonModels.java'
MODELS = ['reef_hermit', 'reef_hermit_bare', 'reef_hermit_deep', 'moss_crab', 'spitting_jar', 'spear_fish', 'rolling_urchin', 'reef_shell']

parts = []
for name in MODELS:
    m = json.loads((SRC / f'{name}.bbmodel').read_text(encoding='utf8'))
    code, _, _ = mesh(m)
    res = m['resolution']
    parts.append(f'    static LayerDefinition {camel(name)}() {{\n        MeshDefinition mesh = new MeshDefinition();\n        PartDefinition root = mesh.getRoot();\n'
                 + '\n'.join(code) + f'\n        return LayerDefinition.create(mesh, {res["width"]}, {res["height"]});\n    }}')
    for t in (name, name + '_glow'):
        if (SRC / f'textures/{t}.png').exists():
            shutil.copy(SRC / f'textures/{t}.png', ASSETS / 'textures/entity')
OUT.write_text("""package fr.luc.therift.dimension.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Creatures du donjon des recifs. FICHIER GENERE par tools/make_reef_dungeon_mobs.py : ne pas modifier a la main. */
final class ReefDungeonModels {
    private ReefDungeonModels() {
    }

""" + '\n\n'.join(parts) + '\n}\n', encoding='utf8', newline='\n')
