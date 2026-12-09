// Genere les structures des scenes Ponder : node tools/make_ponder.js
//
// Ecrit src/main/resources/assets/riftnavigator/ponder/<scene>.nbt. Chaque structure est carree, avec une
// plaque de base en y = 0 (damier de beton blanc et de neige, comme les scenes de Create).
// Les coordonnees ci-dessous doivent rester alignees avec client/ponder/RiftPonderScenes.java.
// (Remplace l'ancien make_ponder.py : pas de Python sur la machine de dev.)
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const OUT = path.join(__dirname, '..', 'src', 'main', 'resources', 'assets', 'riftnavigator', 'ponder');
const W = { waterlogged: 'false' };

// --- NBT minimal (big-endian, gzip) ---
const str = (v) => { const b = Buffer.from(v, 'utf8'); const h = Buffer.alloc(2); h.writeUInt16BE(b.length); return Buffer.concat([h, b]); };
const int = (v) => { const b = Buffer.alloc(4); b.writeInt32BE(v); return b; };
const tag = (t, name, payload) => Buffer.concat([Buffer.from([t]), str(name), payload]);
const compound = (items) => Buffer.concat([...items.map(([t, n, p]) => tag(t, n, p)), Buffer.from([0])]);
const list = (type, payloads) => Buffer.concat([Buffer.from([type]), int(payloads.length), ...payloads]);
const INT = 3, STR = 8, LIST = 9, COMP = 10;

class Scene {
    constructor(size, height) {
        this.size = size; this.height = height;
        this.palette = []; this.index = new Map(); this.blocks = new Map();
        for (let x = 0; x < size; x++)
            for (let z = 0; z < size; z++)
                this.put(x, 0, z, (x + z) % 2 === 0 ? 'minecraft:white_concrete' : 'minecraft:snow_block');
    }
    put(x, y, z, name, props = {}) {
        const sorted = Object.keys(props).sort().map((k) => [k, props[k]]);
        const key = name + JSON.stringify(sorted);
        if (!this.index.has(key)) { this.index.set(key, this.palette.length); this.palette.push([name, sorted]); }
        this.blocks.set(`${x},${y},${z}`, { x, y, z, name, state: this.index.get(key) });
    }
    get(x, y, z) { return this.blocks.get(`${x},${y},${z}`); }
    /** Barriere : les connexions sont calculees ici (Ponder n'actualise pas les formes). */
    fence(x, y, z, name = 'minecraft:spruce_fence') { this.put(x, y, z, name, { ...W, north: 'false', east: 'false', south: 'false', west: 'false' }); this.fences = (this.fences || []).concat([[x, y, z, name]]); }
    connectFences() {
        const isFence = (x, y, z) => { const b = this.get(x, y, z); return b && b.name.endsWith('_fence'); };
        for (const [x, y, z, name] of this.fences || []) {
            this.put(x, y, z, name, {
                ...W,
                north: String(isFence(x, y, z - 1)), south: String(isFence(x, y, z + 1)),
                west: String(isFence(x - 1, y, z)), east: String(isFence(x + 1, y, z)),
            });
        }
    }
    save(name) {
        this.connectFences();
        const pal = this.palette.map(([block, props]) => {
            const items = [[STR, 'Name', str(block)]];
            if (props.length) items.push([COMP, 'Properties', compound(props.map(([k, v]) => [STR, k, str(v)]))]);
            return compound(items);
        });
        const used = [...this.blocks.values()].sort((a, b) => a.x - b.x || a.y - b.y || a.z - b.z);
        const blk = used.map((b) => compound([[LIST, 'pos', list(INT, [int(b.x), int(b.y), int(b.z)])], [INT, 'state', int(b.state)]]));
        const root = compound([
            [INT, 'DataVersion', int(3955)],
            [LIST, 'size', list(INT, [int(this.size), int(this.height), int(this.size)])],
            [LIST, 'palette', list(COMP, pal)],
            [LIST, 'blocks', list(COMP, blk)],
            [LIST, 'entities', list(COMP, [])],
        ]);
        fs.writeFileSync(path.join(OUT, name + '.nbt'), zlib.gzipSync(Buffer.concat([Buffer.from([COMP]), str(''), root])));
        console.log(name, this.blocks.size, 'blocs');
    }
}

const stairs = (facing) => ({ facing, half: 'top', shape: 'straight', ...W });

/**
 * Petite coque de dirigeable, proue au nord (z0), poupe au sud (z1), largeur x0..x1 (5 blocs).
 * y : quille (escaliers renverses en bordage) ; y + 1 : pont ; y + 2 : bastingage (barrieres).
 * skipRail(x, z) : laisse libre une case du bastingage (pour une machine).
 */
