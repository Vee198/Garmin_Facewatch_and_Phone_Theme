# make_art.py - builds every picture of CatTheme from the CatFace watch art (tools/watch_art).
# Run:  python tools/make_art.py      Needs: pip install pillow numpy
# 1 art pixel = 8 phone pixels: room is 160 x 347 art px = 1280 x 2776 (Xiaomi 15T Pro screen is 1280 x 2772).
import os, json
import numpy as np
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__)); IN = os.path.join(HERE, "watch_art")
RES = os.path.join(HERE, "..", "app", "res", "drawable-nodpi"); ASSET = os.path.join(HERE, "..", "app", "assets")
rgb = lambda h: tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
W, H, FLOOR = 160, 347, 236
LINE = "3A2A33"
# ---------------------------------------------------------------- rooms
ROOMS = {  # wall, stripe, floor, floor line, sky top, sky low, frame, rug, rug edge, wood, wood dark
 "dawn":  ("FFE3D6","FFDCCD","E8B98F","D3A077","FFB7A0","FFE6B0","FFFFFF","F7A8B0","E58695","D9A06C","B57F50"),
 "day":   ("DDF1F7","D5ECF4","E9C79B","D6AF80","7CCBF5","CDEFFF","FFFFFF","8FD3B6","6DBB9A","D9A06C","B57F50"),
 "dusk":  ("F9D3B4","F6CBA9","C98F68","B27A56","F5774F","FFC46B","FFF1DE","B79AE0","9A7BC9","B87C50","935E3A"),
 "night": ("2B2F55","282C50","4A3D5C","3D314E","10142F","27306B","6E74A8","5A4E94","463C7A","6B5478","503F60"),
 "haunt": ("171430","151229","2A2140","211A34","0A0718","2A1550","4A3D78","3A2A6A","2B1F52","453560","32264A"),
}
def rect(d, x0, y0, x1, y1, c): d.rectangle([x0, y0, x1, y1], fill=rgb(c))
def box(d, x0, y0, x1, y1, c, ln=LINE): rect(d, x0, y0, x1, y1, ln); rect(d, x0+1, y0+1, x1-1, y1-1, c)
def room(k):
    wall, wl, fl, fline, s0, s1, fr, rug, re, wood, wood2 = ROOMS[k]; dark = k in ("night", "haunt")
    im = Image.new("RGB", (W, H), rgb(wall)); d = ImageDraw.Draw(im)
    for x in range(0, W, 16): rect(d, x, 0, x+7, FLOOR, wl)
    rect(d, 0, FLOOR, W, H, fl); rect(d, 0, FLOOR-4, W, FLOOR-1, fr if not dark else fline); rect(d, 0, FLOOR, W, FLOOR, fline)
    for i, y in enumerate(range(FLOOR+12, H, 12)):
        rect(d, 0, y, W, y, fline)
        for x in range((i*17) % 40, W, 40): rect(d, x, y-11, x, y, fline)
    # window (left, below the clock area)
    x0, y0, x1, y1 = 14, 118, 62, 172; mid = (y0+y1)//2
    rect(d, x0-3, y0-3, x1+3, y1+3, fr); rect(d, x0, y0, x1, y1, s1); rect(d, x0, y0, x1, mid-4, s0)
    for y in range(4):                                             # dithered sky
        for x in range(x0, x1+1):
            if (x+y) % 2 == 0: d.point((x, mid-4+y), fill=rgb(s0))
    if dark:
        d.ellipse([44, 124, 56, 136], fill=rgb("FFF3B8" if k == "night" else "E0506A")); d.ellipse([48, 122, 59, 133], fill=rgb(s0))
        for p in ((20,125),(28,131),(24,142),(35,126),(52,146),(33,151),(18,156),(43,160),(57,154)): d.point(p, fill=rgb("FFFFFF"))
    else:
        yS = {"dawn": 154, "day": 124, "dusk": 152}[k]; d.ellipse([42, yS, 54, yS+12], fill=rgb("FFF3B8" if k != "dusk" else "FFE08A"))
        for cx, cy in ((20,138),(33,130)): rect(d, cx, cy, cx+10, cy+2, "FFFFFF"); rect(d, cx+2, cy-2, cx+7, cy-1, "FFFFFF")
    rect(d, 37, y0, 39, y1, fr); rect(d, x0, mid, x1, mid+1, fr); rect(d, x0-6, y1+4, x1+6, y1+6, wood)
    # shelf (Highlow)
    rect(d, 94, 188, 156, 188, LINE); rect(d, 94, 189, 156, 192, wood); rect(d, 94, 193, 156, 193, wood2)
    for x in (100, 148): rect(d, x, 194, x+2, 200, wood2)
    # rug (Euro)
    d.ellipse([12, 279, 104, 305], fill=rgb(re)); d.ellipse([15, 281, 101, 303], fill=rgb(rug))
    # CEO cushion + name plate (Chiro)
    d.ellipse([99, 249, 157, 265], fill=rgb(LINE)); d.ellipse([100, 250, 156, 264], fill=rgb("C73A4E" if not dark else "7A2A4A"))
    # speaker (Ferrero): bigger version of the watch's amp
    box(d, 5, 224, 59, 252, "26242A"); rect(d, 7, 226, 57, 228, "FFC93C"); rect(d, 7, 230, 57, 230, "FFC93C")
    for x in (12, 18, 24, 30): rect(d, x, 226, x+1, 228, LINE)
    for y in range(232, 251):
        for x in range(7 + y % 2, 58, 2): d.point((x, y), fill=rgb("5A5660"))
    rect(d, 25, 239, 39, 243, "F1EEE6"); rect(d, 28, 241, 36, 241, "26242A")
    # air purifier
    box(d, 64, 218, 83, 251, "F4F4F6" if not dark else "9A9AB8"); rect(d, 66, 220, 81, 221, "B9BDC8" if not dark else "6E6E90"); rect(d, 72, 225, 75, 228, "7ED957" if k != "haunt" else "E0506A")
    for y in range(233, 250, 3): rect(d, 67, y, 80, y, "C9CCD6" if not dark else "7C7C9C")
    # food bowls
    for x in (118, 134): rect(d, x+1, 284, x+10, 284, LINE); box(d, x, 285, x+11, 290, "4FA8E8" if x == 118 else "F0506E"); rect(d, x+2, 284, x+9, 284, "C98F5A" if x == 118 else "A9DBFF")
    im.save(os.path.join(RES, "room_%s.png" % k))
