"""Genere le vaisseau de test (schematic Sable) : python tools/make_test_ship.py <sortie.nbt>

Sortie par defaut si aucun argument : src/dev/resources/data/sable/schematics/riftnavigator_test_ship.nbt
(ressources de developpement : chargees par runClient / runServer, absentes du jar publie sauf avec
-Prift.includeTestShips).

Un petit dirigeable d'usage normal, proue au nord (-z) :
- coque effilee a l'avant, dessous en levitite (flottaison), pont en sapin, bordages et garde-corps ;
- emetteur de faille a la pointe de la proue, tourne vers l'avant ;
- mat central avec voile et lanterne, soute (coffres, tonneau) au milieu du pont ;
- passerelle vitree a l'arriere : console de navigation (cap vers la proue), siege du pilote derriere elle,
  4 sieges passagers ;
- salle des machines a la poupe : moteur creatif -> arbre -> generateur de faille (12 cellules pleines).
Taille 11 x 9 x 22. A faire apparaitre avec
`/execute positioned ~ ~10 ~ run sable spawn schematic riftnavigator_test_ship`.
"""
import gzip, struct, sys

# --- petit encodeur NBT ---
def s_str(v):
    b = v.encode('utf-8'); return struct.pack('>H', len(b)) + b
def tag(t, name, payload): return bytes([t]) + s_str(name) + payload
def p_int(v): return struct.pack('>i', v)
def p_str(v): return s_str(v)
def p_compound(items):  # items: list of (type, name, payload)
    return b''.join(tag(t, n, p) for t, n, p in items) + b'\x00'
def p_list(elem_type, payloads): return bytes([elem_type]) + p_int(len(payloads)) + b''.join(payloads)
INT, STR, LIST, COMP = 3, 8, 9, 10

W, H, L = 11, 9, 22   # largeur (x), hauteur (y), longueur (z) ; proue en z = 0
C = W // 2            # axe du vaisseau
palette, index, blocks = [], {}, {}
def state(name, props=None):
    key = (name, tuple(sorted((props or {}).items())))
    if key not in index:
        index[key] = len(palette); palette.append(key)
    return index[key]
def put(x, y, z, name, props=None, nbt=None):
    blocks[(x, y, z)] = (state(name, props), nbt)

def half_width(z):
    """Demi-largeur de la coque : pointe a l'avant, pleine largeur ensuite."""
    return min(C, 1 + z)

def inside(x, z):
    return 0 <= z < L and abs(x - C) <= half_width(z)

def edge(x, z):
    return inside(x, z) and (abs(x - C) == half_width(z) or z == L - 1
                             or not inside(x, z - 1) or not inside(x - 1, z) or not inside(x + 1, z))

# Coque : levitite dessous, pont, bordages
for z in range(L):
    for x in range(W):
        if not inside(x, z):
            continue
        put(x, 0, z, 'aeronautics:levitite')
        put(x, 1, z, 'minecraft:dark_oak_planks' if edge(x, z) else 'minecraft:spruce_planks')
        if edge(x, z):
            put(x, 2, z, 'minecraft:spruce_fence')

# Proue : emetteur a la pointe, lanternes de part et d'autre
put(C, 2, 0, 'riftnavigator:rift_emitter', {'facing': 'north'})
put(C - 1, 3, 0, 'minecraft:lantern', {'hanging': 'false'})   # sur les piquets de part et d'autre de l'emetteur
put(C + 1, 3, 0, 'minecraft:lantern', {'hanging': 'false'})

# Mat et voile
for y in range(2, 9):
    put(C, y, 7, 'minecraft:spruce_log', {'axis': 'y'})
for y in range(4, 8):
    for x in range(C - 3, C + 4):
        if x != C:
            put(x, y, 7, 'minecraft:white_wool')
put(C, 8, 6, 'minecraft:lantern', {'hanging': 'false'})  # feu de mat (sur un bloc devant le mat)
put(C, 7, 6, 'minecraft:spruce_planks')

