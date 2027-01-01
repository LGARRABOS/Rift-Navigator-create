"""Generates the test ship (Sable schematic): python tools/make_test_ship.py <output.nbt>

Default output without an argument: src/dev/resources/data/sable/schematics/therift_test_ship.nbt
(development resources: loaded by runClient / runServer, absent from the published jar except with
-Prift.includeTestShips).

A small airship for normal use, bow to the north (-z):
- hull tapered at the front, levitite underside (buoyancy), spruce deck, planking and railings;
- rift emitter at the tip of the bow, facing forwards;
- central mast with sail and lantern, hold (chests, barrel) in the middle of the deck;
- glazed bridge at the back: navigation console (heading towards the bow), pilot's seat behind it,
  4 passenger seats;
- engine room at the stern: creative motor -> shaft -> rift generator (12 full cells).
Size 11 x 9 x 22. To spawn with
`/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`.
"""
import gzip, struct, sys

# --- small NBT encoder ---
def s_str(v):
    b = v.encode('utf-8'); return struct.pack('>H', len(b)) + b
def tag(t, name, payload): return bytes([t]) + s_str(name) + payload
def p_int(v): return struct.pack('>i', v)
def p_str(v): return s_str(v)
def p_compound(items):  # items: list of (type, name, payload)
    return b''.join(tag(t, n, p) for t, n, p in items) + b'\x00'
def p_list(elem_type, payloads): return bytes([elem_type]) + p_int(len(payloads)) + b''.join(payloads)
INT, STR, LIST, COMP = 3, 8, 9, 10

W, H, L = 11, 9, 22   # width (x), height (y), length (z); bow at z = 0
C = W // 2            # axis of the ship
palette, index, blocks = [], {}, {}
def state(name, props=None):
    key = (name, tuple(sorted((props or {}).items())))
    if key not in index:
        index[key] = len(palette); palette.append(key)
    return index[key]
def put(x, y, z, name, props=None, nbt=None):
    blocks[(x, y, z)] = (state(name, props), nbt)

def half_width(z):
    """Half-width of the hull: pointed at the front, full width afterwards."""
    return min(C, 1 + z)

def inside(x, z):
    return 0 <= z < L and abs(x - C) <= half_width(z)

def edge(x, z):
    return inside(x, z) and (abs(x - C) == half_width(z) or z == L - 1
                             or not inside(x, z - 1) or not inside(x - 1, z) or not inside(x + 1, z))

# Hull: levitite underneath, deck, planking
for z in range(L):
    for x in range(W):
        if not inside(x, z):
            continue
        put(x, 0, z, 'aeronautics:levitite')
        put(x, 1, z, 'minecraft:dark_oak_planks' if edge(x, z) else 'minecraft:spruce_planks')
        if edge(x, z):
            put(x, 2, z, 'minecraft:spruce_fence')

# Bow: emitter at the tip, lanterns on either side
put(C, 2, 0, 'therift:rift_emitter', {'facing': 'north'})
put(C - 1, 3, 0, 'minecraft:lantern', {'hanging': 'false'})   # on the stakes on either side of the emitter
put(C + 1, 3, 0, 'minecraft:lantern', {'hanging': 'false'})

# Mast and sail
for y in range(2, 9):
    put(C, y, 7, 'minecraft:spruce_log', {'axis': 'y'})
for y in range(4, 8):
    for x in range(C - 3, C + 4):
        if x != C:
            put(x, y, 7, 'minecraft:white_wool')
put(C, 8, 6, 'minecraft:lantern', {'hanging': 'false'})  # masthead light (on a block in front of the mast)
put(C, 7, 6, 'minecraft:spruce_planks')

# Hold
put(1 + 1, 2, 10, 'minecraft:chest', {'facing': 'east', 'type': 'single'})
put(1 + 1, 2, 11, 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
put(W - 3, 2, 10, 'minecraft:chest', {'facing': 'west', 'type': 'single'})

# Glazed bridge (z 13..18, x 2..8)
Z0, Z1, X0, X1 = 13, 18, 2, 8
for z in range(Z0, Z1 + 1):
    for x in range(X0, X1 + 1):
        wall = x in (X0, X1) or z in (Z0, Z1)
        corner = x in (X0, X1) and z in (Z0, Z1)
        for y in (2, 3, 4):
            if corner:
                put(x, y, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
            elif wall:
                door = (z == Z1 and x == C and y < 4)                      # rear door towards the machines
                side = (x == X0 and z == 16 and y < 4)                     # side door
                if door or side:
                    blocks.pop((x, y, z), None)
                else:
                    put(x, y, z, 'minecraft:glass' if y >= 3 or z == Z0 else 'minecraft:spruce_planks')
        put(x, 5, z, 'minecraft:spruce_slab', {'type': 'bottom', 'waterlogged': 'false'})
# Console facing backwards: the pilot, sitting behind it, looks at the bow
put(C, 2, 14, 'therift:rift_console', {'facing': 'south'})
put(C, 2, 15, 'create:red_seat')                 # pilot
for x, z in ((C - 2, 16), (C + 2, 16), (C - 2, 17), (C + 2, 17)):
    put(x, 2, z, 'create:white_seat')            # passengers
put(C, 4, 16, 'minecraft:lantern', {'hanging': 'true'})
blocks.pop((C, 5, 16), None)
put(C, 5, 16, 'minecraft:spruce_planks')         # support of the lantern

# Engine room (stern): creative motor -> shaft -> generator
CELL = lambda slot: p_compound([
    (INT, 'Slot', p_int(slot)),
    (STR, 'id', p_str('therift:rift_cell')),
    (INT, 'count', p_int(1)),
    (COMP, 'components', p_compound([(INT, 'therift:cell_charge', p_int(8))])),
])
generator_nbt = p_compound([
    (STR, 'id', p_str('therift:rift_generator')),
    (COMP, 'cells', p_compound([
        (LIST, 'Items', p_list(COMP, [CELL(i) for i in range(12)])),
        (INT, 'Size', p_int(12)),
    ])),
])
put(C - 1, 2, 20, 'therift:rift_generator', {'axis': 'x'}, generator_nbt)
put(C, 2, 20, 'create:shaft', {'axis': 'x', 'waterlogged': 'false'})
put(C + 1, 2, 20, 'create:creative_motor', {'facing': 'west', 'waterlogged': 'false'})
put(C - 3, 2, 20, 'create:cogwheel', {'axis': 'x', 'waterlogged': 'false'})  # rotation indicator after the jump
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
                                                         'data', 'sable', 'schematics', 'therift_test_ship.nbt')
with gzip.open(out, 'wb') as f:
    f.write(data)
print(len(blocks), 'blocs,', len(palette), 'etats')
