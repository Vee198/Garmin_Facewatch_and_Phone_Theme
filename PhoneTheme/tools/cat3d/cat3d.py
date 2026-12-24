# cat3d.py - sculpts and renders the four cats in 3D with real fur (Blender as a Python module: pip install bpy scikit-image).
# Poses: idle, trick, pet, belly, bite, lookl, lookr, looku
# Run:  python cat3d.py <cat> <pose> <tail 0..1> <eyes 0..1 open> <out.png> [size] [samples]
# Shape = smooth union of ellipsoids and capsules; coat = paint(); every hair is a curve that takes the colour under its root.
import os, sys, math, bpy, numpy as np
from skimage.measure import marching_cubes
FONT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'app', 'assets', 'Itim.ttf')
V = lambda *a: np.array(a, float)
def lin(h): c = np.array([int(h[i:i+2], 16) for i in (0, 2, 4)])/255; return np.where(c <= .04045, c/12.92, ((c+.055)/1.055)**2.4)
CATS = {   # colours and marks follow the owner's photos of 24 Dec 2026. lean = ears outwards, hw = head width, nw = nose width, pup = pupil (size, width)
 "highlow": dict(coat="CD8A44", dark="93501F", light="EBC08A", belly="DFA05A", nose="BE8272", eye="A79A45", eye2="5F5A22", fur=.048, ear=1.04, lean=.21, fat=.86, lid=.84, brow=.12, hw=.94, nw=1.45, pup=(28, .74), seed=1),
 "chiro":   dict(coat="9B9EA3", dark="17181C", light="E9E8E6", belly="CFCECC", nose="B8603F", eye="AEBB48", eye2="5E7A2C", fur=.055, ear=1.02, lean=.20, fat=1.02, lid=.70, brow=.05, hw=1.0, nw=1.12, pup=(29, .74), seed=2),
 "euro":    dict(coat="E9DCC8", dark="1A1414", light="FAF3E8", belly="F3E9DA", nose="100C0C", eye="9DB6CF", eye2="4C6A8C", fur=.072, ear=.96, lean=.15, fat=1.42, lid=.66, brow=.26, hw=1.04, nw=1.40, pup=(25, .84), seed=3),
 "ferrero": dict(coat="C89A5E", dark="3E2A1C", light="F6EEE2", belly="D9AC6C", nose="A8604F", eye="E3AE34", eye2="8C6212", fur=.165, ear=.92, lean=.25, fat=1.26, lid=.74, brow=.44, hw=1.04, nw=1.0, pup=(31, .95), seed=4),
}
# ------------------------------------------------------------------ distance helpers
def ell(P, c, r): q = (P-c)/r; k = np.linalg.norm(q, axis=-1); return (k-1)*min(r)
def cap(P, a, b, ra, rb):
    ab = b-a; t = np.clip(((P-a)@ab)/(ab@ab), 0, 1); return np.linalg.norm(P-(a+t[..., None]*ab), axis=-1)-(ra+(rb-ra)*t)
def smin(a, b, k): h = np.clip(.5+.5*(b-a)/k, 0, 1); return b+(a-b)*h-k*h*(1-h)
def rot(ax, ang):
    c, s = math.cos(ang), math.sin(ang)
    return {"x": np.array([[1,0,0],[0,c,-s],[0,s,c]]), "y": np.array([[c,0,s],[0,1,0],[-s,0,c]]), "z": np.array([[c,-s,0],[s,c,0],[0,0,1]])}[ax]
def noise(P, f, seed):
    r = np.random.RandomState(seed); s = 0
    for _ in range(5): d = r.randn(3); d /= np.linalg.norm(d); s = s+np.sin(P@d*f*r.uniform(.7, 1.5)+r.uniform(0, 6.28))
    return s/3
smooth = lambda x, a, b: (lambda t: t*t*(3-2*t))(np.clip((x-a)/(b-a), 0, 1))

