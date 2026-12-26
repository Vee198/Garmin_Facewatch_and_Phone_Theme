# make_sounds.py - synthesises every cat sound (no recordings) -> app/res/raw/*.ogg and build/theme_sounds/*.mp3.  Needs numpy, scipy, ffmpeg.
# A voice = harmonics of a gliding pitch, shaped by three moving mouth resonances (formants), plus breath and roughness.
# To use a real recording instead: put <cat>_<kind>.wav in tools/voices/ and run again; it replaces the synthetic one.
import os, subprocess, sys, wave
import numpy as np
from scipy.signal import butter, sosfilt
SR = 32000; HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, "..")
RAW = os.path.join(ROOT, "app", "res", "raw"); THEME = os.path.join(ROOT, "build", "theme_sounds"); REAL = os.path.join(HERE, "voices")
rng = np.random.default_rng(4)
#      mouth shapes: three resonances in Hz (a cat's short throat puts them higher than ours)
M = dict(m=(420, 1500, 3300), i=(620, 3000, 4300), e=(900, 2500, 3900), ae=(1250, 2350, 3900), a=(1450, 2150, 3900), o=(850, 1450, 3500), u=(560, 1150, 3300))
def track(n, pts): t = np.linspace(0, 1, n); return np.interp(t, [p[0] for p in pts], [p[1] for p in pts])
def band(x, lo, hi): return sosfilt(butter(2, [lo, hi], "band", fs=SR, output="sos"), x)
def slow(n, hz): k = max(2, int(n / SR * hz) + 2); return np.interp(np.linspace(0, k - 1, n), np.arange(k), rng.normal(0, 1, k))
def voice(dur, f0, mouth, size=1.0, tilt=1.0, rough=0.0, breath=.05, vib=0.0, env=None, croak=0.0):
    """f0 = [(time 0..1, Hz)], mouth = [(time 0..1, shape)], size > 1 = bigger cat, tilt = softer when higher."""
    n = int(dur * SR); f = track(n, f0) * (1 + .010 * slow(n, 28) + vib * np.sin(2 * np.pi * 6.5 * np.arange(n) / SR)); ph = 2 * np.pi * np.cumsum(f) / SR
    F = [track(n, [(t, M[s][k] / size) for t, s in mouth]) for k in range(3)]; out = np.zeros(n)
    gain = lambda h: sum(a / (1 + ((h - c) / (bw * .5)) ** 2) for c, bw, a in ((F[0], 260, 1), (F[1], 380, .75), (F[2], 620, .40))) + .03
    for k in range(1, int(9000 / min(p[1] for p in f0)) + 1):
        h = f * k; out += np.sin(ph * k + rng.uniform(0, 6)) * gain(h) * k ** -tilt * (h < 9500)
    if rough: out *= 1 - rough * (.5 + .5 * np.sin(ph / 2 + 1.2 * slow(n, 40)))              # half-pitch beating = a screaming throat
    if croak: out *= 1 - croak * (.5 + .5 * np.sign(np.sin(2 * np.pi * 38 * np.arange(n) / SR + slow(n, 15))))
    out /= np.abs(out).max() + 1e-9; out += breath * 1.3 * band(rng.normal(0, 1, n), 1500, 7000) * track(n, [(0, .4), (.3, 1), (1, 1)])
    return out * track(n, env or [(0, 0), (.08, 1), (.7, .85), (1, 0)])
def gap(s): return np.zeros(int(s * SR))
def cat(*p): return np.concatenate(p)
def mix(*p): n = max(map(len, p)); return sum(np.pad(x, (0, n - len(x))) for x in p)
def purr(dur, rate=25, bright=1.0):
    """Two breaths, each a run of soft clicks; bright enough for a phone speaker, which plays little below 300 Hz."""
    n = int(dur * SR); t = np.arange(n) / SR; p = (t * rate * (1 + .02 * slow(n, 3))) % 1; clicks = np.exp(-p * 7)
    body = band(rng.normal(0, 1, n), 180, 900) + .5 * bright * band(rng.normal(0, 1, n), 700, 2400)
    b = np.abs(np.sin(np.pi * t / dur * max(1, round(dur / .75)))) ** .35
    return body * clicks * b
