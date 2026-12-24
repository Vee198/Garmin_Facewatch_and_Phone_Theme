# make_widgets.py - pictures for the two widgets (BodyCat, BodyClock). Reuses the cats and fonts of make_art.py.
# Run make_art.py first, then this one. Edit the Thai text in BATTERY_SAY / CLOCK_SAY.
import os, shutil
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import make_art as A

ROOT = os.path.join(A.HERE, "..", "..")
THAI = os.path.join(A.HERE, "fonts", "Itim.ttf")

BATTERY_SAY = {"st_full": ("พร้อมลุย!", "7ED957"), "st_ok": ("ยังไหวอยู่", "FFC93C"), "st_low": ("เริ่มเบื่อโลก", "F0933A"), "st_empty": ("ไปนอนเถอะ ทาส", "F0506E"), "st_none": ("ยังไม่มีข้อมูล", "C9C2CC")}
CLOCK_SAY = {
 "ph_light":  ("ออกไปรับแดด",     "FFC93C"),
 "ph_wait":   ("รอแป๊บ อย่าเพิ่ง",   "C9C2CC"),
 "ph_coffee": ("แดกกาแฟได้!",      "7ED957"),
 "ph_last":   ("แก้วสุดท้ายแล้ว",    "F0933A"),
 "ph_stop":   ("พอแล้ว งดกาแฟ",    "F0506E"),
 "ph_wind":   ("วางมือถือ ผ่อนคลาย", "B79AE0"),
 "ph_sleep":  ("นอนได้แล้ว ทาส",    "6EA8F5"),
}
SMALL = {"lb_now": "คาเฟอีนในตัว", "lb_bed": "ตอนเข้านอน", "lb_tap": "แตะเพื่อจด"}

COL = dict(A.ICON, **{"c": "FFFFFF", "k": "5A3A28", "s": "C9C2CC", "n": "FFF3B8", "t": "D8CCD4"})
CUP = ["....s...s.....","...s...s......","....s...s.....","..............","############..","#kkkkkkkkkk#..","#cccccccccc###","#cccccccccc#.#","#cccccccccc#.#","#cccccccccc#.#","#cccccccccc###","#tcccccccct#..",".#tttttttt#...","..########...."]
SUN = ["......yy......","......yy......","..y........y..","...y.yyyy.y...","....yyyyyy....","...yyyyyyyy...","yy.yyyyyyyy.yy","yy.yyyyyyyy.yy","...yyyyyyyy...","....yyyyyy....","...y.yyyy.y...","..y........y..","......yy......","......yy......"]
MOON = [".....nnnn.....","...nnnn.......","..nnnn......w.",".nnnn.........",".nnnn....w....","nnnn..........","nnnn..........","nnnnn.........",".nnnnn.....n..",".nnnnnn..nnn..","..nnnnnnnnn...","...nnnnnnn....","....nnnnn.....",".............."]
def cross(rows):
    g = [list(r) for r in rows]
    for i in range(14):
        for d in (0, 1):
            if i+d < 14: g[i][i+d] = "r"
    return ["".join(r) for r in g]
def icon(rows, path, scale=4, bg=None):
    a = np.zeros((14, 14, 4), np.uint8)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r[:14]):
            if ch in COL: a[y, x] = A.rgb(COL[ch] if ch != "#" else "8A7480") + (255,)
    im = Image.fromarray(a, "RGBA").resize((14*scale, 14*scale), Image.NEAREST)
    if bg: b = Image.new("RGBA", (60, 60), A.rgb(bg)+(255,)); b.paste(im, (2, 2), im); im = b.convert("RGB")
    im.save(path)
