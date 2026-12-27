"""Render the saved walk and its previous version, at the same cycle cadence."""
import base64
import argparse
import io
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from blockbench_ik import bake_model, walk_distance_per_cycle, gait_distance_per_cycle
from test_blockbench_ik import positions, transform, blend_clips, overlay_clip

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--before', type=Path, help='Modele sauvegarde a comparer avec la marche actuelle.')
parser.add_argument('--output', default='abyss_prowler_walk')
parser.add_argument('--side', action='store_true')
parser.add_argument('--same-speed', action='store_true', help='Comparer a vitesse de deplacement identique.')
parser.add_argument('--flow', action='store_true', help='Montrer repos, marche et retour au repos avant/apres.')
parser.add_argument('--attack', action='store_true', help='Comparer ancienne et nouvelle attaque depuis l idle.')
parser.add_argument('--run', action='store_true', help='Apercu de la course, a sa cadence Blockbench.')
args = parser.parse_args()
OUT = ROOT/'build/animation-review'
OUT.mkdir(parents=True, exist_ok=True)
model = json.loads((ROOT/'blockbench/creatures/abyss_prowler.bbmodel').read_text(encoding='utf-8'))
model = bake_model(model)
old = next(a for a in model['animations'] if a['name'].endswith('.walk_before_ik'))
old_distance = 6.5/.72/16
if args.before:
    before_model = bake_model(json.loads(args.before.read_text(encoding='utf-8')))
    old = next(a for a in before_model['animations'] if a['name'].endswith('.walk'))
    old_distance = walk_distance_per_cycle(before_model)
new = next(a for a in model['animations'] if a['name'].endswith('.walk'))
new_distance = walk_distance_per_cycle(model)
if args.run:
    new = next(a for a in model['animations'] if a['name'].endswith('.run'))
    new_distance = gait_distance_per_cycle(model, 'run')
    if args.before:
        old = next(a for a in before_model['animations'] if a['name'].endswith('.run'))
        old_distance = gait_distance_per_cycle(before_model, 'run')
if args.flow or args.attack:
    if not args.before: parser.error('--flow necessite --before')
    old_idle = next(a for a in before_model['animations'] if a['name'].endswith('.idle'))
    new_idle = next(a for a in model['animations'] if a['name'].endswith('.idle'))
if args.attack:
    old_attack = next(a for a in before_model['animations'] if a['name'].endswith('.attack'))
    new_attack = next(a for a in model['animations'] if a['name'].endswith('.attack'))
texture = np.asarray(Image.open(io.BytesIO(base64.b64decode(model['textures'][0]['source'].split(',')[1]))).convert('RGBA'))
groups = {g['uuid']: g for g in model['groups']}
elements = {e['uuid']: e for e in model['elements']}
faces = {
    'north': ([1, 1, 0], [-1, 0, 0], [0, -1, 0], [0, 0, -1]),
    'south': ([0, 1, 1], [1, 0, 0], [0, -1, 0], [0, 0, 1]),
    'east': ([1, 1, 1], [0, 0, -1], [0, -1, 0], [1, 0, 0]),
    'west': ([0, 1, 0], [0, 0, 1], [0, -1, 0], [-1, 0, 0]),
    'up': ([1, 1, 1], [-1, 0, 0], [0, 0, -1], [0, 1, 0]),
    'down': ([1, 0, 0], [-1, 0, 0], [0, 0, 1], [0, -1, 0]),
}
patches = []


