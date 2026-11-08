"""Offline textured orthographic prop preview (not an in-game screenshot).

Uses the actual model JSON, face UVs and PNGs. Requires Pillow and numpy.
Run: python tools/modelgen/preview_props.py [output.png]
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/lunamod'


def quads(f, t):
    x, y, z = f
    X, Y, Z = t
    return {
        'up': [(x,Y,z), (X,Y,z), (X,Y,Z), (x,Y,Z)],
        'down': [(x,y,Z), (X,y,Z), (X,y,z), (x,y,z)],
        'north': [(X,Y,z), (x,Y,z), (x,y,z), (X,y,z)],
        'south': [(x,Y,Z), (X,Y,Z), (X,y,Z), (x,y,Z)],
        'west': [(x,Y,z), (x,Y,Z), (x,y,Z), (x,y,z)],
        'east': [(X,Y,Z), (X,Y,z), (X,y,z), (X,y,Z)],
    }


def render(model, size=380, scale=9, yaw=35):
    textures = {key: np.asarray(Image.open(ASSETS/'textures'/(value.split(':')[1]+'.png')).convert('RGBA'))
                for key, value in model['textures'].items()}
    a, b = math.radians(yaw), math.radians(30)
    right = np.array([math.cos(a), 0, -math.sin(a)])
    toward = np.array([math.sin(a)*math.cos(b), math.sin(b), math.cos(a)*math.cos(b)])
    up = np.cross(toward, right)
    matrix = np.array([right, up, toward])
    canvas = np.empty((size, size, 3), dtype=np.uint8)
    canvas[:] = (39, 48, 58)
    depth = np.full((size, size), -np.inf)
    for e in model['elements']:
        for name, points in quads(e['from'], e['to']).items():
            if name not in e['faces']:
                continue
            face = e['faces'][name]
            tex = textures[face['texture'][1:]]
            points = np.array(points, dtype=float)
            if 'rotation' in e:
                rotation = e['rotation']
                angle = math.radians(rotation['angle'])
                c, s = math.cos(angle), math.sin(angle)
                rotations = {
                    'x': np.array([[1,0,0], [0,c,-s], [0,s,c]]),
                    'y': np.array([[c,0,s], [0,1,0], [-s,0,c]]),
                    'z': np.array([[c,-s,0], [s,c,0], [0,0,1]])}
                origin = np.array(rotation['origin'])
                points = (points-origin) @ rotations[rotation['axis']].T + origin
            p = (points-[8, 0, 8]) @ matrix.T
            p[:, 0] = p[:, 0]*scale + size/2
            p[:, 1] = -p[:, 1]*scale + size*0.66
            u, v, U, V = face.get('uv', [0, 0, 16, 16])
            uv = np.array([[u,v], [U,v], [U,V], [u,V]]) / 16
            for ids in ((0,1,2), (0,2,3)):
                tri = p[list(ids)]
                coords = uv[list(ids)]
                x0, y0 = np.maximum(np.floor(tri[:,:2].min(0)).astype(int), 0)
                x1, y1 = np.minimum(np.ceil(tri[:,:2].max(0)).astype(int), size-1)
                if x1 < x0 or y1 < y0:
                    continue
                xx, yy = np.meshgrid(np.arange(x0,x1+1)+0.5, np.arange(y0,y1+1)+0.5)
                A, B, C = tri
                den = (B[1]-C[1])*(A[0]-C[0])+(C[0]-B[0])*(A[1]-C[1])
                if abs(den) < 1e-8:
                    continue
                w0 = ((B[1]-C[1])*(xx-C[0])+(C[0]-B[0])*(yy-C[1]))/den
                w1 = ((C[1]-A[1])*(xx-C[0])+(A[0]-C[0])*(yy-C[1]))/den
                w2 = 1-w0-w1
                zz = w0*A[2]+w1*B[2]+w2*C[2]
                dep = depth[y0:y1+1,x0:x1+1]
                mask = (w0>=-1e-6)&(w1>=-1e-6)&(w2>=-1e-6)&(zz>dep)
                tx = (w0*coords[0,0]+w1*coords[1,0]+w2*coords[2,0])*tex.shape[1]
                ty = (w0*coords[0,1]+w1*coords[1,1]+w2*coords[2,1])*tex.shape[0]
                color = tex[np.clip(ty.astype(int),0,tex.shape[0]-1),np.clip(tx.astype(int),0,tex.shape[1]-1)]
                mask &= color[:,:,3]>127
                shade = {'up':1, 'down':0.5, 'north':0.7, 'south':0.88, 'east':0.78, 'west':0.65}[name]
                if not e.get('shade', True):
                    shade = 1
                canvas[y0:y1+1,x0:x1+1][mask] = (color[:,:,:3]*shade).astype(np.uint8)[mask]
                dep[mask] = zz[mask]
    return Image.fromarray(canvas)


def main():
    out = Path(sys.argv[1]) if len(sys.argv)>1 else Path('build/art-review/props.png')
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet = Image.new('RGB', (1140, 800), '#1d252e')
    d = ImageDraw.Draw(sheet)
    font_path = '/usr/share/fonts/TTF/DejaVuSans.ttf'
    try:
        title = ImageFont.truetype(font_path, 24)
        label = ImageFont.truetype(font_path, 15)
    except OSError:
        title = label = ImageFont.load_default()
    d.text((24,18), 'LUNA MOD  /  PROP ART', font=title, fill='#f0e6d6')
    specs = [('item/dog_bed', 'Bolster bed · recessed cushion', 8, 35),
             ('block/food_bowl_0', 'Empty enamel bowl', 22, 215),
             ('block/food_bowl_4', 'Full bowl · raised kibble', 22, 215)]
    for i, (path, text, scale, yaw) in enumerate(specs):
        model = json.loads((ASSETS/'models'/(path+'.json')).read_text())
        sheet.paste(render(model, scale=scale, yaw=yaw), (i*380,60))
        d.text((i*380+20,425), text, font=label, fill='#ecdfce')
    names = ['tennis_ball','squeaky_bone','rope_toy','rubber_chicken','dog_treat','luna_skull','dog_poop']
    for i, name in enumerate(names):
        im = Image.open(ASSETS/'textures/item'/(name+'.png')).convert('RGBA').resize((128,128),Image.Resampling.NEAREST)
        sheet.paste(im,(i*160+16,480),im)
        d.text((i*160+16,625), name.replace('_',' ').title(), font=label, fill='#ecdfce')
    d.text((24,720), '32px item artwork · native block geometry · offline asset preview', font=label, fill='#aab5bc')
    d.text((24,750), 'Luna’s model and texture are unchanged.', font=label, fill='#aab5bc')
    sheet.save(out)


if __name__ == '__main__':
    main()
