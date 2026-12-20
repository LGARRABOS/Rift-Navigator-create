"""Génère la vitrine de dev : modèles Java (LayerDefinition) + textures, d'après creatures.py."""
import math, os, sys, shutil
sys.path.insert(0, os.path.dirname(__file__))
import creatures as CR
from bbent import Bone

REPO = sys.argv[1]
PKG = "fr.luc.riftnavigator.dev.showcase"
JDIR = f"{REPO}/src/dev/java/" + PKG.replace(".", "/")
RDIR = f"{REPO}/src/dev/resources/assets/riftnavigator"
os.makedirs(JDIR, exist_ok=True)
os.makedirs(f"{RDIR}/textures/entity/showcase", exist_ok=True)
os.makedirs(f"{RDIR}/models/item", exist_ok=True)

FLYING = {"rift_firefly", "rift_fish", "rift_ray", "shard_swarm", "crystal_shooter", "void_jelly", "torn_shade", "rift_creature", "sky_whale", "prism_moth", "isle_glider"}

# Noms affichés en jeu : en anglais (demande de Luc du 20 décembre 2026)
NAME_EN = {
    "rift_gleaner": "Gleaner", "cloud_bird": "Cloud Bird", "crystal_turtle": "Crystal Turtle", "rift_fish": "Rift Fish",
    "rift_firefly": "Rift Firefly", "rift_ray": "Rift Ray", "bark_larva": "Bark Larva",
    "petrified_sentinel": "Petrified Sentinel", "crystal_bramble": "Crystal Bramble", "shard_swarm": "Shard Swarm",
    "prismatic_strider": "Prismatic Strider", "crystal_shooter": "Crystal Shooter", "abyss_prowler": "Abyss Prowler",
    "void_jelly": "Void Jelly", "torn_shade": "Torn Shade", "sylvan_guardian": "Sylvan Guardian",
    "shard_queen": "Shard Queen", "rift_creature": "Rift Creature", "sky_whale": "Sky Whale",
    "prism_moth": "Prism Moth", "isle_glider": "Isle Glider",
}
KIND_EN = {"Passif": "Passive", "Passive": "Passive", "Neutre": "Neutral", "Hostile": "Hostile", "Boss": "Boss",
           "Boss final": "Final Boss"}
EGG = {  # couleurs des œufs (fond, taches)
    "sky_whale": (0x96A8DE, 0x82EBFF), "prism_moth": (0xEEE8F6, 0xE6A0FF), "isle_glider": (0x46968C, 0xFF965A),
    "gleaner": (0x969EAC, 0xF05FE1), "cloud_bird": (0xECE4FA, 0xB08CEC), "crystal_turtle": (0x78C8D2, 0x5AAF78),
    "rift_fish": (0x965AE6, 0x82E6FF), "rift_firefly": (0x3C285A, 0xE6FFA0), "rift_ray": (0x5848AF, 0x78F0FF),
    "bark_larva": (0x968AA0, 0xC85A78), "petrified_sentinel": (0x807E88, 0x82E6FF), "crystal_bramble": (0x5F3778, 0x82E6FF),
    "shard_swarm": (0xF0AFE6, 0xF05FE1), "prismatic_strider": (0x966EF5, 0x82E6FF), "crystal_shooter": (0x3C3648, 0xF05FE1),
    "abyss_prowler": (0x28203A, 0xD75AF5), "void_jelly": (0x6E46C8, 0xF5AAFF), "torn_shade": (0x16101F, 0xD75AF5),
    "sylvan_guardian": (0x706A76, 0x82E6FF), "shard_queen": (0x8C64E6, 0xF05FE1), "rift_creature": (0x221230, 0xF0B2E4),
}

def f(v):
    s = f"{float(v):.4f}".rstrip("0")
    if s.endswith("."): s += "0"
    return s + "F"

def rad(d):
    return f(math.radians(d)) if d else "0.0F"

