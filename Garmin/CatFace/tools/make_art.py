# make_art.py - draws every picture used by CatFace (cats, rooms, toys, Thai speech bubbles, fonts).
# Run in Spyder or:  python tools/make_art.py      (needs: pip install pillow numpy)
# Edit the colours in CATS / the text in SAY, run it, then press F5 in VS Code.
import os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
OUT  = os.path.join(HERE, "..", "resources", "drawables")
FOUT = os.path.join(HERE, "..", "resources", "fonts")
S = 4                      # 1 art pixel = 4 watch pixels
W, H, TOP = 46, 43, 2      # cat canvas, in art pixels (TOP = head-room for the jump)
C = 22.5                   # centre column

def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))

# ------------------------------------------------------------------ coat colours
#            base      shade     stripe    light     eye      style
CATS = {
 "highlow": ("E99C45","CB7C2E","A2521C","F3BF7C","B0A24A","ginger"),   # solid ginger, russet muzzle, olive-gold eyes (from his photo)
 "chiro":   ("A9AEB6","858B95","30333A","DDE0E5","A9AA4E","silver"),   # silver tabby, bold black stripes, olive eyes (from his photo)
 "euro":    ("F3EADB","D6C8B5","32292A","FFFFFF","A3CDF0","point"),    # cream with a black mask, ice-blue eyes, one dark paw (from his photo)
 "ferrero": ("DDAF6C","BE8A4E","6B4F3A","F7E6C8","F2B32E","fluffy"),   # golden-brown Persian, amber eyes (from his photo)
}
LINE = "3A2A33"
MID = "85756B"             # Euro: grey-brown patches
BADGE = False              # True = Euro wears a staff badge on an orange strap

yy, xx = np.mgrid[0:H, 0:W].astype(float); yy -= TOP

def ell(cx, cy, rx, ry, p=2.0):
    return (np.abs((xx-cx)/rx)**p + np.abs((yy-cy)/ry)**p) <= 1
def poly(pts):
    im = Image.new("1", (W, H)); ImageDraw.Draw(im).polygon([(x, y+TOP) for x, y in pts], fill=1)
    return np.array(im)
def path(pts, r):
    m = np.zeros((H, W), bool)
    for (x0,y0),(x1,y1) in zip(pts, pts[1:]):
        n = int(max(abs(x1-x0), abs(y1-y0))*3)+1
        for i in range(n+1):
            t = i/n; m |= ell(x0+(x1-x0)*t, y0+(y1-y0)*t, r, r)
    return m
def grow(m):
    g = m.copy()
    g[1:] |= m[:-1]; g[:-1] |= m[1:]; g[:,1:] |= m[:,:-1]; g[:,:-1] |= m[:,1:]
    return g
def mir(x): return 2*C - x

class Art:
    def __init__(s, pal):
        s.a = np.zeros((H, W, 4), np.uint8); s.p = pal
    def put(s, m, c): s.a[m] = rgb(c) + (255,)
    def part(s, m, c, shade=None):
        s.put(grow(m), LINE); s.put(m, c)
        if shade:                                   # soft shadow on the lower-right rim
            up = np.zeros_like(m); up[:-2,:-1] = m[2:,1:]
            s.put(m & ~up, shade)
    def px(s, pts, c):
        for x, y in pts:
            x, y = int(x), int(y)+TOP
            if 0 <= x < W and 0 <= y < H: s.a[y, x] = rgb(c)+(255,)
    def both(s, pts, c):
        s.px(pts, c); s.px([(mir(x), y) for x, y in pts], c)

def tail(a, pal, pts, st):
    base, shade, dark, light, _, _ = pal
    m = path(pts, 3.4 if st == "fluffy" else 2.3)
    a.part(m, dark if st == "point" else base, None if st == "point" else shade)
    if st == "ginger":                              # faint rings
        for x, y in pts[1:]: a.put(m & ell(x, y, 3.2, 1.0), shade)
    if st == "silver":                              # wide black rings and a black tip
        for x, y in pts[1:-1]: a.put(m & ell(x, y, 3.4, 1.5), dark)
        a.put(m & ell(pts[-1][0], pts[-1][1]-.5, 3.4, 2.2), dark)
    if st == "fluffy":                              # smoky dark tail tip
        for x, y in pts[-2:]: a.put(m & ell(x, y, 3.6, 3.0), dark)
    if st == "tabby":
        n = len(pts)
        for i in range(1, n):
            x, y = pts[i]; a.put(m & ell(x, y, 3.2, 1.0), dark)

GOLD, RED = "F2B32E", "D8344A"
def outfit_head(a, st, c, dy, dx):
    """Ferrero's crown, Highlow's fight plaster."""
    if st == "fluffy":
        x0 = c-4.5
        for x, y in [(0,2),(4,1),(5,1),(9,2)]: a.px([(x0+x, y+dy)], GOLD)
        for y, row in enumerate(["#G##GG##G#","#GG#GG#GG#","#GGGGGGGG#","#GRGWWGRG#","##########"]):
            for x, ch in enumerate(row):
                if ch != "." and not (y < 2 and ch == "#" and x not in (0, 9)): a.px([(x0+x, y+3+dy)], {"#": LINE, "G": GOLD, "R": "F0788C", "W": "FFFFFF"}[ch])
    if st == "ginger":
        a.px([(c+x, y+dy) for x, y in ((7.5,21),(8.5,21),(8.5,22),(9.5,22),(9.5,23),(10.5,23),(10.5,24),(11.5,24),(7.5,22),(8.5,23),(9.5,24))], "FBE3C4")
        a.px([(c+8.5,22+dy),(c+10.5,24+dy)], "CB7C2E")
def outfit_body(a, st, dy):
    """Euro's beauty-queen sash, Chiro's CEO shirt collar and tie."""
    if st == "point":
        m = path([(15,28.5+dy),(30,37.5+dy)], 2.1) & (a.a[..., 3] > 0) & (yy < 39) & ell(C, 32+dy, 10, 9)
        a.put(m, "FF9EA8"); a.put(m & ((yy-dy-28.5) - (xx-15)*.6 < -1.4), GOLD)
        a.px([(20,31+dy),(23,33+dy),(26,35+dy)], "FFFFFF")
    if st == "silver":
        a.px([(18,28+dy),(19,28+dy),(20,29+dy),(21,29+dy),(27,28+dy),(26,28+dy),(25,29+dy),(24,29+dy),(19,29+dy),(26,29+dy),(20,30+dy),(25,30+dy)], "FFFFFF")
        a.px([(x, 29+dy) for x in (22,23)] + [(x, 30+dy) for x in (21,22,23,24)] + [(x, y+dy) for y in (31,32) for x in (22,23)] + [(x, y+dy) for y in (33,34,35) for x in (21,22,23,24)] + [(22,36+dy),(23,36+dy)], RED)
        a.px([(22,31+dy),(23,31+dy)], LINE)

