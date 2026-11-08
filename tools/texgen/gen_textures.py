"""Export the reviewed artwork to Minecraft textures without a network dependency.

The checked-in artwork/ PNGs are the editable source of truth. Do not regenerate
Luna's entity texture here. Requires ImageMagick 7 (magick).
Run from anywhere: python tools/texgen/gen_textures.py
"""
from pathlib import Path
import shutil
import subprocess

ROOT = Path(__file__).resolve().parent
OUT = ROOT.parents[1] / 'src/main/resources/assets/lunamod/textures'


def main():
    magick = shutil.which('magick')
    if not magick:
        raise SystemExit('Install ImageMagick 7 to export the reviewed texture artwork.')
    for source in sorted((ROOT / 'artwork').glob('*/*.png')):
        kind = source.parent.name
        if kind not in ('item', 'block'):
            raise ValueError(f'Unexpected texture category: {kind}')
        target = OUT / kind / source.name
        target.parent.mkdir(parents=True, exist_ok=True)
        # One cushion panel spans two blocks. 64px retains the tiny sewn
        # stitches at the same density as a 32px single-block material.
        size = {'dog_bed_cushion.png': '64x64!',
                'dog_bed_cushion_side.png': '64x16!'}.get(source.name, '32x32!')
        args = [magick, str(source), '-filter', 'point', '-resize', size]
        if kind == 'item':
            # Vanilla generated-item extrusion needs clean binary alpha.
            args += ['-channel', 'A', '-threshold', '50%', '+channel']
        args += ['-strip', str(target)]
        subprocess.run(args, check=True)
        print(target.relative_to(OUT))


if __name__ == '__main__':
    main()
