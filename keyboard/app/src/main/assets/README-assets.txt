Typestalgic Keyboard v2 - bundled sticker/GIF assets
=====================================================
Original vector-style art drawn with PIL (no copied assets, no emoji-font glyphs).
Palette: cream #F3EAD8, red #C0392B, dark #23201D (+ warm gold/skin derivatives).
Text: DejaVu Sans Mono Bold (monospace, typewriter feel).

STICKERS (assets/stickers/, PNG 512x512, transparent background)
-----------------------------------------------------------------
sticker_heart.png          - Red heart on cream scallop badge with sparkles
sticker_thumbs_up.png      - Thumbs-up hand with red typewriter "T" cuff
sticker_laughing_face.png  - Gold laughing face, tears of joy, scallop badge
sticker_fire.png           - Layered red/orange/gold flame on dark badge
sticker_star.png           - Smiling gold star on cream scallop badge
sticker_thank_you.png      - "THANK YOU!" monospace speech bubble (red/dark)
sticker_hello.png          - "HELLO!" monospace speech bubble
sticker_ok_key.png         - "OK!" on a round cream typewriter key cap
sticker_love_it.png        - Red heart over "LOVE IT" text, scallop badge
sticker_birthday_cake.png  - Two-layer cake with three lit candles
sticker_coffee.png         - Coffee cup with heart, steam and red saucer
sticker_bell.png           - Gold typewriter bell with red ring arcs

GIFS (assets/gifs/, GIF 320x320, 11-12 frames, infinite loop, cream background, each <300KB)
---------------------------------------------------------------------------------------------
gif_bouncing_heart.gif       - Heart bouncing with squash-and-stretch and shadow
gif_typing_dots.gif          - Speech bubble with three bouncing typing dots
gif_bell_ringing.gif         - Bell swinging with red ring arcs
gif_clack_key.gif            - Round "A" key cap pressing with "CLACK!" pop
gif_sparkle_star.gif         - Smiling star pulsing with orbiting sparkles
gif_thank_you_stamp.gif      - Red "THANK YOU" rubber stamp slamming onto paper
gif_typewriter_carriage.gif  - Typewriter typing, carriage sliding, keys lighting
gif_confetti.gif             - Falling confetti pieces over "YAY!" text

Wiring notes for parent
-----------------------
- Load sticker PNGs as-is for the sticker panel (transparent, square).
- Load GIFs with an animated drawable / ImageDecoder for the GIF panel;
  cream background is baked in (not transparent) to keep files small.
- Suggested panel order: as listed above.