def rev(dur, pts, drive=3.0):
    """An engine: exhaust pulses whose rate follows pts, through a pipe, pushed until it growls. Ferrero's purr."""
    n = int(dur * SR); r = track(n, pts) * (1 + .015 * slow(n, 20)); ph = np.cumsum(r) / SR; p = ph % 1; load = r / max(q[1] for q in pts)
    beat = 1 + .35 * np.sin(np.pi * ph) + .2 * np.sin(np.pi * ph / 2)                        # uneven cylinders
    x = np.exp(-p * 5) * beat * (1 + .7 * rng.normal(0, 1, n)); x -= x.mean()
    y = band(x, 90, 420) + .9 * band(x, 420, 1100) + .55 * band(x, 1100, 3200) * load
    y = np.tanh(drive * y / (np.abs(y).max() + 1e-9)); return y * (.35 + .65 * load) * track(n, [(0, 0), (.02, 1), (.94, 1), (1, 0)])
def blip(top=150): return rev(.42, [(0, 45), (.35, top), (.55, top * .9), (1, 48)])
def hiss(dur, lo=2200): n = int(dur * SR); return band(rng.normal(0, 1, n), lo, 9000) * track(n, [(0, 0), (.06, 1), (.5, .7), (1, 0)])
def pow_():
    n = int(.22 * SR); t = np.arange(n) / SR
    return np.sin(2 * np.pi * np.cumsum(track(n, [(0, 420), (.3, 130), (1, 70)])) / SR) * np.exp(-t * 18) + 1.1 * band(rng.normal(0, 1, n), 500, 5000) * np.exp(-t * 45)
def scratch(k=9): return cat(*[band(rng.normal(0, 1, int(.085 * SR)), 1400 + 500 * (i % 2), 6000) * track(int(.085 * SR), [(0, 0), (.25, 1), (1, .05)]) for i in range(k)])
def crunch(): return cat(*[cat(band(rng.normal(0, 1, int(.06 * SR)), 900, 5500) * np.exp(-np.arange(int(.06 * SR)) / 500), gap(.05 + .03 * (i % 2))) for i in range(6)])