def head(a, pal, dy=0, eyes="open", mouth="cat", ears="up", look=0, dx=0):
    base, shade, dark, light, eye, st = pal
    cy = 16.5+dy; c = C+dx
    def M(x): return 2*c-x
    # ears
    ec = dark if st == "point" else base
    for f in (lambda x: x, M):
        if ears == "up": o = [(8.5+dx,13+dy),(9+dx,2+dy),(12+dx,2+dy),(20+dx,8+dy)]; i = [(11+dx,9+dy),(11+dx,5+dy),(15+dx,8+dy)]
        else:            o = [(8+dx,15+dy),(3+dx,8+dy),(5+dx,6+dy),(19+dx,8+dy)];     i = [(9+dx,12+dy),(6+dx,9+dy),(13+dx,9+dy)]
        if st == "ginger" and ears == "up" and dx == 0:   # (no room for them in the sleep pose) big ears, tips pointing outwards
            o = [(7.5+dx,14+dy),(5+dx,2+dy),(7+dx,1+dy),(19+dx,8+dy)]; i = [(10+dx,11+dy),(8+dx,5+dy),(15+dx,8+dy)]
        def E(q):                                  # draw the left ear, flip it for the right one
            q = poly([(x-dx, y) for x, y in q])
            q = np.roll(q if f(0) == 0 else q[:, ::-1], dx, axis=1)
            if dx < 0: q[:, dx:] = False           # do not let the ear wrap round to the other side
            return q
        a.part(E(o), ec)
        a.put(E(i), {"point": MID, "ginger": "FBE3C4"}.get(st, "F7A8B0"))
    # skull
    m = ell(c, cy, 15.4 if st == "fluffy" else 14.6, 11.2, 2.5)
    if st == "fluffy":
        for f in (lambda x: x, M):
            for (px, py) in ((6.6,18),(6.2,21.5),(8.2,25)):
                m |= poly([(f(px+dx+4), py+dy-2.5), (f(px+dx-1.6), py+dy+1.8), (f(px+dx+5), py+dy+2)])
    a.part(m, base, shade)
    # markings
    if st == "tabby":
        for x in (C-.5, C+.5): a.px([(x+dx, y+dy) for y in range(6, 11)], dark)
        for x in (18, 27): a.px([(x+dx, y+dy) for y in range(7, 10)], dark); 
        for k in (0, 1):
            for y in (17, 21): 
                pts = [(8+j+dx, y+dy) for j in range(3)]
                a.px(pts if k == 0 else [(M(x), y_) for x, y_ in pts], dark)
        a.put(m & ell(c, 23+dy, 7, 4.6), light)
    elif st == "ginger":
        a.put(m & ell(c, 23.5+dy, 6.6, 3.8), shade); a.put(m & ell(c, 19+dy, 2.6, 4), shade)       # russet nose bridge and muzzle
        for f in (lambda x: x, M):
            a.px([(f(x+dx), y+dy) for x, y in ((18,6),(18,7),(19,8),(19,9),(17,11),(18,12),(9,17),(10,18))], dark)
    elif st == "silver":
        a.put(m & ell(c, 23+dy, 6.4, 4.2), light)
        a.px([(c+x, y+dy) for x in (-.5,.5) for y in range(6,14)] + [(c+x, y+dy) for x in (-2.5,2.5) for y in range(6,12)]
             + [(c+x, y+dy) for x in (-4.5,4.5) for y in range(7,11)] + [(c+x, y+dy) for x in (-6.5,6.5) for y in (8,9)], dark)
        for f in (lambda x: x, M):
            a.px([(f(x+dx), y+dy) for x, y in ((8,15),(9,16),(10,16),(11,17),(8,19),(9,20),(10,20),(8,22),(9,23))], dark)
    elif st == "point":
        a.put(m & (ell(c, 19.5+dy, 12.2, 7.2) | ell(c, 9.5+dy, 4.6, 4)), MID)
        a.put(m & (ell(c, 22+dy, 7.8, 5.2) | ell(c, 14.5+dy, 2.2, 6)), dark)
        a.px([(c+x, y+dy) for x, y in ((-5.5,24),(-4.5,21),(5.5,24),(4.5,21))], MID)
    else:
        a.put(m & ell(c, 23+dy, 7, 4), light)
        a.put(m & ell(c, 7+dy, 4.2, 3.2), shade)                                          # dark smudge on the forehead
        a.px([(c+x, y+dy) for x in (-1.5,-.5,.5,1.5) for y in (6,7,8)] + [(c+x, y+dy) for x in (-.5,.5) for y in (9,10,11)] + [(c+x, y+dy) for x in (-3.5,3.5) for y in (8,9,10)], dark)
        for f in (lambda x: x, M): a.px([(f(x+dx), y+dy) for x, y in ((8,17),(9,17),(10,18),(8,20),(9,20))], shade)
    # eyes
    ink = "2A1E26"
    for f, sgn in ((lambda x: x, 1), (M, -1)):
        X = lambda x: f(x+dx)
        def P(pts, col): a.px([(X(x), y+dy) for x, y in pts], col)
        if eyes in ("open", "sad", "wide", "angry", "glow"):
            top = 14 if eyes != "wide" else 13
            ring = [(x, y) for y in range(top-1, 21) for x in range(12, 18) if not (x in (12, 17) and y in (top-1, 20))]
            P(ring, ink); 
            P([(x, y) for y in range(top, 20) for x in range(13, 17)], eye)
            pup = [(14, y) for y in range(top, 20)] + [(15, y) for y in range(top, 20)]
            if eyes == "wide": pup += [(13, y) for y in range(top+1, 19)] + [(16, y) for y in range(top+1, 19)]
            if st == "ginger" and eyes == "open": pup = [(15, y) for y in range(top, 20)]     # slit pupils: the boss stare
            if look: pup = [(x+look*sgn, y) for x, y in pup if 13 <= x+look*sgn <= 16]
            P(pup, ink)
            if eyes == "glow": P([(x, y) for x in range(13,17) for y in range(top,20)], RED); P([(14,y) for y in range(15,19)] + [(15,y) for y in range(15,19)], "FFFFFF")
            g = 13 if sgn == 1 else 15
            P([(g, top), (g+1, top), (g, top+1), (g+1, top+1)], "FFFFFF"); P([(g+2 if sgn==1 else g-1, 18)], "FFFFFF")
            if st == "silver" and eyes == "open":          # sleepy, unimpressed eyelids
                P([(x, y) for x in range(12,18) for y in (13,14)], base)
                P([(x, 15) for x in range(11,18)] + [(11,16)], ink)
                P([(g, 16), (g+1, 16)], "FFFFFF")
            if st == "fluffy" and eyes == "open":          # his famous grumpy brow
                P([(x, y) for x, y in ((14,13),(15,13),(16,13),(17,13),(16,14),(17,14))], base)
                P([(11,12),(12,13),(13,13),(14,14),(15,14),(16,15),(17,15)], ink)
            if eyes == "angry":
                P([(x, y) for x, y in ((14,13),(15,13),(16,13),(17,13),(16,14),(17,14))], base if st != "point" else MID)
                P([(11,12),(12,13),(13,13),(14,14),(15,14),(16,15),(17,15)], ink)
            if eyes == "sad":
                P([(11,14),(12,13),(13,13),(12,12),(13,12),(14,12),(12,14)], base if st != "point" else MID)
                P([(11,14),(12,13),(13,13),(14,12),(15,12),(16,11)], ink)
        elif eyes == "shut":  P([(12,17),(13,18),(14,18),(15,18),(16,18),(17,17)], ink)
        elif eyes == "joy":   P([(12,18),(13,17),(14,16),(15,16),(16,17),(17,18),(13,18),(14,17),(15,17),(16,18)], ink)
        P([(10,22),(11,22),(10,23),(11,23),(9,22),(12,23)], "FF9EA8")                     # blush
    # nose + mouth
    ml = ink if st != "point" else shade
    a.px([(c-1.5,21+dy),(c-.5,21+dy),(c+.5,21+dy),(c+1.5,21+dy),(c-.5,22+dy),(c+.5,22+dy)], {"silver": "B9604C", "ginger": "F2B5AE", "point": MID}.get(st, "F0788C"))
    if mouth == "cat":   a.px([(c-.5,23+dy),(c+.5,23+dy),(c-1.5,24+dy),(c+1.5,24+dy),(c-2.5,24+dy),(c+2.5,24+dy),(c-3.5,23+dy),(c+3.5,23+dy)], ml)
    if mouth == "open":
        a.px([(c+x,23+dy) for x in (-3.5,-2.5,-1.5,-.5,.5,1.5,2.5,3.5)], ml)
        a.px([(c+x,y+dy) for x in (-2.5,2.5) for y in (24,25)], ml)
        a.px([(c+x,y+dy) for x in (-1.5,-.5,.5,1.5) for y in (24,25)], "E0526B"); a.px([(c+x,26+dy) for x in (-1.5,-.5,.5,1.5)], ml)
    if mouth in ("yell", "yell2"):
        h = 26 if mouth == "yell" else 28
        a.px([(c+x, y+dy) for x in (-4.5,-3.5,-2.5,-1.5,-.5,.5,1.5,2.5,3.5,4.5) for y in range(23, h+2)], ml)
        a.px([(c+x, y+dy) for x in (-3.5,-2.5,-1.5,-.5,.5,1.5,2.5,3.5) for y in range(24, h+1)], RED)
        a.px([(c-2.5,24+dy),(c+2.5,24+dy)], "FFFFFF")
    if mouth == "sad":   a.px([(c-.5,24+dy),(c+.5,24+dy),(c-1.5,24+dy),(c+1.5,24+dy),(c-2.5,25+dy),(c+2.5,25+dy)], ml)
    if mouth == "chew":  a.px([(c+x,24+dy) for x in (-1.5,-.5,.5,1.5)], ml)
    # whiskers
    for f in (lambda x: x, M):
        a.px([(f(x+dx), y+dy) for x, y in ((4,19),(5,19),(6,19),(3,18),(4,23),(5,23),(6,22),(3,24))], LINE)
    outfit_head(a, st, c, dy, dx)

