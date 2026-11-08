# Prop artwork

The prop set uses 32×32 pixel textures (64px for the two-block cushion panels), a consistent upper-left light direction
for inventory sprites, and native Minecraft cuboid models. Luna's entity model
and entity texture are deliberately unchanged. This pass also leaves her
existing animation set intact.

The bed keeps its 2×2 footprint and all sixteen facing/quarter combinations.
A recessed knitted cushion sits at 3.5 pixels, surrounded by raised padded sides.
Four broad corner pillows rotated 45 degrees give the bed a rounded-square
outline, and a lower front lip makes an entry. The complete item uses ten
cuboids; the placed bed uses twenty after splitting into block quarters.
The bolsters reuse the knitted center of the cushion artwork with consistent
material scale. Normal Minecraft shading is enabled. The bowl keeps its
existing footprint and five food states; its steel inner faces and red enamel
outer faces share one mesh. The waste pile fits the existing selection shape.

## Editing and exporting

Reviewed artwork masters live in `tools/texgen/artwork/{item,block}/`. These
128×128 PNGs (128×32 for the cushion side strip) are the source of truth; the old procedural texture generator has
been replaced so it cannot accidentally overwrite this artwork with the old
sprites. Runtime images use nearest-neighbor sampling at 32×32, with a 64×64
cushion top and 64×16 side strip so the fine stitches survive across two blocks.
Inventory alpha is made binary for Minecraft's generated-item extrusion.

From the repository root:

```sh
python tools/texgen/gen_textures.py
python tools/modelgen/gen_dog_bed.py
python tools/modelgen/gen_props.py
python tools/modelgen/preview_props.py build/art-review/props.png
./gradlew build
```

Exporting needs ImageMagick 7. The offline preview needs Pillow and NumPy. The
preview renders the actual model JSON, face UVs, and exported textures, but is
not a screenshot of Minecraft. Check lighting, inventory scale, held items,
all bowl fill levels, and bed rotation in-game when doing further art changes.

## Artwork prompts

The artwork was generated with the built-in image generation tool, then
resampled for the game. No API key or network access is needed to re-export.
The prompt set used these common constraints and per-asset subjects:

Inventory constraints: “Production Minecraft inventory sprite. Single object
isolated on actual transparency, centered with 12 percent padding. Crisp
32×32 logical pixel art enlarged with hard square pixels, no antialiasing,
restrained 8-color palette, colored dark outline, upper-left lighting, readable
silhouette at 32px. No text, ground, external shadow or extra objects.”

| Asset | Subject and material direction |
| --- | --- |
| Tennis ball | Lime green, stepped circular silhouette, dark olive outline, yellow-green highlight, two ivory curved tennis seams. |
| Squeaky bone | Rose-pink rubber bone at 45 degrees, two rounded lobes at each end, narrow shaft, pale pink highlights and burgundy shadows; seven colors. |
| Rope toy | Red and ivory braided cotton on a diagonal, chunky blue knots, short cream tassels at both ends. |
| Rubber chicken | Yellow toy in right-facing profile, long upright neck, red comb, orange beak and dangling legs, black dot eye, little wing, golden shadows. |
| Dog treat | Golden baked bone biscuit, slightly tilted, distinct lobes, toasted bevel, deliberate baking holes along the shaft. |
| Skull item | Generic canine skull in right-facing profile, ivory and beige, rounded cranium, long snout, brown eye socket, nasal opening, two canines, separated jaw. |
| Waste item | Three chocolate-brown stepped coils tapering to a curled tip, warm highlights, dark umber outline; no face. |

Block constraints: “Seamless square Minecraft texture tile. Fill the entire
canvas edge to edge with only the material, flat orthographic albedo, no
perspective or object, no border, no text, no lighting gradient. Crisp 32×32
logical pixel art enlarged as hard square pixel clusters, not photographic,
no blur. Limited palette, subtle organized detail, seamless on all four edges.”

| Asset | Subject and material direction |
| --- | --- |
| Bed fabric | Warm charcoal cotton basket weave, short interlaced threads in #77716c, #837c75 and #918980; no mottling or isolated stone-like spots. |
| Cushion top | A complete warm silver-gray/greige knitted panel, orderly paired yarn stitches, gently padded edge shading, and a broken sewn perimeter. |
| Cushion side | A short horizontal knitted-cloth panel with a dashed upper seam, interlocking yarn rows, padded highlight, and darker bottom hem. |
| Bowl enamel | Muted cherry-red glaze, sparse coral pixel highlights and wine-red flecks, uniform color without objects or seams. |
| Bowl metal | Pale brushed stainless steel, restrained short horizontal streaks in three silver tones, low contrast and uniform brightness, no reflections or gradients. |
| Kibble | Dense angular golden and reddish-brown pellets, 3–5 logical pixels, gold highlights, brown shadows, dark chocolate gaps. |
| Waste block | Muted cocoa base, broad irregular curved horizontal bands of warm brown and umber; no individual objects or face. |
| Smear | Opaque earthy brown, irregular horizontal drag streaks, broken dark lines and subtle ochre pixel highlights. |

The cushion top maps once across the recessed sleeping area, with each placed
quarter sampling its own quadrant. Side faces use a dedicated shallow fabric
strip. Each rotated corner fits entirely inside its block quarter; the tiny
height offset at its top avoids coplanar faces where the corner overlaps the
straight bolster. The preview tool supports these native Y-axis rotations.
The sleeping/collision height is 3.5 pixels; the selection shape reaches the
highest bolster at 7.0625 pixels. Luna's own model and texture are unchanged.

The built-in image generation prompts for the fabric revision are recorded in
[`bed-fabric-prompts.json`](../tools/texgen/bed-fabric-prompts.json).

![Rounded bolster dog bed preview](dog-bed-preview.png)