class Cat:
    def __init__(s, name, pose, tail, eyes):
        s.n, s.c, s.pose, s.t, s.eyes = name, CATS[name], pose, tail, eyes; f = s.c["fat"]; trick = pose == "trick"; s.lie = pose in ("belly", "bite"); s.k = (tail-.5)*4      # k = -1 / +1: the two pictures of a move
        tilt = {"highlow": .12, "chiro": -.05, "euro": -.16, "ferrero": 0}[name]*(1.6 if trick else 1); nod = {"chiro": -.10}.get(name, 0) if trick else 0
        yaw = {"lookl": .30, "lookr": -.30}.get(pose, -.10); s.gx = {"lookl": -.62, "lookr": .62}.get(pose, 0); s.gz = .55 if pose == "looku" else (.35 if pose == "bite" else 0)
        if pose == "pet": tilt = -.20+.07*s.k; nod = .10
        if pose == "looku": nod = -.20
        if s.lie: tilt = .34+.07*s.k; nod = -.04
        s.R = rot("y", tilt)@rot("x", nod+(.06 if name == "ferrero" else 0))@rot("z", yaw); s.hc = V(0, -.10, 1.40+(.03 if name == "highlow" else 0))
        s.mouth = trick and name in ("chiro", "ferrero", "highlow") or s.lie
        s.paw = trick and name == "highlow"; w = trick and name == "euro"; tf = min(f, 1.14)+max(0, f-1.14)*.45
        a = (tail-.5)*1.1
        s.tailpts = [V(.25*tf, .52, .16), V(.62*tf, .42, .13), V(.86*tf, .12, .15), V(.93*tf+.04*math.sin(a), -.10, .28+.05*a), V(.94*tf+.20*math.sin(a), -.14, .52), V(.90*tf+.40*math.sin(a), -.12, .74-.10*abs(a))]
        # smooth the tail line
        P = s.tailpts; n = 26; T = []
        for i in range(n):
            u = i/(n-1)*(len(P)-1); k = min(int(u), len(P)-2); q = u-k; p0, p1, p2, p3 = P[max(k-1, 0)], P[k], P[k+1], P[min(k+2, len(P)-1)]
            T.append(.5*((2*p1)+(-p0+p2)*q+(2*p0-5*p1+4*p2-p3)*q*q+(-p0+3*p1-3*p2+p3)*q**3))
        s.tail = np.array(T); s.tr = .085 if name != "ferrero" else .11
        s.wave = w; s.beans = {}
    def loc(s, P): return (P-s.hc)@s.R                       # world -> head space
    def wld(s, Q): return Q@s.R.T+s.hc
    def ears(s, Q):
        d = 9*np.ones(Q.shape[:-1]); k = s.c["ear"]
        for sx in (-1, 1):
            a, b = V(sx*.28, .04, .25), V(sx*(.28+s.c["lean"]*k), .02, .25+.34*k); q = Q.copy(); q[..., 1] = (q[..., 1]-.04)*2.1+.04
            e = cap(q, a, b, .195, .034); inner = cap(q, a+V(0, -.20, .03), b+V(0, -.11, -.04), .135, .01); d = np.minimum(d, np.maximum(e, -inner))
        return d*.55
    def parts(s, P):
        f = s.c["fat"]; Q = s.loc(P)
        body = smin(ell(P, V(0, .10, .66), V(.37*f, .36*f, .56)), ell(P, V(0, .26, .36), V(.50*f, .48*f, .37)), .22)
        for sx in (-1, 1): body = smin(body, ell(P, V(sx*.36*f, .06, .25), V(.22*f, .34, .25)), .10)
        legs = 9*np.ones(P.shape[:-1])
        for sx in (-1, 1):
            if s.lie:                                                     # paws in the air, or closing on a finger
                e = V(sx*(.27+.05*s.k*sx), -.66, .86+.05*s.k*sx) if s.pose == "belly" else V(sx*(.13+.02*s.k), -.80, 1.02)
                l = smin(cap(P, V(sx*.24*f, -.14, .80), e, .13, .10), ell(P, e+V(0, -.06, .03), V(.12, .12, .12)), .06)
                e2 = V(sx*(.44+.03*s.k*sx)*min(f, 1.15), -.52, .22-.04*s.k*sx); legs = np.minimum(legs, smin(cap(P, V(sx*.38*f, -.05, .24), e2, .15, .10), ell(P, e2+V(0, -.05, 0), V(.12, .10, .15)), .06)); legs = np.minimum(legs, l); s.beans[sx] = (e, e2); continue
            if s.paw and sx == 1: e = V(.60, -.52, 1.02); l = smin(cap(P, V(.20*f, -.14, .78), e, .13, .10), ell(P, e+V(.02, -.03, .05), V(.13, .11, .13)), .06)
            elif s.wave and sx == 1: e = V(.66, -.30, .98); l = smin(cap(P, V(.22*f, -.12, .78), e, .13, .10), ell(P, e+V(.03, -.02, .07), V(.12, .10, .14)), .06)
            else: l = smin(cap(P, V(sx*.17*f, -.14, .66), V(sx*.16*f, -.31, .10), .135, .105), ell(P, V(sx*.165*f, -.40, .085), V(.125, .16, .088)), .07)
            legs = np.minimum(legs, l); legs = np.minimum(legs, ell(P, V(sx*.43*f, -.27, .075), V(.12, .19, .078)))
        hw = s.c["hw"]; head = smin(ell(Q, V(0, 0, 0), V(.47*hw, .40, .385)), ell(Q, V(-.19, -.20, -.12), V(.23, .21, .19)), .12); head = smin(head, ell(Q, V(.19, -.20, -.12), V(.23, .21, .19)), .12)
        if s.n == "ferrero":
            for sx in (-1, 1): head = smin(head, cap(Q, V(sx*.34, -.10, -.10), V(sx*.545, -.06, -.27), .125, .012), .07)
        if s.n == "euro":
            for sx in (-1, 1): head = smin(head, ell(Q, V(sx*.30, -.10, -.17), V(.23, .24, .19)), .10)
        for sx in (-1, 1): head = smin(head, ell(Q, V(sx*.080, -.385, -.150), V(.105, .085, .075)), .045)
        head = smin(head, ell(Q, V(0, -.355, -.235-(.055 if s.mouth else 0)), V(.085, .075, .05)), .04); head = smin(head, ell(Q, V(0, -.36, -.055), V(.065, .10, .07)), .06)
        if s.mouth: head = np.maximum(head, -ell(Q, V(0, -.455, -.232), V(.086, .11, .064)))
        t = 9*np.ones(P.shape[:-1])
        for i in range(len(s.tail)-1): t = np.minimum(t, cap(P, s.tail[i], s.tail[i+1], s.tr, s.tr))
        return [body, legs, head, s.ears(Q), t]
    def sdf(s, P): b, l, h, e, t = s.parts(P); return smin(smin(smin(b, l, .07), h, .16), e, .035)          # the tail is a separate piece, so its movement leaves the body fur untouched
    # -------------------------------------------------------------- coat colours, from the owner's photos
    def paint(s, P, N, tail=False):
        c = s.c; n = s.n; Q = s.loc(P); D = np.array(s.parts(P)); D[4] = -9 if tail else 9; part = D.argmin(0); m = D.shape[1]
        base, dark, light, belly = (lin(c[k]) for k in ("coat", "dark", "light", "belly")); col = np.tile(base, (m, 1)); w = noise(P, 9, 5)*.35
        def mix(k, to): col[:] = col*(1-k[:, None])+to*k[:, None]
        x, y, z = Q.T; hd = (part == 2) | (part == 3); bd = part == 0; lg = part == 1; tl = part == 4
        ti = np.argmin(np.linalg.norm(P[:, None]-s.tail[None], axis=2), 1)/(len(s.tail)-1)
        ax = np.abs(x)
        front = smooth(-P[:, 1], -.05, .22)*(1-smooth(np.abs(P[:, 0]), .10, .26))
        spk = np.modf(np.abs(np.sin(P@V(127.1, 311.7, 74.7))*43758.5))[0]              # one random number per hair, for salt-and-pepper fur
        pz, px = P[:, 2], P[:, 0]; th = np.arctan2(px, -P[:, 1]+.1); line = lambda d, w_, e_=.012: smooth(w_-np.abs(d), 0, e_); F_ = y < -.05; sock = {q_: np.zeros(m, bool) for q_ in (-1, 1)}      # paw areas, also when the paws are in the air
        if s.wave: sock[1] = np.linalg.norm(P-V(.68, -.32, 1.03), axis=1) < .20
        for sx, pw in s.beans.items(): sock[sx] = np.linalg.norm(P-pw[0], axis=1) < .20; sock["h%d" % sx] = np.linalg.norm(P-pw[1], axis=1) < .20
        if n == "chiro":
            mix(np.where(bd, front*smooth(1.02-pz, 0, .5)*.95, 0), light)                                             # white belly and throat
            mix(np.where(bd, smooth(pz, .93, 1.0)*front*.9, 0), light)
            mix(np.where(bd, smooth(np.sin(pz*11+2.2*np.abs(th)+w*3.2), .0, .45)*(1-front), 0), dark)
            for z0, k_ in ((.90, .75), (.80, .6)): mix(np.where(bd, line(pz-z0-.55*px*px+w*.03, .026, .02)*k_, 0), dark)   # necklaces
            mix(np.where(lg, smooth(pz, .20, .5)*.25, 0), dark)
            for z0, w_ in ((.50, .040), (.385, .034), (.27, .016), (.20, .012)): mix(np.where(lg, line(pz-z0+w*.03, w_, .02)*.95, 0), dark)
            mix(np.where(tl, smooth(np.sin(ti*24-1), -.35, .15)*.97, 0), dark); mix(np.where(tl, smooth(ti, .74, .82), 0), dark)
        if n == "highlow":
            mix(np.where(bd, front*.55, 0), belly); mix(np.where(bd, smooth(np.sin(pz*19+1.2*np.abs(th)+w*5), .25, .8)*(1-front)*.38, 0), dark)
            mix(np.where(lg, smooth(np.sin(pz*24+w*2), .5, .95)*.35*smooth(pz, .2, .3), 0), dark); mix(np.where(lg, smooth(.16-pz, 0, .1)*.35, 0), light)
            mix(np.where(tl, smooth(np.sin(ti*34), .0, .5)*.6*smooth(ti, .2, .5), 0), dark); mix(np.where(tl, smooth(ti, .88, .95)*.8, 0), dark)
        if n == "ferrero":
            smoke = lin("5B4A3E"); mix(np.where(bd, np.clip(smooth(noise(P*V(1, 1, .45), 15, 8), .0, .7)*.62+smooth(np.sin(pz*17+1.4*np.abs(th)+w*6), .35, .9)*.45, 0, .8)*(1-front*.55)*np.where(spk < .25, .35, 1), 0), smoke)
            mix(np.where(bd, front*.35, 0), belly); mix(np.where(bd, smooth(pz, .86, .95)*smooth(.24-np.abs(px), 0, .10)*(P[:, 1] < 0)*.95, 0), light)      # white bib right under the chin only
            for z0 in (.62, .50, .38, .27): mix(np.where((lg | (bd & (P[:, 1] < -.2))) & (np.abs(px) > .10) & (np.abs(px) < .38), line(pz-z0+w*.05, .026, .022)*.80, 0), dark)
            mix(np.where(lg, np.maximum(smooth(.17-pz+w*.05, 0, .07)*(not s.lie), sum(v_ for v_ in sock.values()) > 0)*.92, 0), lin("2E221C"))                                      # dark socks
            mix(np.where(tl, smooth(np.sin(ti*26), .2, .7)*.45, 0), dark); mix(np.where(tl, smooth(ti, .42, .66)*.92, 0), lin("3F3633"))      # smoky tail end
        if n in ("highlow", "chiro", "ferrero"):
            k = {"highlow": .78, "chiro": .97, "ferrero": .92}[n]; up = smooth(z, .10, .17)*(y < .35)
            if n == "ferrero": mix(np.where(part == 2, smooth(z, .20, .34)*smooth(.24-ax, 0, .12)*.62, 0), lin("55483C"))
            lines = np.maximum.reduce([smooth((.020 if n != "highlow" else .015)-np.abs(ax-o-(z-.1)*g), 0, .012)*smooth(z, z1, z1+.05) for o, g, z1 in (((.0, 0, .16), (.055, .10, .11), (.118, .20, .09)) if n != "highlow" else ((.045, .10, .20), (.135, .16, .13)))])
            mix(np.where(part == 2, up*lines*k, 0), dark); mix(np.where((part == 2) & F_, line(ax-.190, .014)*smooth(z, .175, .20)*smooth(.27-z, 0, .03)*k, 0), dark)      # dash over each eye
            ch = smooth(ax, .30, .37)*smooth(.016-np.abs(((z+.02+(ax-.3)*.5) % .115)-.055), 0, .014)*(z < .06)*(z > -.20); mix(np.where(part == 2, ch*k*(.5 if n == "highlow" else .85), 0), dark)
            mix(np.where((y > .1) & hd, smooth(np.sin(x*26+w*2), .1, .6)*k*.8, 0), dark)
            for sx in (-1, 1):                                                                                          # pale fur round the eyes
                e_ = np.hypot((x-sx*.185)/1.0, (z-.035)*1.0); mix(np.where((part == 2) & F_, smooth(.205-e_, 0, .05)*{"chiro": .80, "ferrero": .38, "highlow": .30}[n]*smooth(sx*(.20-ax)*sx+.05, 0, .08), 0), light)
            muz = smooth(.17-np.sqrt((x/1.05)**2+((z+.185)/.62)**2), 0, .04)*(y < -.2); jaw = smooth(-z, .10, .15)*smooth(.20-ax, 0, .06)*(y < -.1)
            if n == "highlow": mix(np.where(part == 2, np.maximum(smooth(.115-np.sqrt((x/.62)**2+((z+.03)/1.3)**2), 0, .05)*.55, muz*.45)*(y < -.2), 0), dark)
            else: mix(np.where(part == 2, np.maximum(muz, jaw)*(1 if n == "chiro" else .92), 0), light)
            if n == "ferrero": mix(np.where(part == 2, smooth(.075-ax, 0, .03)*smooth(z, -.095, -.07)*smooth(.075-z, 0, .06)*(y < -.2)*.75, 0), lin("7A4E28"))      # brown nose bridge
            if n == "chiro": mix(np.where(part == 2, smooth(.05-ax, 0, .03)*smooth(z, -.09, -.06)*smooth(.02-z, 0, .05)*(y < -.2)*.5, 0), lin("6F665F"))
            if n != "highlow":                                                                                          # rows of whisker spots
                for sx in (-1, 1):
                    for a_ in range(3):
                        for b_ in range(4): mix(np.where((part == 2) & (y < -.2), smooth(.011-np.hypot(x-sx*(.070+.032*b_), z+.128+.028*a_-.006*b_), 0, .005)*.9, 0), dark)
            tip = smooth(z-.25-.34*s.c["ear"], -.13, -.03); mix(np.where(part == 3, .22+.7*tip*(n != "highlow"), 0), dark)
        if n == "euro":                                                                                                 # tortie point: black centre, salt-and-pepper sides, white crown and chin
            br = lin("7F6652"); mix(np.where(bd, smooth(noise(P, 7, 8)+.25*noise(P, 19, 9), .05, .6)*.78*(1-front*.93), 0), br); mix(np.where(bd, front*.7, 0), light)
            mot = smooth(1-np.sqrt((x/.46)**2+((z+.065)/.315)**2)+noise(P, 17, 3)*.07, 0, .26); mix(np.where((part == 2) & (y < .02), mot*np.where(spk < .24, .40, .95), 0), dark)
            brow_ = np.zeros(m)
            for sx in (-1, 1): brow_ = np.maximum(brow_, smooth(.075-np.hypot((x-sx*.25)*.75, (z-.205)*1.4), 0, .05))
            mix(np.where((part == 2) & F_, brow_*np.where(spk < .7, .85, .3), 0), lin("CDBFB0"))
            mid = np.maximum(smooth(1-np.sqrt((x/.135)**2+((z+.09)/.17)**2), 0, .35), smooth(.075-np.abs(x-.02), 0, .05)*smooth(z, -.1, 0)*smooth(.27-z, 0, .15)); mix(np.where((part == 2) & (y < .05), mid*.97, 0), dark)
            mix(np.where(part == 2, smooth(z, .27, .35)*.9, 0), light); mix(np.where((part == 2) & (y < 0), smooth(-z, .235, .27)*.95, 0), light)
            mix(np.where(part == 3, np.where(spk < .12, .6, .96), 0), dark); mix(np.where(tl, smooth(ti, .02, .25)*.92, 0), lin("33261F"))
            hind = (np.abs(px) > .30*s.c["fat"]) & ~sock[1] & ~sock[-1] & (pz < .45); left = (px < 0) & ~hind; right = (px > 0) & ~hind
            left = left & ~sock[1]; mix(np.where(lg & (left | sock[-1]), np.maximum(smooth(.52-pz, 0, .2), sock[-1])*np.where(spk < .2, .55, .90), 0), lin("3B2C24")); mix(np.where(lg & right, smooth(noise(P, 12, 4), -.2, .4)*.6*smooth(pz, .15, .25), 0), br); mix(np.where(lg & (right | sock[1]), np.maximum(smooth(.17-pz, 0, .04), sock[1])*.95, 0), light)
            mix(np.where(lg & hind, np.where(spk < .25, .4, .75), 0), lin("4A382D"))
        # inner ear
        if True:
            k = s.c["ear"]; di = 9*np.ones(m); q = Q.copy(); q[:, 1] = -.12          # pink only inside, with a rim of coat around it
            for sx in (-1, 1): di = np.minimum(di, cap(q, V(sx*.29, -.12, .27), V(sx*(.29+s.c["lean"]*k), -.12, .27+.29*k), .115, .004))
            inn = np.where((part == 3) & ((N@s.R)[:, 1] < -.1), smooth(-di, -.012, .012)*.9, 0)
            mix(inn, lin({"euro": "6E5450", "chiro": "C9A8A0", "ferrero": "D9B0A2", "highlow": "DDA08C"}[n]))
        return col, part