def text(t, size, col, path):
    im, bb = A.text_mask(t, ImageFont.truetype(THAI, size)); m = im.crop(bb); c = A.rgb(col)
    out = Image.new("RGB", m.size); out.paste(c, (0, 0), m.point(lambda v: v//64*85)); out.save(path)     # on black
def label(t, size, col, path):
    im, bb = A.text_mask(t, ImageFont.truetype(THAI, size)); m = im.crop(bb).point(lambda v: 255 if v > 110 else 0)
    out = Image.new("RGBA", m.size, (0, 0, 0, 0)); out.paste(A.rgb(col) + (255,), (0, 0), m); out.save(path)     # see-through, for coloured buttons
def xml(d, names):
    open(os.path.join(d, "drawables.xml"), "w", newline="\n").write("<drawables>\n" + '    <bitmap id="LauncherIcon" filename="launcher_icon.png" dithering="none" />\n' +
        "".join('    <bitmap id="%s" filename="%s.png" dithering="none" />\n' % (n, n) for n in names) + "</drawables>\n")
def fonts(app):
    out = os.path.join(ROOT, app, "resources", "fonts")
    for f in ("big.fnt", "big.png", "small.fnt", "small.png"): shutil.copy(os.path.join(A.FOUT, f), os.path.join(out, f))
    open(os.path.join(out, "fonts.xml"), "w", newline="\n").write('<fonts>\n    <font id="Big" filename="big.fnt" antialias="false" />\n    <font id="Small" filename="small.fnt" antialias="false" />\n</fonts>\n')

d = os.path.join(ROOT, "BodyCat", "resources", "drawables")
cats = ["highlow_happy0", "highlow_happy1", "ferrero_idle0", "ferrero_idle1", "chiro_idle0", "chiro_idle1", "euro_sleep0", "euro_sleep1"]
for c in cats:                                       # a light edge makes dark outlines visible on black
    a = np.array(Image.open(os.path.join(A.OUT, c + ".png")).convert("RGBA").resize((A.W, A.H), Image.NEAREST)); on = a[..., 3] > 0
    rim = A.grow(on) & ~on; a[rim] = A.rgb("6A5A66") + (255,); a[~(on | rim)] = 0
    Image.fromarray(a, "RGBA").resize((A.W*4, A.H*4), Image.NEAREST).save(os.path.join(d, c + ".png"))
for k, (t, c) in BATTERY_SAY.items(): text(t, 30, c, os.path.join(d, k + ".png"))
shutil.copy(os.path.join(A.OUT, "launcher_icon.png"), d); xml(d, cats + list(BATTERY_SAY)); fonts("BodyCat")

d = os.path.join(ROOT, "BodyClock", "resources", "drawables")
for n, r in (("ic_cup", CUP), ("ic_nocup", cross(CUP)), ("ic_sun", SUN), ("ic_moon", MOON)): icon(r, os.path.join(d, n + ".png"))
for k, (t, c) in CLOCK_SAY.items(): text(t, 34, c, os.path.join(d, k + ".png"))
for k, t in SMALL.items(): text(t, 24, "C9C2CC", os.path.join(d, k + ".png"))
icon(CUP, os.path.join(d, "launcher_icon.png"), 4, "4A2F3A"); xml(d, ["ic_cup", "ic_nocup", "ic_sun", "ic_moon"] + list(CLOCK_SAY) + list(SMALL)); fonts("BodyClock")

# ------------------------------------------------------------------ SpendCat
CATS6 = {"food": ("ข้าว", "FFC93C"), "coffee": ("กาแฟ", "C98F5A"), "travel": ("เดินทาง", "6EA8F5"), "shop": ("ของใช้", "7ED957"), "cat": ("แมว", "F0933A"), "other": ("อื่นๆ", "C9C2CC")}
BOWL = ["....s..s......","...s..s...s...","....s..s.s....","..............",".wwwwwwwwwwww.","############..","#rrrrrrrrrr#..","#rrrrrrrrrr#..",".#rrrrrrrr#...",".#rrrrrrrr#...","..#rrrrrr#....","...######.....","...######.....",".............."]
CAR  = ["..............","....#######...","...#ll#lll#...","..#lll#llll#..",".############.","#bbbbbbbbbbbb#","#ybbbbbbbbbbr#","#bbbbbbbbbbbb#","##############","..###....###..",".#ss#...#ss#..",".#ss#...#ss#..","..##.....##...",".............."]
BAG  = ["....####......","...#....#.....","...#....#.....",".##########...",".#gggggggg#...",".#gyggggyg#...",".#gggggggg#...",".#gggggggg#...",".#ggyyyygg#...",".#gggggggg#...",".#gggggggg#...",".##########...","..............",".............."]
PAW  = ["....oo..oo....","....oo..oo....",".oo.oo..oo.oo.",".oo........oo.",".oo..oooo..oo.","....oooooo....","...oooooooo...","..oooooooooo..","..oooooooooo..","..ooo.oo.ooo..","...o......o...","..............","..............",".............."]
DOTS = ["..............","..............","..............","..............","..............",".sss.sss.sss..",".sss.sss.sss..",".sss.sss.sss..","..............","..............","..............","..............","..............",".............."]
d = os.path.join(ROOT, "SpendCat", "resources", "drawables")
for (k, (t, c)), r in zip(CATS6.items(), (BOWL, CUP, CAR, BAG, PAW, DOTS)):
    icon(r, os.path.join(d, "ic_%s.png" % k), 3); label(t, 24, c, os.path.join(d, "tx_%s.png" % k))
for k, (t, z, c) in {"tx_today": ("วันนี้ (บาท)", 24, "C9C2CC"), "tx_undo": ("ยกเลิกล่าสุด", 24, "F0506E"), "tx_save": ("บันทึก", 34, "FFFFFF"), "tx_saved": ("จดแล้วทาส!", 30, "7ED957")}.items(): text(t, z, c, os.path.join(d, k + ".png"))
icon(BAG, os.path.join(d, "launcher_icon.png"), 4, "23402E")
xml(d, ["ic_" + k for k in CATS6] + ["tx_" + k for k in CATS6] + ["tx_today", "tx_undo", "tx_save", "tx_saved"]); fonts("SpendCat")

# ------------------------------------------------------------------ BreatheCat: Euro's belly fills with air in 7 steps
d = os.path.join(ROOT, "BreatheCat", "resources", "drawables")
BH = 48
def zen(k):
    old = (A.H, A.yy, A.xx); A.H = BH; A.yy, A.xx = np.mgrid[0:BH, 0:A.W].astype(float); A.yy -= A.TOP
    pal = A.CATS["euro"]; a = A.Art(pal); g = k / 6.0
    A.tail(a, pal, [(31,40),(37,41),(41,38),(42,33)], "point")
    m = A.ell(A.C, 34.5-g*1.5, 11+g*6.5, 8.5+g*2.5) & (A.yy <= 43); a.part(m, pal[0], pal[1]); a.put(m & A.ell(A.C, 35.5-g*1.5, 6.5+g*6, 6.5+g*2), pal[3])
    a.put(m & (np.abs((A.yy-34.5) - (A.xx-A.C)*.6) < 1.9), "FF9EA8"); a.put(m & (np.abs((A.yy-32.2) - (A.xx-A.C)*.6) < .6), A.GOLD)
    a.part(A.ell(15-g*2, 42, 4, 2) & (A.yy <= 43), pal[2]); a.part(A.ell(30+g*2, 42, 4, 2) & (A.yy <= 43), pal[3])
    A.head(a, pal, dy=-round(g), eyes="shut", mouth="chew" if k < 4 else "cat")
    r = a.a.copy(); A.H, A.yy, A.xx = old
    on = r[..., 3] > 0; rim = np.zeros_like(on)
    rim[1:] |= on[:-1]; rim[:-1] |= on[1:]; rim[:, 1:] |= on[:, :-1]; rim[:, :-1] |= on[:, 1:]; rim &= ~on; r[rim] = A.rgb("6A5A66") + (255,)
    Image.fromarray(r, "RGBA").resize((A.W*4, BH*4), Image.NEAREST).save(os.path.join(d, "zen%d.png" % k))
for k in range(7): zen(k)
for k, (t, z, c) in {"tx_in": ("หายใจเข้า", 34, "7CCBF5"), "tx_out": ("หายใจออก", 34, "B79AE0"), "tx_start": ("แตะเพื่อเริ่ม", 34, "FFFFFF"), "tx_done": ("เก่งมาก ทาส", 34, "7ED957"), "tx_hint": ("หายใจไปพร้อมพุงรถถัง", 24, "C9C2CC")}.items(): text(t, z, c, os.path.join(d, k + ".png"))
b = Image.new("RGBA", (60, 60), A.rgb("2B2F55") + (255,)); z = Image.open(os.path.join(d, "zen6.png")).resize((58, 60), Image.NEAREST); b.paste(z, (1, 0), z); b.convert("RGB").save(os.path.join(d, "launcher_icon.png"))
xml(d, ["zen%d" % k for k in range(7)] + ["tx_in", "tx_out", "tx_start", "tx_done", "tx_hint"]); fonts("BreatheCat")
print("widgets art done")