models_java, entries = [], []
SKIP = {"rift_ray_saddle"}  # couche de selle : modèle seul, pas d'entité de vitrine
for fn_name in CR.C:
    if fn_name in SKIP:
        continue
    m, title, sub = CR.C[fn_name]()
    m.paint()
    mid = m.name
    # textures
    if "--functions-only" not in sys.argv:
        m.tex.save(f"{RDIR}/textures/entity/showcase/{mid}.png")
        if m.has_glow:
            m.glow.save(f"{RDIR}/textures/entity/showcase/{mid}_glow.png")
    with open(f"{RDIR}/models/item/showcase_{mid}_spawn_egg.json", "w") as fh:
        fh.write('{\n  "parent": "minecraft:item/template_spawn_egg"\n}\n')
    lines = [f"    static LayerDefinition {''.join(w.capitalize() for w in mid.split('_'))[0].lower() + ''.join(w.capitalize() for w in mid.split('_'))[1:]}() {{",
             "        MeshDefinition mesh = new MeshDefinition();",
             "        PartDefinition root = mesh.getRoot();"]
    names = {}
    counter = [0]
    def var(b):
        counter[0] += 1
        return f"p{counter[0]}"
    def emit(b, parent_var, parent_pivot):
        v = var(b)
        P = b.pivot
        if parent_pivot is None:
            off = (-P[0], 24 - P[1], P[2])
        else:
            off = (-(P[0] - parent_pivot[0]), -(P[1] - parent_pivot[1]), P[2] - parent_pivot[2])
        cubes = [c for c in b.children if not isinstance(c, Bone)]
        cb = "CubeListBuilder.create()"
        for c in cubes:
            x0 = P[0] - c.to[0]; y0 = P[1] - c.to[1]; z0 = c.frm[2] - P[2]
            w, h, d = c.size
            deform = f", new CubeDeformation({f(c.inflate)})" if c.inflate else ""
            cb += f"\n                .texOffs({c.uv[0]}, {c.uv[1]}).addBox({f(x0)}, {f(y0)}, {f(z0)}, {f(w)}, {f(h)}, {f(d)}{deform})"
        name = b.name
        k = names.get(name, 0); names[name] = k + 1
        if k: name = f"{name}_{k + 1}"
        rx, ry, rz = b.rot
        pose = (f"PartPose.offsetAndRotation({f(off[0])}, {f(off[1])}, {f(off[2])}, {rad(-rx)}, {rad(-ry)}, {rad(rz)})"
                if any(b.rot) else f"PartPose.offset({f(off[0])}, {f(off[1])}, {f(off[2])})")
        lines.append(f"        PartDefinition {v} = {parent_var}.addOrReplaceChild(\"{name}\", {cb}, {pose});")
        for ch in b.children:
            if isinstance(ch, Bone):
                emit(ch, v, P)
    for b in m.bones:
        if b.parent is None:
            emit(b, "root", None)
    lines.append(f"        return LayerDefinition.create(mesh, {m.tw}, {m.th});")
    lines.append("    }")
    models_java.append("\n".join(lines))
    meth = lines[0].split()[2].split("(")[0]
    # boîte englobante -> hitbox
    xs, ys, zs = [], [], []
    for c in m.cubes:
        xs += [c.frm[0], c.to[0]]; ys += [c.frm[1], c.to[1]]; zs += [c.frm[2], c.to[2]]
    w = min(6.0, max(0.4, max(max(xs) - min(xs), max(zs) - min(zs)) / 16 * 0.6))
    h = min(8.0, max(0.3, (max(ys)) / 16))
    shadow = round(min(2.5, w * 0.5), 2)
    bg, fg = EGG.get(fn_name, (0x553377, 0xFF66FF))
    entries.append((mid, NAME_EN[mid], KIND_EN[sub.split("·")[0].strip()], w, h, shadow, mid in FLYING, m.has_glow, bg, fg, meth))

with open(f"{JDIR}/ShowcaseModels.java", "w", encoding="utf-8") as fh:
    fh.write(f"""package {PKG};

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Modèles des créatures de The Rift pour la vitrine de dev. FICHIER GÉNÉRÉ par
 * creatures/outil/gen_java.py (dossier du projet) depuis les mêmes données que les .bbmodel : ne pas modifier à la main.
 */
@SuppressWarnings("unused")
final class ShowcaseModels {{

    private ShowcaseModels() {{
    }}

{chr(10).join(chr(10).join([s, '']) for s in models_java)}}}
""")