# Soute
put(1 + 1, 2, 10, 'minecraft:chest', {'facing': 'east', 'type': 'single'})
put(1 + 1, 2, 11, 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
put(W - 3, 2, 10, 'minecraft:chest', {'facing': 'west', 'type': 'single'})

# Passerelle vitree (z 13..18, x 2..8)
Z0, Z1, X0, X1 = 13, 18, 2, 8
for z in range(Z0, Z1 + 1):
    for x in range(X0, X1 + 1):
        wall = x in (X0, X1) or z in (Z0, Z1)
        corner = x in (X0, X1) and z in (Z0, Z1)
        for y in (2, 3, 4):
            if corner:
                put(x, y, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
            elif wall:
                door = (z == Z1 and x == C and y < 4)                      # porte arriere vers les machines
                side = (x == X0 and z == 16 and y < 4)                     # porte laterale
                if door or side:
                    blocks.pop((x, y, z), None)
                else:
                    put(x, y, z, 'minecraft:glass' if y >= 3 or z == Z0 else 'minecraft:spruce_planks')
        put(x, 5, z, 'minecraft:spruce_slab', {'type': 'bottom', 'waterlogged': 'false'})
# Console face a l'arriere : le pilote, assis derriere elle, regarde la proue
put(C, 2, 14, 'riftnavigator:rift_console', {'facing': 'south'})
put(C, 2, 15, 'create:red_seat')                 # pilote
for x, z in ((C - 2, 16), (C + 2, 16), (C - 2, 17), (C + 2, 17)):
    put(x, 2, z, 'create:white_seat')            # passagers
put(C, 4, 16, 'minecraft:lantern', {'hanging': 'true'})
blocks.pop((C, 5, 16), None)
put(C, 5, 16, 'minecraft:spruce_planks')         # support de la lanterne

# Salle des machines (poupe) : moteur creatif -> arbre -> generateur
CELL = lambda slot: p_compound([
    (INT, 'Slot', p_int(slot)),
    (STR, 'id', p_str('riftnavigator:rift_cell')),
    (INT, 'count', p_int(1)),
    (COMP, 'components', p_compound([(INT, 'riftnavigator:cell_charge', p_int(8))])),
])
generator_nbt = p_compound([
    (STR, 'id', p_str('riftnavigator:rift_generator')),
    (COMP, 'cells', p_compound([
        (LIST, 'Items', p_list(COMP, [CELL(i) for i in range(12)])),
        (INT, 'Size', p_int(12)),
    ])),
])
put(C - 1, 2, 20, 'riftnavigator:rift_generator', {'axis': 'x'}, generator_nbt)
put(C, 2, 20, 'create:shaft', {'axis': 'x', 'waterlogged': 'false'})
put(C + 1, 2, 20, 'create:creative_motor', {'facing': 'west', 'waterlogged': 'false'})
put(C - 3, 2, 20, 'create:cogwheel', {'axis': 'x', 'waterlogged': 'false'})  # temoin de rotation apres le saut
put(C - 2, 2, 20, 'create:shaft', {'axis': 'x', 'waterlogged': 'false'})

pal = []
for name, props in palette:
    items = [(STR, 'Name', p_str(name))]
    if props:
        items.append((COMP, 'Properties', p_compound([(STR, k, p_str(v)) for k, v in props])))
    pal.append(p_compound(items))
blk = []
for (x, y, z), (s, nbt) in sorted(blocks.items()):
    items = [(LIST, 'pos', p_list(INT, [p_int(x), p_int(y), p_int(z)])), (INT, 'state', p_int(s))]
    if nbt is not None:
        items.append((COMP, 'nbt', nbt))
    blk.append(p_compound(items))
root = p_compound([
    (INT, 'DataVersion', p_int(3955)),
    (LIST, 'size', p_list(INT, [p_int(W), p_int(H), p_int(L)])),
    (LIST, 'palette', p_list(COMP, pal)),
    (LIST, 'blocks', p_list(COMP, blk)),
    (LIST, 'entities', p_list(COMP, [])),
])
data = bytes([COMP]) + s_str('') + root
import os
out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'src', 'dev', 'resources',
                                                         'data', 'sable', 'schematics', 'riftnavigator_test_ship.nbt')
with gzip.open(out, 'wb') as f:
    f.write(data)
print(len(blocks), 'blocs,', len(palette), 'etats')