# name plate is drawn over Chiro's feet
def plate():
    pat = ["###.###.###", "#...#...#.#", "#...##..#.#", "#...#...#.#", "###.###.###"]
    im = Image.new("RGBA", (19, 11), rgb(LINE)+(255,)); d = ImageDraw.Draw(im); d.rectangle([1, 1, 17, 9], fill=rgb("FFC93C"))
    for y, r in enumerate(pat):
        for x, c in enumerate(r):
            if c == "#": im.putpixel((4+x, 3+y), rgb(LINE)+(255,))
    im.save(os.path.join(RES, "plate.png"))
# ---------------------------------------------------------------- cats: one sheet, one line per picture
def cats():
    index, tiles = {}, []
    for f in sorted(os.listdir(IN)):
        n = f[:-4]; im = Image.open(os.path.join(IN, f)).convert("RGBA"); s = im.resize((im.width//4, im.height//4), Image.NEAREST)
        tiles.append((n, s))
    cols = 12; cw, ch = 46, 43; rows = -(-len(tiles)//cols); sheet = Image.new("RGBA", (cols*cw, rows*ch), (0,0,0,0)); out = []
    for i, (n, s) in enumerate(tiles):
        x, y = i % cols*cw, i//cols*ch; sheet.paste(s, (x, y)); out.append("%s %d %d %d %d" % (n, x, y, s.width, s.height))
    sheet.save(os.path.join(RES, "sheet.png")); open(os.path.join(ASSET, "sheet.txt"), "w").write("\n".join(out)+"\n")
for k in ROOMS: room(k)
plate(); cats()