rows = []
for (mid, title, kind, w, h, shadow, fly, glow, bg, fg, meth) in entries:
    rows.append(f'            new Creature("{mid}", "{title}", "{kind}", {f(w)}, {f(h)}, {f(shadow)}, {str(fly).lower()}, {str(glow).lower()}, 0x{bg:06X}, 0x{fg:06X})')
cases = "\n".join(f'            case "{e[0]}" -> {e[10]}();' for e in entries)
s2 = open(f"{JDIR}/ShowcaseModels.java", encoding="utf-8").read()
s2 = s2.replace("    private ShowcaseModels() {\n    }\n", "    private ShowcaseModels() {\n    }\n\n    static LayerDefinition get(String id) {\n        return switch (id) {\n" + cases + "\n            default -> throw new IllegalArgumentException(id);\n        };\n    }\n")
open(f"{JDIR}/ShowcaseModels.java", "w", encoding="utf-8").write(s2)
with open(f"{JDIR}/ShowcaseCreatures.java", "w", encoding="utf-8") as fh:
    fh.write(f"""package {PKG};

import java.util.List;

/** Liste des 18 créatures de la vitrine. FICHIER GÉNÉRÉ par creatures/outil/gen_java.py : ne pas modifier à la main. */
public final class ShowcaseCreatures {{

    /**
     * @param id     identifiant (entité « showcase_&lt;id&gt; », texture « textures/entity/showcase/&lt;id&gt;.png »)
     * @param name   nom provisoire affiché
     * @param kind   Passif, Hostile, Boss...
     * @param width  largeur de la boîte de collision (blocs)
     * @param height hauteur de la boîte de collision (blocs)
     * @param flying sans gravité (la créature reste où l'œuf l'a posée)
     * @param glow   texture « _glow » dessinée en pleine lumière
     */
    public record Creature(String id, String name, String kind, float width, float height, float shadow, boolean flying,
                           boolean glow, int eggBackground, int eggSpots) {{
    }}

    public static final List<Creature> ALL = List.of(
{(','+chr(10)).join(rows)});

    private ShowcaseCreatures() {{
    }}
}}
""")
print("ok", len(entries))

# fonctions de la vitrine : toutes les créatures en ligne devant le joueur, et leur suppression
FDIR = f"{REPO}/src/dev/resources/data/riftnavigator/function"
os.makedirs(FDIR, exist_ok=True)
spans = []
for fn_name in CR.C:
    if fn_name in SKIP:
        continue
    m, _, _ = CR.C[fn_name]()
    xs = [v for c in m.cubes for v in (c.frm[0], c.to[0])]
    spans.append((m.name, (max(xs) - min(xs)) / 16))
gap = 1.5
total = sum(s for _, s in spans) + gap * (len(spans) - 1)
x = total / 2  # ^x positif = à gauche du joueur : on commence à gauche
lines = ["# Vitrine de dev : les créatures de The Rift en ligne, à 14 blocs devant le joueur (généré par gen_java.py)",
         "function riftnavigator:showcase_clear"]
for name, s in spans:
    cx = x - s / 2
    lines.append(f"execute rotated ~ 0 run summon riftnavigator:showcase_{name} ^{cx:.1f} ^ ^14 {{Tags:[\"rift_showcase\"]}}")
    x -= s + gap
lines.append("execute as @e[tag=rift_showcase] at @s rotated as @p run tp @s ~ ~ ~ ~180 0")
lines.append('tellraw @s {"text":"Showcase: %d creatures (left to right: passive, mount, hostile, bosses, sky fliers). Run /function riftnavigator:showcase_clear to remove them.","color":"light_purple"}' % len(spans))
open(f"{FDIR}/showcase.mcfunction", "w", encoding="utf-8").write("\n".join(lines) + "\n")
open(f"{FDIR}/showcase_clear.mcfunction", "w", encoding="utf-8").write(
    "# Retire toutes les créatures de la vitrine (généré par gen_java.py)\n"
    + "\n".join(f"kill @e[type=riftnavigator:showcase_{n}]" for n, _ in spans) + "\n")
print("functions", round(total, 1), "blocs")
