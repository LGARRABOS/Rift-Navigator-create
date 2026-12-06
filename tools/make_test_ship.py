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

W, L = 9, 11  # largeur (x), longueur (z)
palette, index, blocks = [], {}, []
def state(name, props=None):
    key = (name, tuple(sorted((props or {}).items())))
    if key not in index:
        index[key] = len(palette); palette.append(key)
    return index[key]
def put(x, y, z, name, props=None):
    blocks.append((x, y, z, state(name, props)))

for x in range(W):
    for z in range(L):
        put(x, 0, z, 'aeronautics:levitite')          # coque flottante
        put(x, 1, z, 'minecraft:oak_planks')          # pont
# garde-corps
for x in range(W):
    for z in range(L):
        edge = x in (0, W - 1) or z in (0, L - 1)
        if edge and not (z == 0 and x == 4):
            put(x, 2, z, 'minecraft:oak_fence')
# deux sieges Create
put(3, 2, 4, 'create:white_seat')
put(5, 2, 4, 'create:white_seat')
# moteur creatif + deux engrenages qui tournent (controle des contraptions apres le saut)
put(4, 2, 9, 'create:creative_motor', {'facing': 'north'})
put(4, 2, 8, 'create:cogwheel', {'axis': 'z'})
put(5, 2, 8, 'create:cogwheel', {'axis': 'z'})
# lanterne a la proue
put(4, 2, 1, 'minecraft:lantern', {'hanging': 'false'})

pal = []
for name, props in palette:
    items = [(STR, 'Name', p_str(name))]
    if props:
        items.append((COMP, 'Properties', p_compound([(STR, k, p_str(v)) for k, v in props])))
    pal.append(p_compound(items))
blk = [p_compound([(LIST, 'pos', p_list(INT, [p_int(x), p_int(y), p_int(z)])), (INT, 'state', p_int(s))])
       for x, y, z, s in blocks]
root = p_compound([
    (INT, 'DataVersion', p_int(3955)),
    (LIST, 'size', p_list(INT, [p_int(W), p_int(3), p_int(L)])),
    (LIST, 'palette', p_list(COMP, pal)),
    (LIST, 'blocks', p_list(COMP, blk)),
    (LIST, 'entities', p_list(COMP, [])),
])
data = bytes([COMP]) + s_str('') + root
with gzip.open(sys.argv[1], 'wb') as f:
    f.write(data)
print(len(blocks), 'blocs,', len(palette), 'etats')