# ------------------------------------------------------------------ Blender side
def mat(name, color=None, rough=.5, coat=0, attr=False, emit=None, hair=False, rgbnode=None):
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree; b = nt.nodes["Principled BSDF"]
    b.inputs["Roughness"].default_value = rough; b.inputs["Coat Weight"].default_value = coat; b.inputs["Coat Roughness"].default_value = .03
    if attr: a = nt.nodes.new("ShaderNodeAttribute"); a.attribute_name = "col"; nt.links.new(a.outputs["Color"], b.inputs["Base Color"]); b.inputs["Specular IOR Level"].default_value = .25
    if color is not None: b.inputs["Base Color"].default_value = (*color, 1)
    if emit is not None: b.inputs["Emission Color"].default_value = (*emit, 1); b.inputs["Emission Strength"].default_value = 2.2
    if hair: b.inputs["Subsurface Weight"].default_value = 0
    return m
def mesh(name, v, f, m, col=None, smoothit=True):
    me = bpy.data.meshes.new(name); me.from_pydata(np.asarray(v).tolist(), [], [tuple(int(i) for i in q) for q in f]); me.materials.append(m)
    if smoothit: me.polygons.foreach_set("use_smooth", [True]*len(me.polygons))
    if col is not None: a = me.attributes.new("col", "FLOAT_COLOR", "POINT"); a.data.foreach_set("color", np.c_[col, np.ones(len(col))].astype("f").ravel())
    o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o); return o
