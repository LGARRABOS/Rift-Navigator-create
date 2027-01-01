"""Generates the docking test ships: python tools/make_ships.py

Writes to src/dev/resources/data/sable/schematics/ (development resources: loaded by runClient /
runServer, absent from the published jar except with -Prift.includeTestShips):
- therift_daughter_ship.nbt: small 7 x 7 x 13 ship, bow to the north. Emitter at the bow, console and
  pilot's seat, generator (12 full cells) driven by a creative motor. At the stern, a rift connector
  facing backwards: the ship can jump to a connector anchor (automatic docking).
- therift_mothership.nbt: 13 x 9 x 29 mothership, bow to the north. Tier 2 emitter, mothership anchor
  on the foredeck, a connector anchor on each side (port to the west, starboard to the east), glazed bridge with
  console, engine room (12 full reinforced cells, creative motor).
Anchors placed by a schematic register themselves again, without an owner, when the ship appears.
To spawn with `/execute positioned ~ ~10 ~ run sable spawn schematic therift_mothership`
(or therift_daughter_ship).
"""
import gzip, os, struct

def s_str(v):
    b = v.encode('utf-8'); return struct.pack('>H', len(b)) + b
def tag(t, name, payload): return bytes([t]) + s_str(name) + payload
def p_int(v): return struct.pack('>i', v)
def p_compound(items): return b''.join(tag(t, n, p) for t, n, p in items) + b'\x00'
def p_list(elem_type, payloads): return bytes([elem_type]) + p_int(len(payloads)) + b''.join(payloads)
INT, STR, LIST, COMP = 3, 8, 9, 10
W_ = {'waterlogged': 'false'}
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'dev', 'resources', 'data', 'sable', 'schematics')