function hullNS(s, x0, x1, z0, z1, y, skipRail = () => false) {
    const xm = (x0 + x1) >> 1;
    for (let z = z0 + 1; z < z1; z++) {
        for (let x = x0 + 1; x < x1; x++) s.put(x, y, z, 'minecraft:spruce_planks');
        s.put(x0, y, z, 'minecraft:spruce_stairs', stairs('east'));
        s.put(x1, y, z, 'minecraft:spruce_stairs', stairs('west'));
    }
    for (let x = x0 + 1; x < x1; x++) {
        s.put(x, y, z0, 'minecraft:spruce_stairs', stairs('south'));
        s.put(x, y, z1, 'minecraft:spruce_stairs', stairs('north'));
    }
    // Pont : bordure en chene noir, planches d'epicea au centre, proue en pointe
    for (let z = z0; z <= z1; z++) {
        for (let x = x0; x <= x1; x++) {
            if (z === z0 && (x === x0 || x === x1)) continue;
            const edge = x === x0 || x === x1 || z === z0 || z === z1;
            s.put(x, y + 1, z, edge ? 'minecraft:dark_oak_planks' : (x === xm ? 'minecraft:stripped_spruce_log' : 'minecraft:spruce_planks'),
                edge || x !== xm ? {} : { axis: 'z' });
        }
    }
    // Bastingage
    for (let z = z0 + 1; z <= z1; z++) {
        if (!skipRail(x0, z)) s.fence(x0, y + 2, z);
        if (!skipRail(x1, z)) s.fence(x1, y + 2, z);
    }
    for (let x = x0 + 1; x < x1; x++) if (!skipRail(x, z1)) s.fence(x, y + 2, z1);
    for (let x = x0 + 1; x < x1; x++) if (x !== xm && !skipRail(x, z0)) s.fence(x, y + 2, z0);
}

/** Ballon (enveloppe d'Aeronautics) sur quatre mats, au-dessus de x0..x1 / z0..z1. */
function balloon(s, x0, x1, z0, z1, yMast, yBalloon, color = 'white') {
    for (const [x, z] of [[x0, z0], [x1, z0], [x0, z1], [x1, z1]])
        for (let y = yMast; y < yBalloon; y++) s.fence(x, y, z);
    for (let x = x0; x <= x1; x++)
        for (let z = z0; z <= z1; z++) s.put(x, yBalloon, z, `aeronautics:${color}_envelope`);
    for (let x = x0 + 1; x < x1; x++)
        for (let z = z0; z <= z1; z++) s.put(x, yBalloon + 1, z, `aeronautics:${color}_envelope`);
}

const lantern = { hanging: 'false', ...W };

// 1. Generateur de faille : petit dirigeable 5 x 7, proue au nord.
//    Coque y 1..3, machines sur le pont (y 3), ballon y 6..7 au-dessus de z 1..4 (le generateur reste a decouvert).
let s = new Scene(7, 8);
hullNS(s, 1, 5, 0, 6, 1);
s.put(3, 3, 0, 'riftnavigator:rift_emitter', { facing: 'north' });
s.put(3, 3, 3, 'riftnavigator:rift_console', { facing: 'south' });
s.put(2, 3, 5, 'riftnavigator:rift_generator', { axis: 'x', charging: 'false' });
s.put(3, 3, 5, 'create:shaft', { axis: 'x', ...W });
s.put(4, 3, 5, 'create:creative_motor', { facing: 'west', ...W });
s.put(1, 4, 6, 'riftnavigator:rift_lantern', lantern);
s.put(5, 4, 6, 'riftnavigator:rift_lantern', lantern);
balloon(s, 1, 5, 1, 4, 4, 6, 'white');
s.save('rift_generator');

// 2. Ancre dimensionnelle : herbe, ancre au centre
s = new Scene(7, 3);
for (let x = 0; x < 7; x++) for (let z = 0; z < 7; z++) s.put(x, 1, z, 'minecraft:grass_block', { snowy: 'false' });
s.put(3, 2, 3, 'riftnavigator:dimensional_anchor');
s.save('dimensional_anchor');

// 3. Chargeur de cellules
s = new Scene(5, 2);
s.put(1, 1, 2, 'riftnavigator:cell_charger', { axis: 'x' });
s.put(2, 1, 2, 'create:shaft', { axis: 'x', ...W });
s.put(3, 1, 2, 'create:creative_motor', { facing: 'west', ...W });
s.save('cell_charger');