def sphere(R=1, nu=48, nv=32):
    v = [(math.sin(p)*math.cos(t), math.sin(p)*math.sin(t), math.cos(p)) for p in np.linspace(0, math.pi, nv+1) for t in np.linspace(0, 2*math.pi, nu, endpoint=False)]
    f = [(i*nu+j, i*nu+(j+1) % nu, (i+1)*nu+(j+1) % nu, (i+1)*nu+j) for i in range(nv) for j in range(nu)]; return np.array(v)*R, f
def curves(name, pts, rad, m, col=None):
    n, k, _ = pts.shape; h = bpy.data.hair_curves.new(name); h.add_curves([k]*n); h.attributes["position"].data.foreach_set("vector", pts.astype("f").ravel())
    r = h.attributes.get("radius") or h.attributes.new("radius", "FLOAT", "POINT"); r.data.foreach_set("value", np.broadcast_to(rad, (n, k)).astype("f").ravel())
    if col is not None: a = h.attributes.new("col", "FLOAT_COLOR", "CURVE"); a.data.foreach_set("color", np.c_[col, np.ones(n)].astype("f").ravel())
    h.materials.append(m); o = bpy.data.objects.new(name, h); bpy.context.collection.objects.link(o); return o
def tube(P, r, m, name="tube", k=10):
    P = np.asarray(P, float); v = []; f = []; n = len(P); r = np.broadcast_to(r, n)
    for i in range(n):
        d = P[min(i+1, n-1)]-P[max(i-1, 0)]; d /= np.linalg.norm(d); u = np.cross(d, V(.13, .2, 1)); u /= np.linalg.norm(u); w = np.cross(d, u)
        v += [P[i]+r[i]*(math.cos(a)*u+math.sin(a)*w) for a in np.linspace(0, 2*math.pi, k, endpoint=False)]
    for i in range(n-1): f += [(i*k+j, i*k+(j+1) % k, (i+1)*k+(j+1) % k, (i+1)*k+j) for j in range(k)]
    f += [tuple(range(k))[::-1], tuple(range((n-1)*k, n*k))]; return mesh(name, v, f, m)

