# make_voice.py - speaks every line of Euro and Ferrero in a voice of their own -> app/res/raw/say_<cat>_<id>.ogg. Run by hand after changing their words (not part of build.sh; the results are kept).
# Base voices: VachanaTTS th_f_2 (MIT licence, huggingface.co/VIZINTZOR/VachanaTTS), then reshaped with the WORLD vocoder. pip install vachanatts pyworld soundfile faster-whisper
# usage: python make_voice.py build/shots/lines.txt [check]     lines.txt = "cat <tab> id <tab> words", written by the test everyLineCanBeReadAloud
import os, re, sys, numpy as np, pyworld, soundfile as sf
from scipy.signal import butter, sosfilt, resample_poly
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
from make_sounds import RAW, THEME, SR, encode, finish, rev, blip, cat, gap
TMP = os.environ.get("VOICE_TMP", "/tmp/cat_voice"); os.makedirs(TMP, exist_ok=True)
#            speaker    speed  pitch  melody (how far it swings)  throat (>1 = smaller person)
WHO = {"euro": ("th_f_2", .90, .98, 1.40, .98), "ferrero": ("th_f_2", .85, 1.42, 1.22, 1.16)}
def base(words, who):
    from vachanatts import TTS
    v, sp = WHO[who][:2]; p = os.path.join(TMP, "b.wav"); here = os.getcwd(); os.chdir(TMP)
    try: TTS(words, voice=v, output=p, speed=sp)
    finally: os.chdir(here)
    return sf.read(p)
def reshape(x, sr, who):
    _, _, up, swing, throat = WHO[who]; x = x.astype(float); f0, t = pyworld.harvest(x, sr, f0_floor=90, f0_ceil=500); s = pyworld.cheaptrick(x, f0, t, sr); a = pyworld.d4c(x, f0, t, sr)
    on = f0 > 0; mid = np.exp(np.mean(np.log(f0[on]))) if on.any() else 200; g = np.where(on, mid * up * (np.maximum(f0, 1) / mid) ** swing, 0)           # same Thai tones, drawn larger
    k = s.shape[1]; at = np.arange(k) / throat; lo = np.minimum(at.astype(int), k - 2); fr = at - lo
    warp = lambda m: m[:, lo] * (1 - fr) + m[:, lo + 1] * fr
    return pyworld.synthesize(np.minimum(g, 900), np.ascontiguousarray(np.exp(warp(np.log(s + 1e-16)))), np.ascontiguousarray(np.clip(warp(a), 0, 1)), sr)
def room(x, sr, taps, wet):
    out = np.concatenate([x, np.zeros(int(sr * .35))]); d = out.copy()
    for ms, v in taps: n = int(sr * ms / 1000); d[n:] += wet * v * out[:-n]
    return d
def speak(words, who):
    parts = [p for p in re.split(r"((?:บรื้น[ !]*)+)", words) if p.strip(" !,")] if who == "ferrero" else [words]; out = []
    for p in parts:
        if p.startswith("บรื้น"): out += [blip(130 + 20 * i) for i in range(max(1, p.count("บรื้น") - 1))] + [rev(.8, [(0, 60), (.5, 200), (.7, 185), (1, 60)], 4.0) if p.count("บรื้น") > 1 else blip(110)]; continue       # she really revs
        y, sr = base(p.strip(" ,").replace("แอออ้", "แอ อ้อ,") + (" " if len(p) > 12 else " , "), who); y = reshape(y, sr, who); y = np.trim_zeros(np.where(np.abs(y) < .004, 0, y))
        y = room(y, sr, [(43, .5), (97, .38), (151, .28), (223, .2), (307, .13)], .55) if who == "euro" else room(y, sr, [(23, .4), (61, .25)], .18)                                               # Euro on a pageant stage; Ferrero in a small room
        out.append(finish(resample_poly(y, SR, sr), who + "_"))
    out = [o / (np.sqrt(np.mean(o ** 2)) + 1e-9) * (.08 if p.startswith('บรื้น') else .15) for o, p in zip(out, parts)] if len(parts) > 1 else out     # words louder than the engine
    y = cat(*out); m = np.abs(y).max(); return y * min(1.0 if m <= .95 else .95 / m, 1.0) * (.9 / m if m < .9 else 1)
if __name__ == "__main__":
    rows = [l.rstrip("\n").split("\t") for l in open(sys.argv[1], encoding="utf-8")]; keep = set()
    for who, i, words in rows:
        n = f"say_{who}_{i}.ogg"; keep.add(n); p = os.path.join(RAW, n)
        if not os.path.exists(p): encode(speak(words, who), p, "-c:a", "libvorbis", "-q:a", "4")
    for f in os.listdir(RAW):
        if f.startswith("say_") and f not in keep: os.remove(os.path.join(RAW, f))
    print(len(keep), "spoken lines,", sum(os.path.getsize(os.path.join(RAW, f)) for f in keep) // 1024, "KB")
    if "check" in sys.argv:                                                      # let a speech recogniser listen: can the words still be understood?
        import subprocess; from faster_whisper import WhisperModel; m = WhisperModel("small", device="cpu", compute_type="int8"); import difflib; sc = {}
        for who, i, words in rows:
            d = np.frombuffer(subprocess.run(["ffmpeg", "-v", "error", "-i", os.path.join(RAW, f"say_{who}_{i}.ogg"), "-ac", "1", "-ar", "16000", "-f", "f32le", "-"], capture_output=True).stdout, "<f4")
            h = "".join(s.text for s in m.transcribe(d, language="th", beam_size=3)[0]); c = lambda z: re.sub(r"[^ก-๙]", "", z.replace("บรื้น", "")); r = difflib.SequenceMatcher(None, c(words), c(h)).ratio(); sc.setdefault(who, []).append(r); print(who, "%.2f" % r, words, "=>", h.strip())
        for w in sc: print(w, "mean likeness %.2f" % np.mean(sc[w]))