# ---- the four of them ----
def hi(dur, f, mouth, **k): return voice(dur, f, mouth, size=1.05, tilt=.9, breath=.05, **k)                         # Highlow: a cheeky lad, pitch flicks up at the end
def ch(dur, f, mouth, **k): return voice(dur, f, mouth, size=.98, tilt=.55, **{"rough": .55, "breath": .06, **k})     # Chiro: opens his mouth wide and screams
def eu(dur, f, mouth, **k): return voice(dur, f, mouth, size=1.32, tilt=1.35, **{"breath": .09, "croak": .30, **k})   # Euro: big soft body, tiny "ae" sounds
def fe(dur, f, mouth, **k): return voice(dur, f, mouth, size=.86, tilt=.8, **{"breath": .07, "vib": .025, **k})       # Ferrero: thin spoilt princess, "ae-aw"
AE = [(0, "e"), (.3, "ae"), (1, "ae")]; stop = [(0, 0), (.06, 1), (.55, .8), (.8, .1), (1, 0)]
def ae(f=340, d=.17): return eu(d, [(0, f * 1.12), (.4, f), (1, f * .72)], AE, env=stop)
def miaow(d, f): return ch(d, [(0, f * .8), (.18, f * 1.15), (.6, f * 1.05), (1, f * .62)], [(0, "m"), (.10, "i"), (.32, "a"), (.72, "a"), (1, "o")], env=[(0, 0), (.06, .8), (.2, 1), (.75, .95), (1, 0)])
def aeaw(d, f): return fe(d, [(0, f), (.28, f * 1.12), (.45, f * .86), (.7, f * 1.0), (1, f * .66)], [(0, "e"), (.3, "ae"), (.5, "o"), (1, "o")], env=[(0, 0), (.07, 1), (.42, .8), (.5, .55), (.62, .95), (1, 0)])
S = {
 "highlow_talk1": lambda: hi(.55, [(0, 520), (.3, 640), (.7, 600), (1, 820)], [(0, "m"), (.15, "i"), (.5, "ae"), (1, "e")]),
 "highlow_talk2": lambda: cat(hi(.20, [(0, 560), (1, 700)], [(0, "a"), (1, "ae")]), gap(.05), hi(.34, [(0, 700), (.5, 560), (1, 760)], [(0, "a"), (1, "o")])),
 "highlow_talk3": lambda: hi(.85, [(0, 380), (.5, 395), (1, 360)], [(0, "o"), (.5, "u"), (1, "m")], vib=.012),                                     # the monk hums a prayer
 "highlow_love":  lambda: mix(.55 * purr(1.5, 27), cat(gap(.25), .5 * hi(.4, [(0, 560), (1, 720)], [(0, "m"), (1, "i")]))),
 "highlow_laugh": lambda: cat(*[cat(hi(.12, [(0, 760 - 40 * i), (1, 620 - 40 * i)], [(0, "a"), (1, "ae")]), gap(.045)) for i in range(5)]),
 "highlow_bite":  lambda: cat(hi(.16, [(0, 420), (1, 760)], [(0, "a"), (1, "m")], rough=.5), .8 * crunch()[:int(.22 * SR)]),
 "highlow_angry": lambda: cat(hi(.30, [(0, 480), (.4, 900), (1, 700)], [(0, "a"), (1, "a")], rough=.6), .8 * pow_()),                                # "ha!" and the punch lands
 "highlow_sad":   lambda: hi(.95, [(0, 720), (.4, 640), (1, 380)], [(0, "m"), (.3, "i"), (1, "u")], vib=.03),
 "chiro_talk1": lambda: miaow(1.05, 560),
 "chiro_talk2": lambda: cat(miaow(.32, 600), gap(.04), miaow(.26, 660), gap(.04), miaow(.30, 590), gap(.04), miaow(.55, 700)),                       # talks too much
 "chiro_talk3": lambda: cat(ch(.22, [(0, 330), (1, 290)], [(0, "m"), (1, "m")], rough=.3), gap(.12), miaow(1.25, 720)),                              # "hm." ... then the scream
 "chiro_love":  lambda: mix(.6 * purr(1.5, 24), cat(gap(.4), .35 * ch(.3, [(0, 420), (1, 380)], [(0, "m"), (1, "m")], rough=.1))),
 "chiro_laugh": lambda: cat(*[cat(ch(.14, [(0, 640), (1, 520)], [(0, "e"), (1, "a")], rough=.35), gap(.05)) for _ in range(4)]),
 "chiro_bite":  lambda: cat(ch(.24, [(0, 500), (1, 820)], [(0, "a"), (1, "ae")]), .8 * crunch()[:int(.22 * SR)]),
 "chiro_angry": lambda: mix(ch(.95, [(0, 620), (.3, 860), (.8, 800), (1, 560)], [(0, "a"), (1, "a")], rough=.75), .35 * hiss(.95)),
 "chiro_sad":   lambda: ch(.8, [(0, 560), (1, 340)], [(0, "i"), (1, "o")], rough=.2),
 "chiro_scratch": lambda: cat(.8 * scratch(12), gap(.05), .5 * ch(.25, [(0, 420), (1, 360)], [(0, "m"), (1, "m")], rough=.1)),
 "euro_talk1": lambda: ae(),
 "euro_talk2": lambda: cat(ae(345), gap(.12), ae(330)),
 "euro_talk3": lambda: cat(ae(320, .15), gap(.10), ae(345, .15), gap(.10), ae(365, .24)),
 "euro_love":  lambda: mix(.8 * purr(1.9, 21, .6), cat(gap(.30), .55 * ae(330), gap(.45), .55 * ae(350))),
 "euro_laugh": lambda: cat(*[cat(ae(390 + 15 * i, .11), gap(.06)) for i in range(5)]),
 "euro_bite":  lambda: cat(ae(400, .2), .7 * crunch()[:int(.2 * SR)]),
 "euro_angry": lambda: cat(ae(300, .22), gap(.05), eu(.45, [(0, 330), (.3, 360), (1, 240)], AE, croak=.55)),
 "euro_sad":   lambda: eu(.6, [(0, 380), (1, 250)], [(0, "ae"), (1, "e")], croak=.4),
 "ferrero_talk1": lambda: aeaw(.75, 780),
 "ferrero_talk2": lambda: cat(aeaw(.5, 720), gap(.06), aeaw(.95, 860)),
 "ferrero_talk3": lambda: fe(1.0, [(0, 640), (.5, 900), (1, 560)], [(0, "u"), (.5, "o"), (1, "u")], vib=.06, breath=.14),                            # the ghost
 "ferrero_love":  lambda: cat(blip(120), blip(140), rev(.75, [(0, 48), (.4, 62), (1, 50)])),                                                          # her purr is an engine
 "ferrero_laugh": lambda: cat(*[cat(fe(.13, [(0, 900 - 50 * i), (1, 760 - 50 * i)], [(0, "ae"), (1, "o")]), gap(.05)) for i in range(4)]),
 "ferrero_bite":  lambda: cat(blip(170)[:int(.3 * SR)], .8 * crunch()[:int(.2 * SR)]),
 "ferrero_angry": lambda: cat(fe(.35, [(0, 760), (.5, 1020), (1, 880)], [(0, "ae"), (1, "ae")], rough=.6), .8 * hiss(.45)),
 "ferrero_sad":   lambda: aeaw(1.0, 640),
 "ferrero_rev":   lambda: cat(blip(130), blip(150), blip(170), rev(1.0, [(0, 60), (.55, 215), (.7, 200), (1, 60)], 4.0)),                              # brrrn brrrn brrrn brrrrrrn
 "pow": pow_, "crunch": crunch,
}
LOUD = {"euro": .12, "highlow": .155, "chiro": .20, "ferrero": .155}                     # average level: Euro soft, Chiro too loud, like at home
def finish(x, name):
    x = sosfilt(butter(2, 140, "high", fs=SR, output="sos"), x); e = int(.006 * SR); x[-e:] *= np.linspace(1, 0, e)
    on = np.abs(x) > .05 * np.abs(x).max(); x *= LOUD.get(name.split("_")[0], .16) / (np.sqrt(np.mean(x[on] ** 2)) + 1e-9)
    return np.where(np.abs(x) > .6, np.sign(x) * (.6 + .35 * np.tanh((np.abs(x) - .6) / .35)), x)                    # soft ceiling, never clips