def build(name, pose, tail, eyes):
    s = Cat(name, pose, tail, eyes); c = s.c; rng = np.random.RandomState(c["seed"])
    h = .018; lo, hi = V(-1.05, -1.12 if s.lie else -.75, -.12), V(1.05, 1.0, 2.25); g = [np.arange(lo[i], hi[i], h) for i in range(3)]
    G = np.stack(np.meshgrid(*g, indexing="ij"), -1); S = np.stack([s.sdf(G[i]) for i in range(len(g[0]))])
    v, f, nn, _ = marching_cubes(S, 0, spacing=(h, h, h)); v = v+lo; f = f[:, ::-1]
    e = .004
    def normal(P): d = np.stack([s.sdf(P+e*np.eye(3)[i])-s.sdf(P-e*np.eye(3)[i]) for i in range(3)], -1); return d/np.maximum(np.linalg.norm(d, axis=1, keepdims=True), 1e-9)
    N = normal(v); col, part = s.paint(v, N); furM = mat("fur", rough=.55, attr=True); mesh("skin", v, f, furM, col*.75)
    # tail: tube and hairs placed by (position along, angle), so each hair follows the tail when it swings
    T = s.tail; TD = np.gradient(T, axis=0); TD /= np.linalg.norm(TD, axis=1, keepdims=True); TU = np.cross(TD, V(0, 1, .25)); TU /= np.linalg.norm(TU, axis=1, keepdims=True); TW = np.cross(TD, TU)
    def on_tail(u, a):
        q = u*(len(T)-1); k = np.minimum(q.astype(int), len(T)-2); w = (q-k)[:, None]; mixk = lambda X: X[k]*(1-w)+X[k+1]*w; n_ = np.cos(a)[:, None]*mixk(TU)+np.sin(a)[:, None]*mixk(TW)
        rr = s.tr*np.sqrt(np.clip(1-np.clip((u-.95)/.05, 0, 1)**2, .0, 1)); return mixk(T)+n_*rr[:, None], n_*(1-.0*u[:, None]), mixk(TD)
    nu, na = 90, 24; uu = np.repeat(np.linspace(0, 1, nu), na); aa = np.tile(np.linspace(0, 2*math.pi, na, endpoint=False), nu); tp, tn, _ = on_tail(uu, aa); tc, _ = s.paint(tp, tn, True)
    mesh("tailskin", tp, [(i*na+j, i*na+(j+1) % na, (i+1)*na+(j+1) % na, (i+1)*na+j) for i in range(nu-1) for j in range(na)], furM, tc*.75)
    # eyes
    ER = .146; EC = [V(sx*.190, -.285, .035) for sx in (-1, 1)]; ghost = pose == "trick" and name == "ferrero"
    sv, sf = sphere(1, 220, 150)
    for i, sx in enumerate((-1, 1)):
        gaze = V(sx*.06*(s.gx == 0)+s.gx, -1, .02+s.gz); gaze /= np.linalg.norm(gaze); ang = np.degrees(np.arccos(np.clip(sv@gaze, -1, 1)))
        # pupil: big and round, slightly tall
        up = V(0, 0, 1); q = sv-np.outer(sv@gaze, gaze); el = np.hypot(q[:, 0]/c["pup"][1], q[:, 2]/1.08); el = np.degrees(np.arcsin(np.clip(el, 0, 1))); el = np.where(sv@gaze > 0, el, 180)
        pr = c["pup"][0]+(9 if s.pose == "bite" else 0); iris, edge = lin(c["eye"]), lin(c["eye2"])
        if ghost: iris, edge = lin("FF3B30"), lin("8A0A14")
        ec = np.tile(lin("1A1210"), (len(sv), 1)); t = smooth(ang, pr+6, 64)[:, None]; k = ang < 66; ec[k] = (iris*(1-t)+edge*t)[k]; ec[(q[:, 2] > .15) & k] *= .72; ec[el < pr] = lin("050404")
        em = mat("eye%d" % i, rough=.25, coat=1, attr=True, emit=lin("FF2A20") if ghost else None); b = em.node_tree.nodes["Principled BSDF"]
        if ghost: a = [x for x in em.node_tree.nodes if x.type == "ATTRIBUTE"][0]; em.node_tree.links.new(a.outputs["Color"], b.inputs["Emission Color"])
        mesh("eye%d" % i, s.wld(sv*ER+EC[i]), sf, em, ec)
        op = eyes*c["lid"] if not (pose == "trick" and name == "euro" and sx == 1) else 0
        if op > .3 and s.pose != "pet" and not (s.pose == "belly" and s.k > 0): gl = sv*V(.026, .012, .030)+EC[i]+(gaze+V(-.33, 0, .40))/np.linalg.norm(gaze+V(-.33, 0, .40))*ER*.995; mesh("glint", s.wld(gl), sf, mat("glint", (1, 1, 1), emit=(1, 1, 1)))
        # lids: caps of a slightly larger ball. open = 1 shows the whole eye, 0 = shut
        op = min(1, op*1.35) if ghost else (0 if s.pose == "pet" or (s.pose == "belly" and s.k > 0) else (min(1, op*1.25) if s.pose == "bite" else op))
        a_up, br = -.12+op*1.0, c["brow"]*sx*(1 if eyes > .3 and op > .1 else .3)*(.25 if s.pose == "belly" else 1)
        lv, lf = sphere(ER*1.055, 72, 60); nrm = V(br, -math.sin(a_up)*0, 1.0); hgt = lv[:, 2]*1.0-br*lv[:, 0]; cut = ER*(math.sin(a_up)*1.0)
        keepU = hgt > cut; low = lv[:, 2] < -ER*(.80 if op > .1 else .16)
        for keep in (keepU, low):
            ff = [q_ for q_ in lf if all(keep[list(q_)]) and len(set(q_)) == 4]
            if ff:
                base = lin("4B3A36") if name == "euro" else (lin(c["coat"])*.62); mesh("lid", s.wld(lv+EC[i]), ff, furM, np.tile(base, (len(lv), 1)))
        lr = np.random.RandomState(40+i); ld = lr.randn(5200, 3); ld /= np.linalg.norm(ld, axis=1, keepdims=True); ld = ld[(ld[:, 1] < .15) & (ld[:, 2]*ER*1.055-br*ld[:, 0]*ER*1.055 > cut+.004)]      # short fur on the upper lid
        if len(ld):
            fw = np.tile(V(0, .1, 1), (len(ld), 1))+lr.randn(len(ld), 3)*.2; fw -= np.sum(fw*ld, 1)[:, None]*ld; ll = .026*lr.uniform(.6, 1.1, (len(ld), 1)); bc = lin("5A4A44") if name == "euro" else (lin(c["coat"])*.85 if name != "chiro" else lin("8E9094"))
            curves("lidfur", np.stack([s.wld(EC[i]+ld*ER*1.055+ll*(ld*.45*w_+fw*w_*.8)) for w_ in np.linspace(0, 1, 4)], 1), np.array([.0042, .0040, .003, .0008]), mat("lidhair", rough=.5, attr=True), bc*lr.uniform(.8, 1.2, (len(ld), 1)))
        # dark rim along the upper lid
        th = np.linspace(math.pi*1.02, math.pi*1.98, 30); z0 = [cut+br*ER*math.cos(t_) for t_ in th]; rim = []
        for t_, z_ in zip(th, z0): r_ = math.sqrt(max((ER*1.06)**2-min(abs(z_), ER)**2, 1e-6)); rim.append(EC[i]+V(r_*math.cos(t_), r_*math.sin(t_), z_))
        tube(s.wld(np.array(rim)), .0085 if op > .1 else .012, mat("rim", lin("1B1110"), .4))
    # nose, mouth, whiskers
    nv = sv*V(.047, .032, .032); nv[:, 0] *= 1+.55*np.clip(nv[:, 2]/.032, -1, 1); nv[:, 0] *= c["nw"]; nv[:, 2] *= 1+.25*(c["nw"]-1); mesh("nose", s.wld(nv+V(0, -.462, -.082)), sf, mat("nose", lin(c["nose"]), .38, .25))
    if name in ("chiro", "ferrero"): mesh("noserim", s.wld(nv*V(1.24, .9, 1.26)+V(0, -.452, -.083)), sf, mat("noserim", lin("1D1412"), .5))
    ink = mat("ink", lin("2A1512"), .6); L = lambda pts: tube(s.wld(np.array(pts)), .006, ink)
    if not s.mouth:
        L([V(0, -.478, -.112), V(0, -.476, -.150)])
        for sx in (-1, 1): L([V(sx*.0, -.476, -.150)]+[V(sx*.092*u, -.476+.020*u*u, -.150-(.036*math.sin(u*math.pi*.82) if name in ("highlow", "chiro") or s.pose == "pet" else .010*math.sin(u*math.pi)+.050*u*u)) for u in np.linspace(.15, 1, 9)])
    else:
        mesh("mouth", s.wld(sv*V(.090, .05, .068)+V(0, -.375, -.232)), sf, mat("mouth", lin("5A1420"), .5)); mesh("tongue", s.wld(sv*V(.056, .062, .022)+V(0, -.408, -.272)), sf, mat("tongue", lin("E2707C"), .35, .3))
        for sx in (-1, 1): cv = np.array([V(sx*.044, -.440, -.180), V(sx*.042, -.450, -.222)]); tube(s.wld(cv), [.013, .001], mat("fang", (.95, .93, .88), .3))
    wh = []
    for sx in (-1, 1):
        for j in range(5):
            a = V(sx*(.09+.018*(j % 3)), -.445, -.135-.016*j); d = V(sx*.44, -.02+.05*j/4, .10-.075*j)*rng.uniform(.85, 1.1); wh.append([a+d*u+V(0, 0, -.10*u*u) for u in np.linspace(0, 1, 8)])
    curves("whiskers", s.wld(np.array(wh)), np.linspace(.0042, .001, 8), mat("wh", (.95, .95, .95), .3))
    # ---------------------------------------------------------------- fur
    tri = v[f]; area = np.linalg.norm(np.cross(tri[:, 1]-tri[:, 0], tri[:, 2]-tri[:, 0]), axis=1)/2; dens = 62000; n = int(area.sum()*dens/3.2)
    idx = rng.choice(len(f), n, p=area/area.sum()); u = rng.rand(n, 2); fl = u.sum(1) > 1; u[fl] = 1-u[fl]; P = tri[idx, 0]+u[:, :1]*(tri[idx, 1]-tri[idx, 0])+u[:, 1:]*(tri[idx, 2]-tri[idx, 0]); M = normal(P); C, part = s.paint(P, M); Q = s.loc(P)
    keep = np.ones(n, bool)
    for E in EC: keep &= ~((np.linalg.norm(Q-E, axis=1) < ER*1.10))
    keep &= np.linalg.norm((Q-V(0, -.47, -.085))/V(.066*c["nw"], .05, .042), axis=1) > 1
    if s.mouth: keep &= np.linalg.norm((Q-V(0, -.43, -.232))/V(.094, .12, .070), axis=1) > 1
    P, M, C, Q, part = P[keep], M[keep], C[keep], Q[keep], part[keep]
    nt_ = 15000; tu = rng.rand(nt_)**.9; tp, tn, td = on_tail(tu, rng.rand(nt_)*2*math.pi); tn = tn+td*np.clip((tu-.95)/.05, 0, 1)[:, None]*1.5; tn /= np.linalg.norm(tn, axis=1, keepdims=True); tc, _ = s.paint(tp, tn, True)
    P, M, C, Q, part = np.r_[P, tp], np.r_[M, tn], np.r_[C, tc], np.r_[Q, s.loc(tp)], np.r_[part, np.full(nt_, 4)]; n = len(P)
    flow = np.tile(V(0, .15, -1), (n, 1)); hd = part == 2; r = Q-V(0, -.50, -.06); flow[hd] = (r@s.R.T)[hd]; flow[part == 3] = (V(0, .1, 1)@s.R.T)+(Q[part == 3, 0, None]*V(.8, 0, 0))
    flow[part == 1] = V(0, -.25, -1)
    flow[part == 4] = td; flow += rng.randn(n, 3)*.16*np.linalg.norm(flow, axis=1, keepdims=True); flow -= np.sum(flow*M, 1)[:, None]*M; flow /= np.maximum(np.linalg.norm(flow, axis=1, keepdims=True), 1e-6)
    F = c["fur"]; ln = np.full(n, F); face = hd & (Q[:, 1] < -.12); dn = np.linalg.norm(Q-V(0, -.46, -.08), axis=1)
    ln[face] = F*np.clip(.22+dn[face]*1.6, .22, .9)*(.82 if name == "ferrero" else 1); ln[part == 3] = min(F*.55, .04); ln[part == 1] = np.minimum(F*.75, .06); ln[(part == 1) & (P[:, 2] < .16)] = .030
    ln[part == 4] = F*(1.5 if name == "euro" else 1.35) if name in ("ferrero", "euro") else F*(1.5 if name in ("ferrero", "euro") else .95)
    if name in ("ferrero", "euro"):                                   # cheek ruff and bib
        ruff = hd & (np.abs(Q[:, 0]) > .28) & (Q[:, 2] < .08); ln[ruff] = F*1.35
        if name == "ferrero": tuft = hd & (np.abs(Q[:, 0]) > .36) & (Q[:, 2] < .02) & (Q[:, 2] > -.34); ln[tuft] = F*1.05; flow[tuft] = np.stack([np.sign(Q[tuft, 0])*1.0, np.full(tuft.sum(), .10), np.full(tuft.sum(), -.50)], 1)@s.R.T+rng.randn(tuft.sum(), 3)*.10; flow[tuft] /= np.linalg.norm(flow[tuft], axis=1, keepdims=True)
        bib = (part == 0) & (P[:, 1] < -.05) & (P[:, 2] > .55); ln[bib] = F*(1.45 if name == "euro" else 1.3)
    ln *= rng.uniform(.65, 1.12, n); lift = np.where(part == 3, .35, .72 if name == "ferrero" else .55)[:, None]*(1.35 if ghost else 1); drop = V(0, 0, -.35 if name == "ferrero" else -.12)
    ws = np.linspace(0, 1, 5); pts = np.stack([P+ln[:, None]*(M*lift*(w_*(1-.35*w_))+flow*(w_*.45+.55*w_*w_)+drop*w_*w_*.5) for w_ in ws], 1); C = C*rng.uniform(.80, 1.18, n)[:, None]
    curves("fur", pts, np.array([.0046, .0044, .0038, .0026, .0007])*(1.15 if name == "ferrero" else 1), mat("hair", rough=.5, attr=True, hair=True), C)
    for e_, e2_ in s.beans.values():                                    # toe beans
        bm = mat("bean", lin("E58F92" if name == "highlow" else "7A5450" if name == "ferrero" else ("4A3538" if name == "chiro" else "6A4548")), .45, .2)
        for q_, z_ in ((e_+V(0, -.18, .02), 1), (e2_+V(0, -.155, 0), 1.05)):
            for dx, dz, r_ in ((0, -.028, .046), (-.062, .040, .024), (-.022, .066, .025), (.024, .066, .025), (.064, .040, .024)): mesh("bean", sv*V(r_*z_, .030, r_*.85*z_)+q_+V(dx*z_, .012*(r_ < .04), dz*z_), sf, bm)
    wc = lin({"highlow": "F0D2AC", "chiro": "E6E4E2", "euro": "B9A698", "ferrero": "F4E6D2"}[name]); er = np.random.RandomState(77); k = c["ear"]; E_ = []
    for sx in (-1, 1):
        for _ in range(170 if name == "ferrero" else 110):
            u = er.rand(); a = V(sx*(.215+.10*u*k+er.normal(0, .012)), -.075-.02*er.rand(), .27+.17*u*k); d = V(sx*(.55+er.normal(0, .15)), -.28+er.normal(0, .10), .75+er.normal(0, .15)); L_ = (.17 if name == "ferrero" else .12)*er.uniform(.5, 1.1)*k
            E_.append([a+d*L_*q_+V(sx*.03, 0, -.03)*q_*q_ for q_ in np.linspace(0, 1, 5)])
        for _ in range(26):
            a = V(sx*(.28+c["lean"]*k), .02, .25+.34*k)+er.normal(0, .010, 3); d = V(sx*.35, -.03, 1)+er.normal(0, .12, 3); E_.append([a+d*.075*q_ for q_ in np.linspace(-.3, 1, 5)])
    ec_ = np.array([wc*er.uniform(.85, 1.1) if i_ % (len(E_)//2) < len(E_)//2-26 else lin(c["dark"]) for i_ in range(len(E_))]); curves("earwisps", s.wld(np.array(E_)), np.linspace(.0032, .0006, 5), mat("wisp", rough=.5, attr=True), ec_)
    outfit(s, name)
    return s

def outfit(s, name):
    gold = mat("gold", lin("F2B632"), .22); gold.node_tree.nodes["Principled BSDF"].inputs["Metallic"].default_value = 1
    if name == "ferrero":                                               # crown
        k = 60; v = []; R_ = .165; T = V(0, .02, .375)
        for lv in range(2):
            for j in range(k): a = j/k*2*math.pi; z = 0 if lv == 0 else .075+.085*abs(((j/k*5) % 1)*2-1)**1.0; rr = R_*(1+.16*lv); v.append(T+V(rr*math.cos(a), rr*math.sin(a), z))
        o = mesh("crown", s.wld(np.array(v)), [(j, (j+1) % k, k+(j+1) % k, k+j) for j in range(k)], gold, smoothit=False); m = o.modifiers.new("t", "SOLIDIFY"); m.thickness = .018
        sv, sf = sphere(1, 24, 16)
        for j in range(5): a = j/5*2*math.pi; mesh("ball", s.wld(sv*.024+T+V(R_*1.17*math.cos(a), R_*1.17*math.sin(a), .172)), sf, gold)
        for j, h_ in enumerate(("D8324A", "3E8FE0", "D8324A")): a = -math.pi/2+(j-1)*.55; mesh("gem", s.wld(sv*V(.022, .022, .026)+T+V(R_*1.09*math.cos(a), R_*1.09*math.sin(a), .045)), sf, mat("gem", lin(h_), .1, 1))
    def onbody(x, z, off):                                               # point on the chest surface
        y = -1.0
        for _ in range(200):
            d = float((s.parts(V(x, y, z)[None])[0] if s.lie else s.sdf(V(x, y, z)[None]))[0])      # lying down: cloth follows the belly, not the paws
            if d < .003: break
            y += max(d*.7, .002)
        return V(x, y-off, z)
    if name == "chiro":                                                  # CEO: white collar and red tie
        red = mat("tie", lin("C4202F"), .45); wht = mat("collar", lin("F6F6F4"), .6); f = .075
        def patch(poly, off, m, th=.02):
            c = np.mean(poly, 0); n = 14; pts = []; fs = []
            P = np.array(poly, float); v = [onbody(*c, off)]; ring = []
            for q in (.5, 1.0):
                for i in range(len(P)):
                    for u in np.linspace(0, 1, n, endpoint=False): xz = c+(P[i]*(1-u)+P[(i+1) % len(P)]*u-c)*q; v.append(onbody(*xz, off))
            k = n*len(P); fs = [(0, 1+(j+1) % k, 1+j) for j in range(k)]+[(1+j, 1+(j+1) % k, 1+k+(j+1) % k, 1+k+j) for j in range(k)]
            o = mesh("cloth", v, fs, m); md = o.modifiers.new("t", "SOLIDIFY"); md.thickness = th; return o
        patch([(-.05, .995), (.05, .995), (.032, .925), (-.032, .925)], f+.035, red, .035); patch([(-.034, .93), (.034, .93), (.075, .62), (0, .545), (-.075, .62)], f, red)
        for sx in (-1, 1): patch([(sx*.03, 1.00), (sx*.24, 1.02), (sx*.17, .90)], f+.012, wht)
    if name == "euro":                                                   # pageant sash with words, shoulder to hip
        n = 60; m_ = 9; rows = []
        for u in np.linspace(0, 1, n):
            x = -.37+.94*u; z = 1.00-.60*u; rows.append([onbody(x+.052*w_, z+.082*w_, .092) for w_ in np.linspace(-1, 1, m_)])
        G_ = np.array(rows); from scipy.ndimage import gaussian_filter1d; G_ = gaussian_filter1d(gaussian_filter1d(G_, 3, axis=0, mode="nearest"), 1.2, axis=1, mode="nearest")
        v = G_.reshape(-1, 3); f_ = [(a*m_+b, a*m_+b+1, (a+1)*m_+b+1, (a+1)*m_+b) for a in range(n-1) for b in range(m_-1)]; o = mesh("sash", v, f_, mat("sash", lin("E8407A"), .35, .3)); m = o.modifiers.new("t", "SOLIDIFY"); m.thickness = .02; m.offset = 1
        for b in (0, m_-1): tube(G_[:, b], .011, gold)
        L_ = np.r_[0, np.cumsum(np.linalg.norm(np.diff(G_[:, m_//2], axis=0), axis=1))]; WID = np.linalg.norm(G_[n//2, -1]-G_[n//2, 0])
        fc = bpy.data.curves.new("txt", "FONT"); fc.body = "Miss Galaxy"; fc.font = bpy.data.fonts.load(FONT); fc.align_x = "CENTER"; fc.resolution_u = 6; fc.offset = .012; to = bpy.data.objects.new("txt", fc); bpy.context.collection.objects.link(to); bpy.context.view_layer.update()
        me = to.evaluated_get(bpy.context.evaluated_depsgraph_get()).to_mesh(); tv = np.array([w_.co[:] for w_ in me.vertices]); tf_ = [tuple(p.vertices) for p in me.polygons]
        k = L_[-1]*.80/(tv[:, 0].max()-tv[:, 0].min()); k = min(k, WID*.80/(tv[:, 1].max()-tv[:, 1].min())); S_ = L_[-1]*.5+(tv[:, 0]-(tv[:, 0].max()+tv[:, 0].min())/2)*k; H_ = (tv[:, 1]-(tv[:, 1].max()+tv[:, 1].min())/2)*k/WID+.5
        a = np.interp(S_, L_, np.arange(n)); b = np.clip(H_*(m_-1), 0, m_-1.001); a0 = np.minimum(a.astype(int), n-2); b0 = b.astype(int); fa, fb = (a-a0)[:, None], (b-b0)[:, None]
        p = G_[a0, b0]*(1-fa)*(1-fb)+G_[a0+1, b0]*fa*(1-fb)+G_[a0, b0+1]*(1-fa)*fb+G_[a0+1, b0+1]*fa*fb; to.hide_render = True
        o = mesh("words", p+V(0, -.030, .004), tf_, mat("words", (1, .97, .85), .4, emit=(.25, .22, .15)), smoothit=False)
    if name == "highlow":                                                # plaster on the cheek
        a = -.6; e1, e2 = V(math.cos(a), 0, math.sin(a)), V(-math.sin(a), 0, math.cos(a)); q0 = V(.285, 0, -.135); w = mat("plaster", lin("F6DDBE"), .6); pad = mat("pad", lin("E2B78C"), .7)
        def onhead(x, z, off):
            y = -.9
            for _ in range(200):
                d = float(s.sdf(s.wld(V(x, y, z)[None]))[0])
                if d < .003: break
                y += max(d*.7, .002)
            return V(x, y-off, z)
        def strip(hl, hw, off, m):
            nx = 16; ny = 5; v = []
            for j in range(ny):
                for i in range(nx): p = q0+e1*hl*(i/(nx-1)*2-1)+e2*hw*(j/(ny-1)*2-1)*(1-.35*max(0, abs(i/(nx-1)*2-1)-.8)/.2); v.append(onhead(p[0], p[2], off))
            o = mesh("pl", s.wld(np.array(v)), [(j*nx+i, j*nx+i+1, (j+1)*nx+i+1, (j+1)*nx+i) for j in range(ny-1) for i in range(nx-1)], m); md = o.modifiers.new("t", "SOLIDIFY"); md.thickness = .01
        strip(.082, .028, .040, w); strip(.026, .026, .047, pad)

def scene(size, samples, ghost, lens=93):
    sc = bpy.context.scene; sc.render.engine = "CYCLES"; sc.cycles.device = "CPU"; sc.cycles.samples = samples; sc.cycles.seed = 7; sc.cycles.use_denoising = True; sc.cycles.max_bounces = 5; sc.cycles.transparent_max_bounces = 4
    sc.render.film_transparent = True; sc.render.resolution_x = size; sc.render.resolution_y = size; sc.view_settings.view_transform = "Standard"; sc.view_settings.look = "None"; sc.render.image_settings.color_mode = "RGBA"
    cu = bpy.data.curves; sc.cycles_curves.shape = "RIBBONS"
    cam = bpy.data.cameras.new("c"); cam.lens = lens; o = bpy.data.objects.new("c", cam); bpy.context.collection.objects.link(o); sc.camera = o; aim(o, V(.18, -6.6, 1.55), V(.20, 0, 1.03))
    for loc, pw, sz, colr in ((V(-2.4, -3.2, 3.6), 260, 2.2, (1, .95, .88)), (V(3.0, -2.6, 1.4), 70, 3, (.85, .92, 1)), (V(1.6, 2.6, 3.2), 300, 1.5, (1, .93, .85)), (V(-2.6, 1.8, 2.0), 150, 1.5, (.9, .95, 1))):
        l = bpy.data.lights.new("l", "AREA"); l.energy = pw; l.size = sz; l.color = colr if not ghost else (.75, .55, 1); q = bpy.data.objects.new("l", l); bpy.context.collection.objects.link(q); aim(q, loc, V(0, 0, 1))
    w = bpy.data.worlds.new("w"); sc.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs[0].default_value = (.75, .82, .9, 1); w.node_tree.nodes["Background"].inputs[1].default_value = .42
def aim(o, loc, to):
    from mathutils import Vector
    o.location = loc; o.rotation_euler = (Vector(to)-Vector(loc)).to_track_quat("-Z", "Y").to_euler()

if __name__ == "__main__":
    a = sys.argv[1:]; bpy.ops.wm.read_factory_settings(use_empty=True)
    size = int(a[5]) if len(a) > 5 else 560; sm = int(a[6]) if len(a) > 6 else 64
    scene(size, sm, a[1] == "trick" and a[0] == "ferrero", 87 if a[0] == "ferrero" else 93); build(a[0], a[1], float(a[2]), float(a[3]))
    if a[1] in ("belly", "bite"):
        e = bpy.data.objects.new("turn", None); bpy.context.collection.objects.link(e)
        for o in list(bpy.data.objects):
            if o.type in ("MESH", "CURVES"): o.parent = e
        e.rotation_euler = (0, -math.radians(74), 0); e.location = (1.08, 0, .72); e.scale = (.93,)*3
    bpy.context.scene.render.filepath = a[4]; bpy.ops.render.render(write_still=True)