def body(a, pal, dy=0):
    base, shade, dark, light, _, st = pal
    m = ell(C, 32+dy, 11.5 if st == "fluffy" else 10, 9) & (yy <= 39)
    a.part(m, base, shade)
    a.put(m & ell(C, 33.5+dy, 5.2, 6.5), light)
    if st == "tabby":
        for y in (30, 33, 36): a.both([(13, y+dy), (14, y+dy), (15, y+dy)], dark)
    if st == "point":
        a.put(m & (ell(12.5, 33+dy, 3.4, 3.2) | ell(33, 31+dy, 3, 2.6) | ell(31.5, 37+dy, 2.6, 1.6)), MID)
        if BADGE:
            a.both([(16,28+dy),(17,29+dy),(18,29+dy),(18,30+dy),(19,30+dy),(20,31+dy),(21,31+dy),(22,31+dy)], "D9722E")
            a.px([(x, y+dy) for x in range(20,26) for y in range(32,37)], "D9722E"); a.px([(x, y+dy) for x in range(21,25) for y in range(33,36)], light)
            a.px([(22,33+dy),(23,33+dy),(22,34+dy),(23,34+dy),(21,35+dy),(22,35+dy),(23,35+dy),(24,35+dy)], MID)     # tiny portrait on the card
    if st == "ginger":
        for y in (30, 33, 36): a.both([(13, y+dy), (14, y+dy), (15, y+dy)], shade)
    if st == "silver":
        for y in (29, 32, 35): a.put(m & (np.abs(xx-C) > 5) & (np.abs(yy-dy-y-.08*(np.abs(xx-C)-5)**2) < 1), dark)
        a.both([(17,29+dy),(18,30+dy),(19,30+dy),(20,31+dy),(21,31+dy),(22,31+dy)], dark)      # necklace stripe
    if st == "fluffy":
        a.both([(17,30+dy),(18,31+dy),(19,30+dy),(20,31+dy),(21,30+dy)], shade)
        a.both([(12,31+dy),(13,32+dy),(12,34+dy),(13,35+dy),(14,36+dy)], dark)
    outfit_body(a, st, dy)

def paws(a, pal, l=(18, 38), r=(27, 38), up=()):
    base, shade, dark, light, _, st = pal
    for i, (x, y) in enumerate((l, r)):
        col = dark if st == "point" and i == 0 else light        # Euro: left paw dark, right paw white
        if i in up:
            a.part(path([(x, y), (x + (3 if i == 0 else -3), y+7)], 2.6), base if st != "point" or i else dark); a.put(ell(x, y, 2.6, 2.4), col)
        else:
            a.part(ell(x, y, 3.6, 2.2) & (yy <= 39), col); a.px([(x-1, y+1), (x+1, y+1)], LINE)