def wav(x, path):
    with wave.open(path, "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
def encode(x, out, *codec): wav(x, out + ".wav"); subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", out + ".wav", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", *codec, out], check=True); os.remove(out + ".wav")
def get(name):
    p = os.path.join(REAL, name + ".wav")
    if not os.path.exists(p): return finish(S[name](), name)
    d = subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"], check=True, capture_output=True).stdout
    return finish(np.frombuffer(d, "<f4").astype(float), name)
if __name__ == "__main__":
    os.makedirs(RAW, exist_ok=True); os.makedirs(THEME, exist_ok=True); made = {}
    for n in S: made[n] = get(n); encode(made[n], os.path.join(RAW, n + ".ogg"), "-c:a", "libvorbis", "-q:a", "4")
    g = made.get
    NOTIFY = {"highlow": cat(g("highlow_talk2")), "chiro": g("chiro_talk1"), "euro": g("euro_talk2"), "ferrero": cat(blip(150) * .5, gap(.02), g("ferrero_talk1"))}
    ALARM = {"highlow": [("highlow_talk1", .5), ("highlow_talk2", .4), ("highlow_angry", .5), ("highlow_angry", .7)], "chiro": [("chiro_talk1", .5), ("chiro_talk2", .4), ("chiro_talk3", .5), ("chiro_angry", .6)],
             "euro": [("euro_talk2", .6), ("euro_talk3", .5), ("euro_talk3", .4), ("euro_laugh", .7)], "ferrero": [("ferrero_rev", .3), ("ferrero_talk1", .4), ("ferrero_rev", .3), ("ferrero_talk2", .6)]}
    for c in NOTIFY:
        one = cat(*[cat(g(n), gap(s)) for n, s in ALARM[c]]); k = int(np.ceil(20 * SR / len(one))); al = cat(*[one] * k) * np.minimum(1, .35 + np.arange(len(one) * k) / (8 * SR))       # about 20 s, starts soft, full after 5 s
        for kind, x in (("notify", NOTIFY[c]), ("alarm", al)): encode(x, os.path.join(RAW, f"{kind}_{c}.ogg"), "-c:a", "libvorbis", "-q:a", "4"); encode(x, os.path.join(THEME, f"{kind}_{c}.mp3"), "-c:a", "libmp3lame", "-b:a", "128k")
    print(len(os.listdir(RAW)), "sounds,", sum(os.path.getsize(os.path.join(RAW, f)) for f in os.listdir(RAW)) // 1024, "KB")
