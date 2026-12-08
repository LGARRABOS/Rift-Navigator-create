"""Genere les structures des scenes Ponder : python tools/make_ponder.py

Ecrit src/main/resources/assets/riftnavigator/ponder/<scene>.nbt. Chaque structure est carree, avec une
plaque de base en y = 0 (damier de beton blanc et de neige, comme les scenes de Create).
Les coordonnees ci-dessous doivent rester alignees avec client/ponder/RiftPonderScenes.java.
"""
import gzip, os, struct

def s_str(v):
    b = v.encode('utf-8'); return struct.pack('>H', len(b)) + b
def tag(t, name, payload): return bytes([t]) + s_str(name) + payload
def p_int(v): return struct.pack('>i', v)
def p_compound(items): return b''.join(tag(t, n, p) for t, n, p in items) + b'\x00'
def p_list(elem_type, payloads): return bytes([elem_type]) + p_int(len(payloads)) + b''.join(payloads)
INT, STR, LIST, COMP = 3, 8, 9, 10

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'riftnavigator', 'ponder')
W = {'waterlogged': 'false'}


class Scene:
    def __init__(self, size, height):
        self.size, self.height = size, height
        self.palette, self.index, self.blocks = [], {}, {}
        for x in range(size):
            for z in range(size):
                self.put(x, 0, z, 'minecraft:white_concrete' if (x + z) % 2 == 0 else 'minecraft:snow_block')

    def put(self, x, y, z, name, props=None):
        key = (name, tuple(sorted((props or {}).items())))
        if key not in self.index:
            self.index[key] = len(self.palette)
            self.palette.append(key)
        self.blocks[(x, y, z)] = self.index[key]

    def save(self, name):
        pal = []
        for block, props in self.palette:
            items = [(STR, 'Name', s_str(block))]
            if props:
                items.append((COMP, 'Properties', p_compound([(STR, k, s_str(v)) for k, v in props])))
            pal.append(p_compound(items))
        blk = [p_compound([(LIST, 'pos', p_list(INT, [p_int(x), p_int(y), p_int(z)])), (INT, 'state', p_int(s))])
               for (x, y, z), s in sorted(self.blocks.items())]
        root = p_compound([
            (INT, 'DataVersion', p_int(3955)),
            (LIST, 'size', p_list(INT, [p_int(self.size), p_int(self.height), p_int(self.size)])),
            (LIST, 'palette', p_list(COMP, pal)),
            (LIST, 'blocks', p_list(COMP, blk)),
            (LIST, 'entities', p_list(COMP, [])),
        ])
        with gzip.open(os.path.join(OUT, name + '.nbt'), 'wb') as f:
            f.write(bytes([COMP]) + s_str('') + root)
        print(name, len(self.blocks), 'blocs')


def deck(s, x0, x1, z0, z1, y=1):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            s.put(x, y, z, 'minecraft:dark_oak_planks' if edge else 'minecraft:spruce_planks')


# 1. Generateur de faille : pont 5 x 7, proue au nord
s = Scene(7, 4)
deck(s, 1, 5, 0, 6)
s.put(3, 2, 0, 'riftnavigator:rift_emitter', {'facing': 'north'})
s.put(3, 2, 3, 'riftnavigator:rift_console', {'facing': 'south'})
s.put(2, 2, 5, 'riftnavigator:rift_generator', {'axis': 'x', 'charging': 'false'})
s.put(3, 2, 5, 'create:shaft', {'axis': 'x', **W})
s.put(4, 2, 5, 'create:creative_motor', {'facing': 'west', **W})
s.save('rift_generator')

# 2. Ancre dimensionnelle : herbe, ancre au centre, petit pont avec console a l'ouest
s = Scene(7, 3)
for x in range(7):
    for z in range(7):
        s.put(x, 1, z, 'minecraft:grass_block', {'snowy': 'false'})
s.put(3, 2, 3, 'riftnavigator:dimensional_anchor')
s.save('dimensional_anchor')

# 3. Chargeur de cellules
s = Scene(5, 2)
s.put(1, 1, 2, 'riftnavigator:cell_charger', {'axis': 'x'})
s.put(2, 1, 2, 'create:shaft', {'axis': 'x', **W})
s.put(3, 1, 2, 'create:creative_motor', {'facing': 'west', **W})
s.save('cell_charger')

# 4. Palier de volant d'inertie : axe vertical, masses autour, moteur au-dessus, levier
s = Scene(9, 4)
s.put(4, 1, 4, 'riftnavigator:flywheel_bearing', {'axis': 'y'})
s.put(4, 2, 4, 'create:shaft', {'axis': 'y', **W})
s.put(4, 3, 4, 'create:creative_motor', {'facing': 'down', **W})
for x, z in ((2, 2), (4, 2), (6, 2), (2, 4), (2, 6), (4, 6), (6, 6),
             (0, 0), (8, 0), (0, 8), (8, 8)):
    s.put(x, 1, z, 'riftnavigator:flywheel_mass')
s.put(4, 1, 5, 'minecraft:lever', {'face': 'floor', 'facing': 'south', 'powered': 'false'})
s.put(5, 1, 4, 'minecraft:comparator', {'facing': 'west', 'mode': 'compare', 'powered': 'false'})
s.put(6, 1, 4, 'minecraft:redstone_lamp', {'lit': 'false'})
s.save('flywheel_bearing')

# 5. Ancre connecteur : quai a l'ouest (x 0..1), vaisseau fille a l'est (x 4..8), connecteur a un bloc de l'ancre
s = Scene(9, 4)
for z in range(2, 7):
    s.put(0, 1, z, 'minecraft:stone_bricks')
    s.put(1, 1, z, 'minecraft:stone_bricks')
s.put(1, 2, 4, 'riftnavigator:connector_anchor', {'facing': 'east', 'docked': 'false'})
deck(s, 4, 8, 2, 6, y=2)
s.put(3, 2, 4, 'riftnavigator:rift_connector', {'facing': 'west', 'docked': 'false'})
s.save('connector_anchor')

# 6. Ancre de vaisseau-mere : grand pont, ancre au centre
s = Scene(7, 3)
deck(s, 0, 6, 0, 6)
s.put(3, 2, 3, 'riftnavigator:mothership_anchor')
s.save('mothership_anchor')