def collect(children, parent=None):
    for item in children:
        if isinstance(item, dict):
            collect(item.get('children', []), item['uuid'])
            continue
        cube = elements.get(item, {})
        if cube.get('type', 'cube') != 'cube' or 'from' not in cube or not cube.get('visibility', True): continue
        origin = np.array(groups[parent]['origin'])
        lo = np.array(cube['from'])-cube.get('inflate', 0)
        hi = np.array(cube['to'])+cube.get('inflate', 0)
        size = hi-lo
        cube_rotation = transform([0, 0, 0], cube.get('rotation', [0, 0, 0]), [1, 1, 1])[:3, :3]
        cube_pivot = np.array(cube.get('origin', groups[parent]['origin']))
        for side, (corner, u, v, normal) in faces.items():
            uv = cube.get('faces', {}).get(side, {}).get('uv')
            if not uv: continue
            width, height = round(abs(uv[2]-uv[0])), round(abs(uv[3]-uv[1]))
            if not width or not height: continue
            start = lo+size*corner
            axis_u, axis_v = np.array(u)*size, np.array(v)*size
            points, colors = [], []
            for y in range(height):
                for x in range(width):
                    tx = min(texture.shape[1]-1, max(0, int(uv[0]+(x+.5)/width*(uv[2]-uv[0]))))
                    ty = min(texture.shape[0]-1, max(0, int(uv[1]+(y+.5)/height*(uv[3]-uv[1]))))
                    color = texture[ty, tx]
                    if color[3] < 128: continue
                    quad = np.array([start+axis_u*xx/width+axis_v*yy/height for xx, yy in
                                     [(x, y), (x+1, y), (x+1, y+1), (x, y+1)]])
                    quad = (quad-cube_pivot) @ cube_rotation.T+cube_pivot-origin
                    points.append(quad)
                    colors.append(color[:3])
            if points:
                patches.append((groups[parent]['name'], np.array(points), np.array(colors), cube_rotation @ normal))


collect(model['outliner'])
yaw, pitch = np.radians([-55, 16] if args.attack else [90, 8] if args.side else [65, 16])
forward = np.array([math.sin(yaw)*math.cos(pitch), -math.sin(pitch), math.cos(yaw)*math.cos(pitch)])
right = np.cross(forward, [0, 1, 0]); right /= np.linalg.norm(right)
up = np.cross(right, forward)
camera = np.array([right, -up, forward])
light = np.array([-.35, 1, -.6]); light /= np.linalg.norm(light)
center = np.array([0, 14 if args.attack else 10, 3])
scale = 7.8 if args.attack else 8.1


def project(points):
    return (points-center) @ camera.T


def panel(animation, phase, label, floor_distance):
    image = Image.new('RGB', (640, 490), '#171e2b')
    draw = ImageDraw.Draw(image)
    offset = np.array([320, 242])
    def screen(points): return project(np.array(points))[:, :2]*scale+offset
    # Treadmill floor: one grid interval passes during a complete cycle.
    interval = (new_distance if args.flow or args.run else old_distance)*16
    for x in range(-32, 33, 8):
        p = screen([[x, -.12, -48], [x, -.12, 56]])
        draw.line([tuple(v) for v in p], fill='#283448')
    for i in range(-6, 8):
        z = interval*i+floor_distance
        p = screen([[-32, -.12, z], [32, -.12, z]])
        draw.line([tuple(v) for v in p], fill='#283448')
    matrices = positions(model, animation, phase*animation['length'], matrices=True)
    vertices, shades, depth = [], [], []
    for name, points, colors, normal in patches:
        matrix = matrices[name]
        n = matrix[:3, :3] @ normal
        if np.dot(n, forward) > .01: continue
        transformed = points @ matrix[:3, :3].T+matrix[:3, 3]
        projected = project(transformed)
        vertices.extend(projected[:, :, :2]*scale+offset)
        depth.extend(projected[:, :, 2].mean(axis=1))
        illumination = .72+.28*max(0, float(np.dot(n/np.linalg.norm(n), light)))
        # Make the dark material readable while retaining the actual texture.
        shades.extend(np.clip(colors*illumination*1.25, 0, 255).astype('uint8'))
    for i in np.argsort(depth)[::-1]:
        draw.polygon([tuple(p) for p in vertices[i]], fill=tuple(shades[i]))
    draw.text((24, 16), label, font=FONT_BOLD, fill='#f1edff')
    subtitle = ('Poursuite — cycle de '+f"{animation['length']:g}".replace('.', ',')+' s') if args.run else 'Attaque puis retour au repos' if args.attack else 'Repos → marche → repos' if args.flow else 'Même vitesse de déplacement ; cadence réduite à droite' if args.same_speed else 'Même durée de cycle pour comparer les mouvements'
    draw.text((24, 449), subtitle, font=FONT_SMALL, fill='#a4b0c5')
    return image