// 4. Palier de volant d'inertie : axe vertical, masses autour, moteur au-dessus, levier
s = new Scene(9, 4);
s.put(4, 1, 4, 'riftnavigator:flywheel_bearing', { axis: 'y' });
s.put(4, 2, 4, 'create:shaft', { axis: 'y', ...W });
s.put(4, 3, 4, 'create:creative_motor', { facing: 'down', ...W });
for (const [x, z] of [[2, 2], [4, 2], [6, 2], [2, 4], [2, 6], [4, 6], [6, 6], [0, 0], [8, 0], [0, 8], [8, 8]])
    s.put(x, 1, z, 'riftnavigator:flywheel_mass');
s.put(4, 1, 5, 'minecraft:lever', { face: 'floor', facing: 'south', powered: 'false' });
s.put(5, 1, 4, 'minecraft:comparator', { facing: 'west', mode: 'compare', powered: 'false' });
s.put(6, 1, 4, 'minecraft:redstone_lamp', { lit: 'false' });
s.save('flywheel_bearing');

// 5. Ancre connecteur : quai a l'ouest (x 0..1), dirigeable fille a l'est, proue a l'ouest.
//    Coque x 4..8 / z 2..6 (quille y 1, pont y 2, bastingage y 3), ballon y 5..6, connecteur en (3, 2, 4).
s = new Scene(9, 7);
for (let z = 2; z <= 6; z++) {
    s.put(0, 1, z, 'minecraft:stone_bricks');
    s.put(1, 1, z, 'minecraft:stone_bricks');
}
s.put(0, 2, 2, 'minecraft:stone_brick_wall', { up: 'true', north: 'none', south: 'none', east: 'none', west: 'none', ...W });
s.put(0, 2, 6, 'minecraft:stone_brick_wall', { up: 'true', north: 'none', south: 'none', east: 'none', west: 'none', ...W });
s.put(0, 3, 2, 'riftnavigator:rift_lantern', lantern);
s.put(0, 3, 6, 'riftnavigator:rift_lantern', lantern);
s.put(1, 2, 4, 'riftnavigator:connector_anchor', { facing: 'east', docked: 'false' });
// Coque orientee est-ouest
for (let x = 5; x <= 7; x++) {
    for (let z = 3; z <= 5; z++) s.put(x, 1, z, 'minecraft:spruce_planks');
    s.put(x, 1, 2, 'minecraft:spruce_stairs', stairs('south'));
    s.put(x, 1, 6, 'minecraft:spruce_stairs', stairs('north'));
}
for (let z = 3; z <= 5; z++) {
    s.put(4, 1, z, 'minecraft:spruce_stairs', stairs('east'));
    s.put(8, 1, z, 'minecraft:spruce_stairs', stairs('west'));
}
for (let x = 4; x <= 8; x++)
    for (let z = 2; z <= 6; z++) {
        if (x === 4 && (z === 2 || z === 6)) continue;
        const edge = x === 4 || x === 8 || z === 2 || z === 6;
        s.put(x, 2, z, edge ? 'minecraft:dark_oak_planks' : 'minecraft:spruce_planks');
    }
for (let x = 5; x <= 8; x++) { s.fence(x, 3, 2); s.fence(x, 3, 6); }
for (const z of [3, 5]) { s.fence(4, 3, z); s.fence(8, 3, z); }
s.fence(8, 3, 4);
s.put(3, 2, 4, 'riftnavigator:rift_connector', { facing: 'west', docked: 'false' });
balloon(s, 5, 7, 3, 5, 3, 5, 'orange');
s.save('connector_anchor');

// 6. Ancre de vaisseau-mere : coque 5 x 7 flanquee de deux ballons, ancre au centre du pont (3, 3, 3)
s = new Scene(7, 6);
hullNS(s, 1, 5, 0, 6, 1, (x, z) => x === 3 && z === 6);
s.put(3, 3, 3, 'riftnavigator:mothership_anchor');
s.put(3, 3, 6, 'riftnavigator:rift_console', { facing: 'north' });
s.put(3, 3, 0, 'riftnavigator:rift_emitter_t2', { facing: 'north' });
for (const x of [0, 6]) {
    for (let z = 1; z <= 5; z++) { s.put(x, 4, z, 'aeronautics:purple_envelope'); s.put(x, 5, z, 'aeronautics:purple_envelope'); }
    s.fence(x, 3, 2);
    s.fence(x, 3, 4);
}
s.put(1, 4, 6, 'riftnavigator:rift_lantern', lantern);
s.put(5, 4, 6, 'riftnavigator:rift_lantern', lantern);
s.save('mothership_anchor');
