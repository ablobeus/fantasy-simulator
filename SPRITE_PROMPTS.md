# Sprite prompts for an image AI

The project already includes placeholder pixel art for everything below, so the game runs without new art. To improve the look, generate new pictures and **replace the files with the same names**. No code changes are needed.

If you only make some of the poses, the game falls back to the normal picture for the missing ones.

## Rules for every file

1. **Size:** final files are **48×48 px PNG with a transparent background**.
   - Terrain tiles fill the whole square (no transparency).
   - The UFO is 96×48 and the crater is 192×192.
2. **Generating:** image AIs make large pictures. Generate big, then shrink with *nearest neighbour* scaling to keep pixels sharp, and remove the background if it isn't transparent.
3. **Direction:** characters **face right**. The game flips them when they walk or attack to the left, and flips the Horde automatically.
4. **Same position:** keep the character in the same place and at the same size in all six poses, or the animation will jump.
5. **Style:** paste the style line below at the start of every prompt.
6. **Folder:** `src/main/resources/sprites/<folder>/<name>.png`.

**Style line:**
> 16-bit pixel art game sprite, side view, like classic SNES RPGs, clean dark outline, limited palette, centred, full body visible, single character, plain transparent background, no text, no ground shadow

## The six poses (for every character)

For each character, make six files: `<name>.png`, `<name>_walk1.png`, `<name>_walk2.png`, `<name>_attack.png`, `<name>_hurt.png` and `<name>_dead.png`. Add one of these phrases to the character prompt:

1. `<name>.png`: "standing idle, relaxed"
2. `<name>_walk1.png`: "walking, right leg stepping forward, left leg back, arms swinging"
3. `<name>_walk2.png`: "walking, left leg stepping forward, right leg back, arms swinging (the opposite step)"
4. `<name>_attack.png`:
   - warrior: "swinging the sword forward in a slash"
   - archer: "bow fully drawn with an arrow ready to shoot"
   - mage: "staff thrust forward casting a fireball, orange magic glow"
   - sorcerer: "both arms raised casting a meteor spell, purple sparks"
   - healer: "staff raised casting a healing spell, green glow"
5. `<name>_hurt.png`: "recoiling from a hit, leaning back, eyes squeezed shut, small red impact"
6. `<name>_dead.png`: "lying defeated on the ground, horizontal, greyed colours"

## Kingdom (folder `kingdom/`): humans, blue and silver

1. warrior: "a human knight in a blue tunic and silver helmet, steel sword and small blue round shield"
2. archer: "a human archer in a blue tunic and green hood, wooden longbow, quiver on the back"
3. mage: "a human fire mage in a long blue robe and purple pointed wizard hat, wooden staff with an orange fire orb"
4. sorcerer: "a human sorcerer in a dark hooded robe with blue trim, staff with a glowing purple crystal"
5. healer: "a human healer priest in a white robe with a green cross and blue trim, short staff with a green glow"

## Horde (folder `horde/`): green-skinned orcs, red and dark iron

Use the same five descriptions, with three swaps: "human" becomes **"green-skinned orc"**, "blue" becomes **"red"**, and "silver" becomes **"dark iron"**. File names stay the same.

## Terrain (folder `terrain/`): seamless squares, no transparency

Add **"seamless tileable square ground tile, viewed from directly above"** to the style line.

1. `plain.png`: "short green grass"
2. `forest.png`: "three small round tree tops on grass"
3. `mountain.png`: "grey rocky peak with snow"
4. `camp.png`: "packed brown dirt of a military camp"
5. `river.png` and `river_1.png`: "calm blue river water", with the wave lines shifted a little in the second file
6. `flooded_0.png`, `flooded_1.png`, `flooded_2.png`: "raging dark-blue flood water with white foam caps", with the waves moved in each frame so they animate
7. `cracked.png`: "brown earth split by deep black earthquake fissures"

## Effects (folder `effects/`): transparent background

1. `arrow.png`: "a single arrow pointing right"
2. `fireball.png`: "a round fireball, orange and yellow"
3. `meteor.png`: "a burning meteor rock falling diagonally with a fire trail"
4. `heal.png`: "a green glowing plus sign with sparkles"
5. `splash.png`: "a small splash of water droplets"
6. `soul.png`: "a small friendly white ghost"
7. `ufo.png` (96×48): "a silver flying saucer with a glass dome, a little green alien inside, coloured lights on the rim, green glow underneath"
8. `crater.png` (192×192): "top view of a deep round earthquake hole, rocky rim lit from the top, layers of earth going down into pure darkness, cracks spreading out"

## After replacing the files

Run `RUN-GUI-WINDOWS.bat` and check that:

1. Poses don't jump when they switch.
2. Kingdom and Horde are easy to tell apart.
3. Water tiles join without seams.