FONT_BOLD = ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', 23)
FONT_SMALL = ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf', 16)
frames = []
frame_count = 42 if args.run else 236 if args.flow or args.attack else 96 if args.same_speed else 48
for frame in range(frame_count):
    phase = frame/frame_count
    old_phase = (phase*new_distance/old_distance)%1 if args.same_speed else phase
    width = 640 if args.run and not args.before else 1280
    image = Image.new('RGB', (width, 540), '#101623')
    if args.run:
        if args.before:
            image.paste(panel(old, phase, 'Avant — rebond vertical', phase*old_distance*16), (0, 0))
        image.paste(panel(new, phase, 'Essai — foulée étendue', phase*new_distance*16), (640 if args.before else 0, 0))
    elif args.attack:
        time = phase*new_idle['length']*2
        started = 4 if time >= 4 else 1
        elapsed = time-started
        old_length = old_attack['length']
        old_weight = max(0, min(1, elapsed/.06, (old_length-elapsed)/.12)) if 0 <= elapsed < old_length else 0
        old_mix = overlay_clip(old_idle, time%old_idle['length'], old_attack,
                               max(0, elapsed), old_weight)
        attack_length = new_attack['length']
        weight = max(0, min(1, elapsed/.06, (attack_length-elapsed)/.12)) if 0 <= elapsed < attack_length else 0
        new_mix = overlay_clip(new_idle, time%new_idle['length'], new_attack, max(0, elapsed), weight)
        image.paste(panel(old_mix, 0, 'Avant — attaque discrète', 0), (0, 0))
        image.paste(panel(new_mix, 0, 'Essai — redressement et frappe', 0), (640, 0))
    elif args.flow:
        time = phase*new_idle['length']*2
        if time < 1:
            weight, travel_time = 0, 0
        elif time < 1.5:
            u=(time-1)/.5
            weight, travel_time = u*u*(3-2*u), .5*(u**3-.5*u**4)
        elif time < 3.6:
            weight, travel_time = 1, .25+time-1.5
        elif time < 4.1:
            u=(time-3.6)/.5
            weight, travel_time = 1-u*u*(3-2*u), 2.35+.5*(u-u**3+.5*u**4)
        else:
            weight, travel_time = 0, 2.6
        old_mix = blend_clips(old_idle, time%old_idle['length'], old, travel_time%old['length'], weight)
        new_mix = blend_clips(new_idle, time%new_idle['length'], new, travel_time%new['length'], weight)
        floor_distance = travel_time/new['length']*new_distance*16
        image.paste(panel(old_mix, 0, 'Avant — repos haut / traque basse', floor_distance), (0, 0))
        image.paste(panel(new_mix, 0, 'Essai — repos souple / marche détendue', floor_distance), (640, 0))
    else:
        left_label = 'Avant — petits pas rapides' if args.same_speed else 'Avant — marche sauvegardée' if args.before else 'Avant — rotation des pattes'
        right_label = 'Essai — enjambées doublées' if args.same_speed else 'Essai — marche actuelle'
        image.paste(panel(old, old_phase, left_label, phase*new_distance*16 if args.same_speed else phase*old_distance*16), (0, 0))
        image.paste(panel(new, phase, right_label, phase*new_distance*16), (640, 0))
    draw = ImageDraw.Draw(image)
    if not args.run or args.before: draw.line([(640, 0), (640, 490)], fill='#4a4264', width=2)
    draw.text((24, 507), 'ABYSS PROWLER  •  Course  •  rendu hors jeu' if args.run else 'ABYSS PROWLER  •  Morsure et patte avant gauche  •  rendu de contrôle hors jeu' if args.attack else 'ABYSS PROWLER  •  Repos et locomotion  •  rendu de contrôle hors jeu' if args.flow else 'ABYSS PROWLER  •  Comparaison des enjambées  •  rendu de contrôle hors jeu', font=FONT_SMALL, fill='#c9bedc')
    draw.rectangle((0, 489, round(width*phase), 492), fill='#b27ef4')
    frames.append(image)
    if frame%24 == 0: print('Aperçu :', frame+1, '/', frame_count, flush=True)
durations = [10*(round((frame+1)*new['length']*100/frame_count)-round(frame*new['length']*100/frame_count)) for frame in range(frame_count)] if args.run else [30 if frame%3 else 40 for frame in range(frame_count)]
frames[0].save(OUT/(args.output+'.gif'), save_all=True, append_images=frames[1:], duration=durations, loop=0, disposal=2)
frames[18 if args.run else 12].save(OUT/(args.output+'.png'))
if args.flow: frames[75].save(OUT/(args.output+'_walking.png'))
if args.attack:
    frames[40].save(OUT/(args.output+'_rear.png'))
    frames[46].save(OUT/(args.output+'_strike.png'))
print(OUT/(args.output+'.gif'))