class Ship:
    def __init__(self, width, height, length):
        self.W, self.H, self.L = width, height, length
        self.C = width // 2
        self.palette, self.index, self.blocks = [], {}, {}

    def put(self, x, y, z, name, props=None, nbt=None):
        key = (name, tuple(sorted((props or {}).items())))
        if key not in self.index:
            self.index[key] = len(self.palette)
            self.palette.append(key)
        self.blocks[(x, y, z)] = (self.index[key], nbt)

    def inside(self, x, z):
        return 0 <= z < self.L and abs(x - self.C) <= min(self.C, 1 + z)

    def edge(self, x, z):
        return self.inside(x, z) and (abs(x - self.C) == min(self.C, 1 + z) or z == self.L - 1
                                      or not self.inside(x, z - 1))

    def hull(self):
        for z in range(self.L):
            for x in range(self.W):
                if self.inside(x, z):
                    self.put(x, 0, z, 'aeronautics:levitite')
                    self.put(x, 1, z, 'minecraft:dark_oak_planks' if self.edge(x, z) else 'minecraft:spruce_planks')
                    if self.edge(x, z):
                        self.put(x, 2, z, 'minecraft:spruce_fence')

    def cabin(self, x0, x1, z0, z1, door_z):
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1):
                wall = x in (x0, x1) or z in (z0, z1)
                corner = x in (x0, x1) and z in (z0, z1)
                for y in (2, 3, 4):
                    if corner:
                        self.put(x, y, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
                    elif wall:
                        if z == door_z and x == self.C and y < 4:
                            self.blocks.pop((x, y, z), None)
                        else:
                            self.put(x, y, z, 'minecraft:glass' if y >= 3 or z == z0 else 'minecraft:spruce_planks')
                self.put(x, 5, z, 'minecraft:spruce_slab', {'type': 'bottom', **W_})

    def save(self, name):
        pal = []
        for block, props in self.palette:
            items = [(STR, 'Name', s_str(block))]
            if props:
                items.append((COMP, 'Properties', p_compound([(STR, k, s_str(v)) for k, v in props])))
            pal.append(p_compound(items))
        blk = []
        for (x, y, z), (s, nbt) in sorted(self.blocks.items()):
            items = [(LIST, 'pos', p_list(INT, [p_int(x), p_int(y), p_int(z)])), (INT, 'state', p_int(s))]
            if nbt is not None:
                items.append((COMP, 'nbt', nbt))
            blk.append(p_compound(items))
        root = p_compound([
            (INT, 'DataVersion', p_int(3955)),
            (LIST, 'size', p_list(INT, [p_int(self.W), p_int(self.H), p_int(self.L)])),
            (LIST, 'palette', p_list(COMP, pal)),
            (LIST, 'blocks', p_list(COMP, blk)),
            (LIST, 'entities', p_list(COMP, [])),
        ])
        with gzip.open(os.path.join(OUT, name + '.nbt'), 'wb') as f:
            f.write(bytes([COMP]) + s_str('') + root)
        print(name, self.W, 'x', self.H, 'x', self.L, ':', len(self.blocks), 'blocs')


def generator_nbt(item, charge):
    cell = lambda slot: p_compound([
        (INT, 'Slot', p_int(slot)),
        (STR, 'id', s_str(item)),
        (INT, 'count', p_int(1)),
        (COMP, 'components', p_compound([(INT, 'therift:cell_charge', p_int(charge))])),
    ])
    return p_compound([
        (STR, 'id', s_str('therift:rift_generator')),
        (COMP, 'cells', p_compound([
            (LIST, 'Items', p_list(COMP, [cell(i) for i in range(12)])),
            (INT, 'Size', p_int(12)),
        ])),
    ])


def engine(s, z, cells):
    """Creative motor -> shaft -> generator, along x, centred on the axis."""
    C = s.C
    s.put(C - 1, 2, z, 'therift:rift_generator', {'axis': 'x', 'charging': 'false'}, cells)
    s.put(C, 2, z, 'create:shaft', {'axis': 'x', **W_})
    s.put(C + 1, 2, z, 'create:creative_motor', {'facing': 'west', **W_})


# --- Daughter ship ---
d = Ship(7, 7, 13)
d.hull()
C = d.C
d.put(C, 2, 0, 'therift:rift_emitter', {'facing': 'north'})
d.put(C, 2, 5, 'therift:rift_console', {'facing': 'south'})
d.put(C, 2, 6, 'create:red_seat')
d.put(C - 2, 2, 7, 'create:white_seat')
d.put(C + 2, 2, 7, 'create:white_seat')
engine(d, 9, generator_nbt('therift:rift_cell', 8))
# Stern: rift connector facing backwards
d.put(C, 2, d.L - 1, 'therift:rift_connector', {'facing': 'south', 'docked': 'false'})
for x in (C - 1, C + 1):
    d.put(x, 3, d.L - 1, 'minecraft:lantern', {'hanging': 'false', **W_})
d.put(C - 1, 3, 0, 'minecraft:lantern', {'hanging': 'false', **W_})
d.put(C + 1, 3, 0, 'minecraft:lantern', {'hanging': 'false', **W_})
d.save('therift_daughter_ship')

# --- Mothership ---
m = Ship(13, 9, 29)
m.hull()
C = m.C
m.put(C, 2, 0, 'therift:rift_emitter_t2', {'facing': 'north'})
m.put(C - 1, 3, 0, 'minecraft:lantern', {'hanging': 'false', **W_})
m.put(C + 1, 3, 0, 'minecraft:lantern', {'hanging': 'false', **W_})
# Mothership anchor on the foredeck, surrounded by lanterns
m.put(C, 2, 8, 'therift:mothership_anchor')
for x, z in ((C - 2, 6), (C + 2, 6), (C - 2, 10), (C + 2, 10)):
    m.put(x, 2, z, 'minecraft:lantern', {'hanging': 'false', **W_})
# Docking bays: a connector anchor on each side, open railings around
for x, facing in ((0, 'west'), (m.W - 1, 'east')):
    for z in range(11, 16):
        m.blocks.pop((x, 2, z), None)
    m.put(x, 2, 13, 'therift:connector_anchor', {'facing': facing, 'docked': 'false'})
    m.put(x, 2, 11, 'minecraft:lantern', {'hanging': 'false', **W_})
    m.put(x, 2, 15, 'minecraft:lantern', {'hanging': 'false', **W_})
# Glazed bridge: console facing south, pilot behind, passengers
m.cabin(3, 9, 18, 23, door_z=23)
m.put(C, 2, 19, 'therift:rift_console', {'facing': 'south'})
m.put(C, 2, 20, 'create:red_seat')
for x, z in ((C - 2, 21), (C + 2, 21), (C - 2, 22), (C + 2, 22)):
    m.put(x, 2, z, 'create:white_seat')
m.put(C, 4, 21, 'minecraft:lantern', {'hanging': 'true', **W_})
# Engine room
engine(m, 26, generator_nbt('therift:rift_cell_reinforced', 32))
m.save('therift_mothership')
