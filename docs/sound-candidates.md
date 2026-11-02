# Sound candidates

Real recordings that replaced the vanilla placeholders in `sounds.json`. Every clip here was checked on its
own page: all are **CC0** (free to ship in the mod jar, no credit required) unless marked otherwise.
The authors are credited in `CREDITS.md` anyway; qubodup and Rolly-SFX ask for it.

**Status:** every top pick except the `woof` row is now in the mod (marked "in mod" below, with the files
it became). `woof`, `hurt` and `death` stay Luna's own recordings, so the `woof` row is unused. The backups
are kept as alternatives.

To swap one in: trim it to a short mono `.ogg` (44.1 kHz Vorbis), drop it in `assets/lunamod/sounds/`, and
change that event's entry in `sounds.json` to `"lunamod:<file>"`. List several files to get random variants.

| Event | Top pick | Backup |
|---|---|---|
| `squeak` | [Squeaky Toy 7](https://freesound.org/people/qubodup/sounds/861825/) (qubodup, 0.2s, real dog toy, already denoised) — **in mod** (`squeak.ogg`) | [Squeaky Toy #3](https://freesound.org/people/Breviceps/sounds/483921/) (Breviceps) |
| `honk` | [Rubber chicken](https://freesound.org/people/mixmasterdylan/sounds/521706/) (mixmasterdylan, trim one squawk) — **in mod** (`honk1`–`honk4.ogg`) | [Rubber chicken squeak](https://freesound.org/people/deleted_user_2104797/sounds/330278/) (many takes) |
| `bowl_fill` | [Pouring Dog Food Into A Metal Bowl](https://freesound.org/people/21100375/sounds/593142/) (3.2s, exact match) — **in mod** (`bowl_fill.ogg`) | [dog food in metal bowl](https://freesound.org/people/getwecked/sounds/764656/) (getwecked) |
| `woof` (soft variant) | [WoofSmall](https://freesound.org/people/Wdomino/sounds/517133/) (Wdomino, medium shepherd/husky) — not used (Luna's own woof stays) | [WoofSmall2](https://freesound.org/people/Wdomino/sounds/517131/) (same dog) |
| `growl` | [Dog Growling Snarling Grumbling](https://freesound.org/people/qubodup/sounds/122183/) (qubodup, play growl, cut 1–2s pieces) — **in mod** (`growl1`–`growl4.ogg`) | [Medium Dog Growl](https://freesound.org/people/lukofinc/sounds/246227/) (lukofinc, tug-of-war) |
| `sneeze` | [sneezing the dog](https://freesound.org/people/blukotek/sounds/424949/) (blukotek) — **in mod** (`sneeze.ogg`) | [small dog sneezing](https://freesound.org/people/Dienamyte/sounds/548465/) (cute, small dog) |
| `snore` | [Snoring dog](https://freesound.org/people/alexdecastro/sounds/709430/) (alexdecastro, loops easily) — **in mod** (`snore1`–`snore2.ogg`) | [Dog is snoring](https://freesound.org/people/gurkboll/sounds/185876/) (gurkboll, labrador) |
| step jingle (new) | [collar rattle on gravel](https://freesound.org/people/kyles/sounds/637474/) (kyles, real walking rhythm) — **in mod** (`step1`–`step4.ogg`, event `step`) | [Dog Collar Jingling](https://freesound.org/people/AKFeniks/sounds/611827/) (AKFeniks) |
| `pant` | [Dog Panting Loop 2](https://freesound.org/people/qubodup/sounds/841349/) (qubodup, already a loop) — **in mod** (`pant.ogg`) | [Dog Panting](https://freesound.org/people/nataliabm09/sounds/533369/) (excited) |
| `whine` | [Dog Whine 5](https://freesound.org/people/esperri/sounds/118970/) (esperri, single whine) — **in mod** (`whine1`–`whine2.ogg`) | [small whine wants attention](https://freesound.org/people/kyles/sounds/455745/) (kyles) |
| `howl` | [Dog howling](https://freesound.org/people/simcotter/sounds/115357/) (simcotter, husky, needs trimming) — **in mod** (`howl1`–`howl2.ogg`) | [Beagle Howling](https://freesound.org/people/frontiersoundfx/sounds/456750/) (four clean howls) |
| `sniff` | [mid size dog sniffing the floor](https://freesound.org/people/chillaquil/sounds/849077/) (chillaquil) — **in mod** (`sniff1`–`sniff3.ogg`) | [Dog Sniff](https://freesound.org/people/binxa/sounds/595826/) (close-up) |
| `eat` | [Lab mix eating kibble](https://freesound.org/people/Rolly-SFX/sounds/856229/) (Rolly-SFX, steel bowl) — **in mod** (`eat1`–`eat4.ogg`) | [Dog Crunching Crackers](https://freesound.org/people/Bon_Vivant_Pictures/sounds/456366/) (short crunches) |
| `shake` | [Dog shake](https://freesound.org/people/jedg/sounds/505822/) (jedg, with collar rattle) — **in mod** (`shake.ogg`) | [Dog shaking himself dry](https://freesound.org/people/giddster/sounds/435368/) (giddster) |
| dig (new) | [Hole in the ground scratch](https://freesound.org/people/aabbccddee123/sounds/469216/) (dirt foley, no CC0 real-dog digging exists) — **in mod** (`dig.ogg`, event `dig`) | [Dethan digging](https://freesound.org/people/sirdethan/sounds/718988/) (real dog, **CC-BY 4.0**: credit "sirdethan"; background noise) |
| `poop` | [poop plop](https://freesound.org/people/Kiyoshiakira/sounds/436396/) (Kiyoshiakira, made for exactly this) — **in mod** (`poop.ogg`) | [Splat/Squish 4](https://freesound.org/people/mrickey13/sounds/515621/) (mrickey13) |
| `squish` | [Splat/Squish 4](https://freesound.org/people/mrickey13/sounds/515621/) (mrickey13, 0.5s) — **in mod** (`squish.ogg`) | [clay plops](https://freesound.org/people/Funky_Audio/sounds/696021/) (cut single plops) |

## Avoid

- **Sonniss GDC bundles**: their license forbids supplying the files "as sound effects", which a mod jar does.
- **Pixabay-only clips**: the Pixabay Content License forbids redistributing the file on its own. Most of
  Pixabay's dog sounds are re-uploads from Freesound anyway, so take them from Freesound.
- **Paid libraries (Artlist, Epidemic, …)**: licensed for use in videos, not for shipping the raw files.
- **CC-BY-NC**: mods are sometimes monetized.