TA = [(31,36),(36,35),(39,31),(40,27),(38.5,23)]
TB = [(31,36),(36,36),(40,33),(42,29),(42.5,24.5)]

def pose(pal, name, fr):
    a = Art(pal); st = pal[5]
    if name == "idle":
        tail(a, pal, TB if fr == 1 else TA, st); body(a, pal); paws(a, pal)
        head(a, pal, eyes="shut" if fr == 2 else "open")
    elif name == "happy":
        d = -fr*2
        tail(a, pal, [(x, y) for x, y in (TB if fr else TA)], st); body(a, pal, 0); 
        head(a, pal, dy=d, eyes="joy", mouth="open"); paws(a, pal, l=(9, 25+d), r=(36, 25+d), up=(0, 1))
        a.part(ell(18, 38, 3.4, 2.2) & (yy <= 39), pal[2] if st == "point" else pal[3]); a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
    elif name == "sad":
        tail(a, pal, [(31,37),(36,37),(41,37)], st); body(a, pal); paws(a, pal)
        head(a, pal, dy=2, eyes="sad", mouth="sad", ears="down")
        t = 23 + fr*3
        for x in (11, 34): a.px([(x, t), (x, t+1), (x-1, t+1), (x+1, t+1), (x, t+2), (x-1, t+2), (x+1, t+2)], "6EC3F5")
    elif name == "eat":
        tail(a, pal, TB if fr else TA, st); body(a, pal)
        head(a, pal, dy=8+fr, eyes="joy", mouth="chew" if fr else "cat")
        b = poly([(10,36),(35,36),(32,40),(13,40)]); a.part(b, "5B9BE0", "3F78BD")
        a.put(ell(C, 35, 10, 2.2) & (yy <= 35), "9A5B34"); a.px([(15,34),(18,35),(22,34),(26,35),(29,34),(20,34)], "D08A52")
        a.px([(21,38),(22,38),(23,38),(24,38),(20,37),(20,39),(25,37)], "FFFFFF")
    elif name == "play":
        tail(a, pal, TB if fr else TA, st); body(a, pal); 
        head(a, pal, eyes="wide", mouth="open" if fr else "cat", look=1)
        paws(a, pal, l=(18, 38), r=(37, 24 if fr else 28), up=(1,))
        a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
    elif name == "sleep":
        base, shade, dark, light, _, _ = pal
        g = fr
        m = ell(25.5, 31-g*.5, 17.5, 8.6+g*.5, 2.3) & (yy <= 39); a.part(m, base, shade)
        if st == "tabby":
            for x in (27, 31, 35): a.px([(x, y) for y in range(24-g, 29)] , dark)
        if st == "point":
            a.put(m & (ell(30, 25-g, 3.6, 2.4) | ell(37, 28, 3, 3) | ell(28, 31, 2.4, 2)), MID)
        if st == "ginger":
            for x in (27, 31, 35): a.px([(x, y) for y in range(24-g, 29)], shade)
        if st == "silver":
            for x in (26, 30, 34, 38): a.put(m & (np.abs(xx-x-.25*(yy-24)) < 1.1) & (yy < 33), dark)
            a.put(m & (yy < 24-g+1), dark)
        if st == "fluffy": 
            a.px([(28,26),(29,27),(30,28),(33,26),(34,27),(35,28),(37,28),(38,29),(31,31),(32,32)], dark); a.px([(27,28),(28,29),(32,29),(33,30),(36,31),(37,32)], shade)
        b = Art(pal); head(b, pal, dy=11, dx=-7, eyes="shut", mouth="chew")
        on = b.a[..., 3] > 0; on &= (yy <= 39); a.a[on] = b.a[on]
        tail(a, pal, [(41,34),(37,37.2),(31,37.6),(25,37.2)], st)
    elif name == "claw":                                    # sharpening claws on the board (drawn by the watch face)
        tail(a, pal, [(14,36),(9,35),(6,31),(5,27)], st); body(a, pal); a.part(ell(18, 38, 3.4, 2.2) & (yy <= 39), pal[2] if st == "point" else pal[3]); a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
        head(a, pal, eyes="wide" if fr else "joy", mouth="open", look=0, dx=-3)
        for (x, y) in (((41, 20), (40, 29)) if fr else ((41, 27), (40, 22))):
            a.part(path([(30, 32), (x, y)], 2.3), pal[0]); a.part(ell(x, y, 3, 2.4), pal[3]); a.px([(x+2, y-1), (x+2, y+1)], LINE)
    elif name == "spook":                                   # Ferrero's other name: the possessed one
        tail(a, pal, TB if fr else TA, st); body(a, pal, -fr); head(a, pal, dy=-fr, eyes="glow", mouth="yell")
        paws(a, pal, l=(8, 24-fr), r=(37, 24-fr), up=(0, 1))
        on = a.a[..., 3] > 0
        wave = (yy > 35 + (np.floor((xx + fr*3) / 3) % 2) * 2); a.a[wave & on] = 0
        on = a.a[..., 3] > 0; g1 = grow(on) & ~on; a.a[g1] = rgb("8A6BE0")+(255,)
    elif name == "belly":                                   # Euro: flopped flat, belly out (drawn standing, then turned 90 degrees)
        tail(a, pal, [(30,37),(34,38),(37,35),(37,31)], st)
        a.part(ell(14.5, 38-fr, 3.6, 2.6) & (yy <= 39), pal[2]); a.part(ell(30.5, 37+fr, 3.6, 2.6) & (yy <= 39), pal[3])
        m = ell(C, 31.5, 11.5+fr*.5, 9) & (yy <= 39); a.part(m, pal[0], pal[1]); a.put(m & ell(C, 33, 7.5, 6.5), pal[3]); a.put(m & (ell(12.5, 30, 3, 3) | ell(33, 34, 2.6, 3)), MID)
        outfit_body(a, st, 0)
        a.part(ell(14 if fr else 15.5, 31, 3, 2.6), pal[2]); a.part(ell(29.5 if fr else 31, 31, 3, 2.6), pal[3])
        head(a, pal, eyes="joy", mouth="open")
        r = np.rot90(a.a[TOP-1:], 1).copy(); a.a[:] = 0; h = min(H, r.shape[0]); a.a[:h, 2:2+r.shape[1]] = r[:h]
    elif name == "queen":                                   # Euro: the pageant wave
        tail(a, pal, TB if fr else TA, st); body(a, pal); head(a, pal, eyes="joy" if fr else "open", mouth="open")
        paws(a, pal, l=(18, 38), r=(42 if fr else 38, 20 if fr else 23), up=(1,)); a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
        for x, y in (((3,6),(42,9)) if fr else ((5,11),(41,4))): a.px([(x,y-1),(x,y),(x,y+1),(x-1,y),(x+1,y)], GOLD)
    elif name == "butt":                                    # Highlow: headbutt
        tail(a, pal, TB if fr else TA, st); body(a, pal); paws(a, pal)
        if fr == 0: head(a, pal, dy=3, eyes="angry", mouth="cat")
        else:
            h = Art(pal); head(h, pal, dy=0, eyes="shut", mouth="chew"); im = Image.fromarray(h.a[3:32, 5:41], "RGBA").resize((46, 37), Image.NEAREST); b = np.array(im)
            on = b[..., 3] > 0; a.a[5:42][on] = b[on]
    elif name == "slap":                                    # Highlow: one-paw knock-out
        tail(a, pal, TB if fr else TA, st); body(a, pal); a.part(ell(18, 38, 3.4, 2.2) & (yy <= 39), pal[3]); a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
        head(a, pal, eyes="angry", mouth="open" if fr else "cat")
        if fr == 0: paws(a, pal, l=(18, 38), r=(39, 15), up=(1,)); a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
        else:
            a.part(path([(32, 33), (18, 27)], 3), pal[0]); a.part(ell(14, 26, 5, 4.2), pal[3]); a.px([(11,24),(11,26),(11,28)], LINE)
            a.px([(30,17),(33,18),(36,20),(38,22),(40,25),(31,13),(35,14),(39,17),(42,20)], "FFFFFF")
    elif name == "rant":                                    # Chiro: emergency meeting
        tail(a, pal, TB if fr else TA, st); body(a, pal); paws(a, pal, l=(18, 38), r=(38, 23 if fr else 28), up=(1,)); a.part(ell(27, 38, 3.4, 2.2) & (yy <= 39), pal[3])
        head(a, pal, dy=-fr, eyes="angry", mouth="yell2" if fr else "yell"); outfit_body(a, st, 1)
        k = fr*2; a.px([(2+k//2,9),(1,10),(3,14),(2,14),(1,14),(43-k//2,9),(44,10),(42,14),(43,14),(44,14),(4,5),(3,4),(41,5),(42,4)], RED)
    elif name == "groom":                                   # Chiro: scratching an itch
        tail(a, pal, [(14,37),(9,37),(5,35),(3,31)], st); body(a, pal); a.part(ell(18, 38, 3.4, 2.2) & (yy <= 39), pal[3])
        head(a, pal, eyes="joy" if fr else "shut", mouth="cat", dx=-3)
        x, y = (37, 14) if fr else (38, 20)
        a.part(path([(29, 36), (36, 30), (x, y)], 2.6), pal[0]); a.put(path([(29, 36), (36, 30), (x, y)], 2.6) & (np.floor(yy/2) % 3 == 0), pal[2]); a.part(ell(x, y, 3, 2.6), pal[3])
        a.px([(42,10),(44,15),(41,6)] if fr else [(43,12),(42,17),(44,7)], pal[1])
    # feet line stays inside the canvas
    return a.a

def save(arr, name, scale=S, colors=15):
    im = Image.fromarray(arr, "RGBA").resize((arr.shape[1]*scale, arr.shape[0]*scale), Image.NEAREST)
    im.save(os.path.join(OUT, name + ".png")); return name

POSES = {"idle": 3, "happy": 2, "sad": 2, "eat": 2, "play": 2, "sleep": 2, "claw": 2}
SPECIAL = {"highlow": ("butt", "slap"), "chiro": ("rant", "groom"), "euro": ("belly", "queen"), "ferrero": ("perch", "spook")}

# ------------------------------------------------------------------ rooms (98x98 art px)
ROOMS = {   # wall, wall stripe, floor, floor line, sky top, sky bottom, frame, rug, rug edge
 "dawn":  ("FFE3D6","FFD8C8","E8B98F","D3A077","FFB7A0","FFE6B0","FFFFFF","F7A8B0","E58695"),
 "day":   ("DDF1F7","CFE8F1","E9C79B","D6AF80","7CCBF5","CDEFFF","FFFFFF","8FD3B6","6DBB9A"),
 "dusk":  ("F9D3B4","F4C6A4","C98F68","B27A56","F5774F","FFC46B","FFF1DE","B79AE0","9A7BC9"),
 "night": ("2B2F55","262A4C","4A3D5C","3D314E","10142F","27306B","6E74A8","5A4E94","463C7A"),
}
def room(k):
    wall, wl, fl, fline, s0, s1, fr, rug, re = ROOMS[k]
    n = 98; im = Image.new("RGB", (n, n), rgb(wall)); d = ImageDraw.Draw(im)
    for x in range(0, n, 8): d.rectangle([x, 0, x+3, 63], fill=rgb(wl))
    d.rectangle([0, 64, n, n], fill=rgb(fl)); d.rectangle([0, 63, n, 64], fill=rgb(fline))
    for y in range(71, n, 7): d.line([0, y, n, y], fill=rgb(fline))
    for i, y in enumerate(range(64, n, 7)):
        for x in range((i*11) % 23, n, 23): d.line([x, y, x, y+7], fill=rgb(fline))
    # window (left)
    x0, y0, x1, y1 = 8, 34, 26, 55
    d.rectangle([x0-2, y0-2, x1+2, y1+2], fill=rgb(fr)); d.rectangle([x0, y0, x1, y1], fill=rgb(s1)); d.rectangle([x0, y0, x1, y0+9], fill=rgb(s0))
    for x in range(x0, x1+1, 2): d.point((x, y0+10), fill=rgb(s0)); d.point((x+1 if x < x1 else x, y0+9), fill=rgb(s1))
    if k == "night":
        d.ellipse([18, 37, 23, 42], fill=rgb("FFF3B8")); d.ellipse([20, 36, 24, 40], fill=rgb(s0))
        for p in ((10,37),(14,41),(12,47),(21,49),(24,46),(15,52)): d.point(p, fill=rgb("FFFFFF"))
    else:
        yS = {"dawn": 48, "day": 37, "dusk": 47}[k]; d.ellipse([18, yS, 23, yS+5], fill=rgb("FFF3B8" if k != "dusk" else "FFE08A"))
        d.rectangle([10, 46, 15, 47], fill=rgb("FFFFFF")); d.rectangle([11, 45, 13, 45], fill=rgb("FFFFFF"))
    d.line([17, y0, 17, y1], fill=rgb(fr)); d.line([x0, 45, x1, 45], fill=rgb(fr)); d.rectangle([x0-3, y1+3, x1+3, y1+4], fill=rgb(fline))
    # scratching post (right)
    post, rope = ("C98F5A", "E3B98A") if k != "night" else ("6B5478", "85698F")
    d.rectangle([80, 44, 84, 66], fill=rgb(post))
    for y in range(45, 66, 2): d.line([80, y, 84, y], fill=rgb(rope))
    d.rectangle([75, 41, 89, 44], fill=rgb(re)); d.rectangle([75, 40, 89, 41], fill=rgb(rug)); d.rectangle([75, 66, 89, 68], fill=rgb(re))
    # rug
    d.ellipse([19, 67, 78, 81], fill=rgb(re)); d.ellipse([21, 68, 76, 79], fill=rgb(rug))
    im.resize((n*S, n*S), Image.NEAREST).crop((1, 1, 391, 391)).save(os.path.join(OUT, "room_%s.png" % k))

# ------------------------------------------------------------------ small sprites, drawn as text
ICON = {"#": "3A2A33", "w": "FFFFFF", "r": "F0506E", "p": "FFA9BC", "y": "FFC93C", "o": "F0933A", "b": "4FA8E8", "l": "A9DBFF", "g": "E0A92B", "m": "D9608A"}
SPR = {
 "ic_food":  (3, ["..........","...###...#","..#lbb#.##","##lbbbb#b#","#bb#bbbbb#","#bbbbbb#b#","##bbbb#.##","..####...#",".........."]),
 "ic_love":  (3, [".##...##..","#pr#.#rr#.","#prr#rrr#.","#rrrrrrr#.",".#rrrrr#..","..#rrr#...","...#r#....","....#.....",".........."]),
 "ic_bolt":  (3, ["....###...","...#yy#...","..#yy#....",".#yy###...",".#yyyy#...","..##yy#...","...#y#....","...##.....",".........."]),
 "heart":    (4, [".##.##.","#pr#rr#","#rrrrr#",".#rrr#.","..#r#..","...#..."]),
 "yarn":     (4, ["...####...",".##pmmp##.",".#pmmppm#.","#mmppmmpm#","#mppmmppm#","#ppmmppmm#","#pmmppmmp#",".#mppmmp#.",".##pmmp##.","...####..."]),
 "bam":      (4, ["....#....",".#.#y#.#.","#y##y##y#",".#yyyyy#.","##yywyy##","#yywwwyy#","##yywyy##",".#yyyyy#.","#y##y##y#",".#.#y#.#.","....#...."]),
 "ghost":    (4, [".wwww.","wwwwww","w#ww#w","wwwwww","wwwwww","w.ww.w"]),
 "zed":      (4, ["wwwww","...w.","..w..",".w...","wwwww"]),
 "collar":   (4, ["#################","#rrrrrrrrrrrrrrr#",".######yy#######.",".......#gy#......","........##......."]),
 "bow":      (4, ["##....##","#r#..#r#","#rr##rr#","#rrpprr#","#rr##rr#","#r#..#r#","##....##"]),
 "crown":    (4, ["#....#....#","y#..#y#..#y","#y##yyy##y#","#yyyyyyyyy#","#yryybyyry#","#ggggggggg#","###########"]),
}
def props():
    im = Image.new("RGBA", (34, 15), rgb(LINE)+(255,)); d = ImageDraw.Draw(im)            # vintage guitar-amp speaker
    d.rectangle([1, 1, 32, 13], fill=rgb("26242A")); d.rectangle([2, 2, 31, 3], fill=rgb(GOLD)); d.line([2, 5, 31, 5], fill=rgb(GOLD))
    for x in (5, 9, 13, 17): d.rectangle([x, 2, x+1, 3], fill=rgb(LINE))
    for y in range(6, 13):
        for x in range(3 + y % 2, 31, 2): d.point((x, y), fill=rgb("5A5660"))
    d.rectangle([11, 8, 22, 10], fill=rgb("F1EEE6")); d.line([13, 9, 20, 9], fill=rgb("26242A")); im.resize((136, 60), 0).save(os.path.join(OUT, "speaker.png"))
    im = Image.new("RGBA", (12, 20), (0,0,0,0)); d = ImageDraw.Draw(im)                    # air purifier
    d.rectangle([1, 0, 10, 19], fill=rgb(LINE)+(255,)); d.rectangle([0, 1, 11, 18], fill=rgb(LINE)+(255,)); d.rectangle([1, 1, 10, 18], fill=rgb("F4F4F6")); d.rectangle([2, 2, 9, 3], fill=rgb("B9BDC8"))
    d.rectangle([5, 5, 6, 6], fill=rgb("7ED957"))
    for y in range(9, 18, 2): d.line([2, y, 9, y], fill=rgb("C9CCD6"))
    im.resize((48, 80), 0).save(os.path.join(OUT, "purifier.png"))
    im = Image.new("RGBA", (11, 34), rgb(LINE)+(255,)); d = ImageDraw.Draw(im); d.rectangle([1, 1, 9, 32], fill=rgb("D8B27E"))      # scratching board
    for y in range(2, 32, 2): d.line([1, y, 9, y], fill=rgb("BC9058"))
    for x, y in ((3,8),(6,9),(4,14),(7,15),(5,20)): d.line([x, y, x, y+3], fill=rgb("8A6238"))
    im.resize((44, 136), 0).save(os.path.join(OUT, "board.png"))
def sprites():
    for n, (sc, rows) in SPR.items():
        w = max(map(len, rows)); a = np.zeros((len(rows), w, 4), np.uint8)
        for y, r in enumerate(rows):
            for x, ch in enumerate(r):
                if ch in ICON: a[y, x] = rgb(ICON[ch]) + (255,)
        save(a, n, sc)

# ------------------------------------------------------------------ Thai bubbles (edit the text here!)
SAY = {
 "hungry1": "หิวแล้ว ทาส!",     "hungry2": "ชามว่างนะ...",
 "eat":     "ง่ำๆ อร่อย",       "love1":   "รักทาสนะ",
 "love2":   "ลูบอีกสิ",         "miss":    "คิดถึงนะ",
 "sleep1":  "Zzz...",           "sleep2":  "นอนได้แล้ว ทาส",
 "play":    "มาเล่นกัน!",        "idle1":   "มองอะไร",
 "idle2":   "ไปหาเงินมาซื้อขนม",  "idle3":   "เมี้ยว~",
 "calm":    "หายใจลึกๆ นะ",      "tired":   "ทาสพักก่อนนะ",
 "goal":    "เดินครบแล้ว เก่ง!",   "level":   "เลเวลอัป!",
 "charge":  "ชาร์จนาฬิกาด้วย",
 "claw":    "ลับเล็บก่อนนะ",
 "perch":   "ลำโพงนี้ของฉัน",       "spook":   "ผีสิงมาแล้ว~",
 "belly":   "พุงนี้ห้ามจับ",         "queen":   "มงลงแล้วค่ะ!",
 "butt":    "โหม่ง! โป๊ก!",         "slap":    "ตบทีเดียวหลับ",
 "rant1":   "ประชุมด่วน เดี๋ยวนี้!",   "rant2":   "งานเสร็จยัง ทาส!",
 "rant3":   "ใครทำชามว่าง!",       "groom":   "คัน ขอเกาแป๊บ",
}
NAMES = {"highlow": "เปี๊ยก", "chiro": "ชิโร่", "euro": "รถถัง", "ferrero": "เฟอเรโร่"}

def text_mask(t, font):
    im = Image.new("L", (600, 90)); ImageDraw.Draw(im).text((20, 20), t, font=font, fill=255)
    return im, im.getbbox()
def bubbles():
    f = ImageFont.truetype(os.path.join(HERE, "fonts", "Itim.ttf"), 28)
    for k, t in SAY.items():
        im, bb = text_mask(t, f)
        tw = bb[2]-bb[0]; w = (tw + 32 + 7)//4*4; h = 48
        b = Image.new("RGBA", (w, h+8), (0,0,0,0)); d = ImageDraw.Draw(b); ln = rgb(LINE)+(255,); wh = (255,255,255,255)
        d.rectangle([8, 0, w-9, h-1], fill=ln); d.rectangle([4, 4, w-5, h-5], fill=ln); d.rectangle([0, 8, w-1, h-9], fill=ln)
        d.rectangle([8, 4, w-9, h-5], fill=wh); d.rectangle([4, 8, w-5, h-9], fill=wh)
        c = w//2//4*4; d.rectangle([c-8, h-4, c+7, h-1], fill=ln); d.rectangle([c-4, h-4, c+3, h-1], fill=wh); d.rectangle([c-4, h, c+3, h+3], fill=ln)
        t2 = im.crop(bb); y = (h - t2.height)//2
        # 4 grey levels are enough and keep the file small
        t2 = t2.point(lambda v: v//64*85)
        b.paste(Image.new("RGBA", t2.size, ln), ((w-tw)//2, y), t2)
        b.save(os.path.join(OUT, "say_%s.png" % k))
    f = ImageFont.truetype(os.path.join(HERE, "fonts", "Itim.ttf"), 25)
    for k, t in NAMES.items():
        im, bb = text_mask(t, f); w = bb[2]-bb[0]+16; h = 38
        b = Image.new("RGBA", (w, h), (0,0,0,0)); d = ImageDraw.Draw(b)
        d.rounded_rectangle([0, 0, w-1, h-1], 8, fill=rgb(LINE)+(255,))
        t2 = im.crop(bb).point(lambda v: v//64*85)
        b.paste(Image.new("RGBA", t2.size, (255,255,255,255)), (8, (h-t2.height)//2), t2); b.save(os.path.join(OUT, "name_%s.png" % k))

# ------------------------------------------------------------------ pixel fonts: 5x7 dots, exported as BMFont
# each glyph = 7 rows, written as 5-bit numbers
G = {
 "0":(14,17,19,21,25,17,14),"1":(4,12,4,4,4,4,14),"2":(14,17,1,6,8,16,31),"3":(14,17,1,6,1,17,14),"4":(2,6,10,18,31,2,2),
 "5":(31,16,30,1,1,17,14),"6":(6,8,16,30,17,17,14),"7":(31,1,2,4,8,8,8),"8":(14,17,17,14,17,17,14),"9":(14,17,17,15,1,2,12),
 "A":(14,17,17,31,17,17,17),"B":(30,17,17,30,17,17,30),"C":(14,17,16,16,16,17,14),"D":(30,17,17,17,17,17,30),"E":(31,16,16,30,16,16,31),
 "F":(31,16,16,30,16,16,16),"G":(14,17,16,23,17,17,14),"H":(17,17,17,31,17,17,17),"I":(14,4,4,4,4,4,14),"J":(7,2,2,2,2,18,12),
 "K":(17,18,20,24,20,18,17),"L":(16,16,16,16,16,16,31),"M":(17,27,21,21,17,17,17),"N":(17,25,21,19,17,17,17),"O":(14,17,17,17,17,17,14),
 "P":(30,17,17,30,16,16,16),"Q":(14,17,17,17,21,18,13),"R":(30,17,17,30,20,18,17),"S":(15,16,16,14,1,1,30),"T":(31,4,4,4,4,4,4),
 "U":(17,17,17,17,17,17,14),"V":(17,17,17,17,17,10,4),"W":(17,17,17,21,21,27,17),"X":(17,17,10,4,10,17,17),"Y":(17,17,10,4,4,4,4),
 "Z":(31,1,2,4,8,16,31),"%":(25,25,2,4,8,19,19),"/":(1,1,2,4,8,16,16),"-":(0,0,0,31,0,0,0),"+":(0,4,4,31,4,4,0),
}
NARROW = {":":(0,1,1,0,1,1,0), ".":(0,0,0,0,0,1,1), ",":(0,0,0,0,1,1,1)}      # 1 dot wide
def bmfont(name, cell, chars):
    x, recs, hh = 1, [], 7*cell; atlas = Image.new("L", (4096, hh+2)); d = ImageDraw.Draw(atlas)
    for ch in chars:
        if ch == " ": recs.append((32, x, 1, 1, 1, 0, 0, 3*cell)); x += 3; continue
        cols, rows = (1, NARROW[ch]) if ch in NARROW else (5, G[ch])
        for r, bits in enumerate(rows):
            for c in range(cols):
                if bits >> (cols-1-c) & 1: d.rectangle([x+c*cell, 1+r*cell, x+c*cell+cell-1, r*cell+cell], fill=255)
        recs.append((ord(ch), x, 1, cols*cell, hh, 0, 0, (cols+1)*cell)); x += cols*cell+2
    atlas = atlas.crop((0, 0, x, hh+2)); atlas.save(os.path.join(FOUT, name+".png"))
    with open(os.path.join(FOUT, name+".fnt"), "w", newline="\n") as o:
        o.write('info face="%s" size=%d bold=0 italic=0 charset="" unicode=1 stretchH=100 smooth=0 aa=1 padding=0,0,0,0 spacing=1,1 outline=0\n' % (name, hh))
        o.write('common lineHeight=%d base=%d scaleW=%d scaleH=%d pages=1 packed=0\npage id=0 file="%s.png"\nchars count=%d\n' % (hh, hh, atlas.width, atlas.height, name, len(recs)))
        for r in recs: o.write("char id=%d x=%d y=%d width=%d height=%d xoffset=%d yoffset=%d xadvance=%d page=0 chnl=15\n" % r)

def thai_font(size=26):
    """Thai + ASCII font for appointment titles. Tone marks also get a raised copy at U+E000+ for use above another mark."""
    f = ImageFont.truetype(os.path.join(HERE, "fonts", "Itim.ttf"), size); hh = 40; base = 29
    marks = [0x0E31] + list(range(0x0E34, 0x0E3B)) + list(range(0x0E47, 0x0E4F)); tones = list(range(0x0E48, 0x0E4D))
    items = [(c, c, 0) for c in list(range(0x20, 0x7F)) + [c for c in list(range(0x0E01, 0x0E3B)) + list(range(0x0E40, 0x0E5A)) if c not in marks]]
    items += [(c, c, 0) for c in marks] + [(0xE000 + c - 0x0E48, c, -7) for c in tones]
    atlas = Image.new("L", (4096, hh+2)); x = 1; recs = []
    for code, c, up in items:
        im = Image.new("L", (90, 90)); d = ImageDraw.Draw(im)
        if c in marks:                                     # cut the mark out of a syllable: (consonant + mark) - consonant
            cons = "\u0e01"; both = Image.new("L", (90, 90)); one = Image.new("L", (90, 90))
            ImageDraw.Draw(both).text((30, 20+base), cons+chr(c), font=f, fill=255, anchor="ls"); ImageDraw.Draw(one).text((30, 20+base), cons, font=f, fill=255, anchor="ls")
            a = np.array(both).astype(int) - np.array(one); im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
        else: d.text((30, 20+base), chr(c), font=f, fill=255, anchor="ls")
        im = im.point(lambda v: 255 if v > 110 else 0); bb = im.getbbox()
        if not bb: recs.append((code, x, 1, 1, 1, 0, 0, 7)); x += 3; continue
        l, t, r, b = bb; g = im.crop(bb); oy = max(0, t-20+up+4)
        if oy + g.height > hh: oy = hh - g.height
        adv = g.width if c in marks else max(g.width+2, round(f.getlength(chr(c))))
        atlas.paste(g, (x, 1+oy)); recs.append((code, x, 1+oy, g.width, g.height, 0 if c in marks else 1, oy, adv)); x += g.width+2
    # wrap the long strip into rows of 1000 px so the picture stays small
    rows, cur, y = [], 0, 0; W2 = 1000; out = Image.new("L", (W2, 5*(hh+2))); fin = []
    for (code, gx, gy, w, h, ox, oy, adv) in recs:
        if cur + w + 2 > W2: cur = 0; y += hh+2
        out.paste(atlas.crop((gx, gy, gx+w, gy+h)), (cur, y+gy)); fin.append((code, cur, y+gy, w, h, ox, oy, adv)); cur += w+2
    out = out.crop((0, 0, W2, y+hh+2)); out.save(os.path.join(FOUT, "thai.png"))
    with open(os.path.join(FOUT, "thai.fnt"), "w", newline="\n") as o:
        o.write('info face="thai" size=%d bold=0 italic=0 charset="" unicode=1 stretchH=100 smooth=0 aa=1 padding=0,0,0,0 spacing=1,1 outline=0\n' % hh)
        o.write('common lineHeight=%d base=%d scaleW=%d scaleH=%d pages=1 packed=0\npage id=0 file="thai.png"\nchars count=%d\n' % (hh, hh, out.width, out.height, len(fin)))
        for r in sorted(fin): o.write("char id=%d x=%d y=%d width=%d height=%d xoffset=%d yoffset=%d xadvance=%d page=0 chnl=15\n" % r)

def aod():
    """Always-on picture: only the outline of the sleeping cat, 2x2 dots on a 4 px pitch (few lit pixels = no burn-in)."""
    a = pose(CATS["highlow"], "sleep", 0); on = (a[..., :3] == rgb(LINE)).all(-1) | (a[..., :3] == rgb("2A1E26")).all(-1); on &= a[..., 3] > 0
    im = Image.new("RGBA", (W*S, H*S), (0,0,0,0)); d = ImageDraw.Draw(im)
    for y, x in zip(*np.nonzero(on)): d.rectangle([x*S, y*S, x*S+1, y*S+1], fill=rgb("E0A050")+(255,))
    im.save(os.path.join(OUT, "aod_cat.png"))

def xml():
    L = ['<drawables>', '    <bitmap id="LauncherIcon" filename="launcher_icon.png" dithering="none" />']
    for f in sorted(os.listdir(OUT)):
        if f.endswith(".png") and f != "launcher_icon.png":
            L.append('    <bitmap id="%s" filename="%s" dithering="none" />' % (f[:-4], f))
    open(os.path.join(OUT, "drawables.xml"), "w", newline="\n").write("\n".join(L + ["</drawables>", ""]))
    open(os.path.join(FOUT, "fonts.xml"), "w", newline="\n").write('<fonts>\n    <font id="Big" filename="big.fnt" antialias="false" />\n    <font id="Small" filename="small.fnt" antialias="false" />\n    <font id="Thai" filename="thai.fnt" antialias="false" />\n</fonts>\n')

if __name__ == "__main__":
    for cat, pal in CATS.items():
        for p, n in POSES.items():
            for i in range(n): save(pose(pal, p, i), "%s_%s%d" % (cat, p, i))
        for p in SPECIAL[cat]:
            if p == "perch": continue                       # same picture as sleep, on top of the speaker
            for i in range(2): save(pose(pal, p, i), "%s_%s%d" % (cat, p, i))
    for k in ROOMS: room(k)
    sprites(); props(); bubbles()
    aod()
    bmfont("big", 7, "0123456789:")
    bmfont("small", 3, " ,.%/:+-0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ")
    thai_font()
    a = pose(CATS["highlow"], "idle", 0)[3:30, 3:43]; ic = Image.new("RGBA", (60, 60), rgb("DDF1F7")+(255,))
    t = Image.fromarray(a, "RGBA").resize((56, 38), Image.NEAREST); ic.paste(t, (2, 12), t); ic.convert("RGB").save(os.path.join(OUT, "launcher_icon.png"))
    xml(); print("art done ->", os.path.normpath(OUT))
