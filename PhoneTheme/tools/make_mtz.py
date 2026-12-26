# make_mtz.py - packs the HyperOS/MIUI theme. An .mtz is a plain zip: description.xml, wallpaper/, preview/, and "icons" (a zip without extension).
import io, os, zipfile
from PIL import Image
from make_icons import APPS, icon, frame, HERE, RES
ROOT = os.path.join(HERE, ".."); SHOT = os.path.join(ROOT, "build", "shots"); DR = os.path.join(RES, "drawable-nodpi")
WHEN = (2026, 12, 24, 0, 0, 0)
def add(z, name, data): i = zipfile.ZipInfo(name, WHEN); i.compress_type = zipfile.ZIP_STORED; i.external_attr = 0o644 << 16; z.writestr(i, data)
def png(p): return open(os.path.join(DR, p + ".png"), "rb").read()
def jpg(im): b = io.BytesIO(); im.convert("RGB").save(b, "JPEG", quality=92, subsampling=0); return b.getvalue()
XML = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n'
ic = io.BytesIO()
with zipfile.ZipFile(ic, "w") as z:
    add(z, "transform_config.xml", XML + '<IconTransform>\n  <ScaleX value="0.60"/>\n  <ScaleY value="0.60"/>\n</IconTransform>\n')
    d = "res/drawable-xxhdpi/"
    add(z, d+"icon_pattern.png", png("frame_highlow")); add(z, d+"icon_mask.png", png("frame_mask")); add(z, d+"icon_border.png", png("frame_upon"))
    seen = set()
    for g, names in APPS.items():
        for n in names:
            for part in n.split("/"):                      # package name and activity name, both spellings are used by HyperOS
                if part in seen: continue
                seen.add(part); add(z, d+part+".png", png("ic_"+g))
desc = XML + "<MIUI-Theme>\n  <version>1.0</version>\n  <uiVersion>15</uiVersion>\n  <author>Vee</author>\n  <designer>Vee</designer>\n  <title>CatTheme</title>\n  <description>Highlow, Chiro, Euro and Ferrero</description>\n</MIUI-Theme>\n"
home, lock = (Image.open(os.path.join(SHOT, n)).convert("RGB") for n in ("mtz_home.png", "mtz_lock.png"))
sheet = Image.new("RGB", (1280, 2772), (0xDD, 0xF1, 0xF7))
for i, g in enumerate(list(APPS)[:28]):
    im = Image.open(os.path.join(DR, "ic_%s.png" % g)).convert("RGBA"); sheet.paste(im, (70 + i % 4 * 316, 180 + i // 4 * 340), im)
out = os.path.join(ROOT, "app", "assets", "CatTheme.mtz")
with zipfile.ZipFile(out, "w") as z:
    add(z, "description.xml", desc); add(z, "icons", ic.getvalue())
    add(z, "wallpaper/default_wallpaper.jpg", jpg(home)); add(z, "wallpaper/default_lock_wallpaper.jpg", jpg(lock))
    snd = lambda n: open(os.path.join(ROOT, "build", "theme_sounds", n + ".mp3"), "rb").read()
    import subprocess
    row = [l.rstrip("\n").split("\t") for l in open(os.path.join(SHOT, "lines.txt"), encoding="utf-8")]; own = next(i for c, i, t in row if c == "euro" and "มีข้อความ" in t)
    add(z, "ringtones/notification.mp3", subprocess.run(["ffmpeg", "-v", "error", "-i", os.path.join(RES, "raw", "say_euro_%s.ogg" % own), "-map_metadata", "-1", "-c:a", "libmp3lame", "-b:a", "128k", "-f", "mp3", "-"], check=True, capture_output=True).stdout)
    add(z, "ringtones/alarm.mp3", snd("alarm_chiro"))        # Euro says there is a message, Chiro wakes you. Folder names as in older MIUI themes; not in Xiaomi's current guide, so untested
    s = lambda im: im.resize((720, 1559), Image.LANCZOS)
    for n, im in (("preview_launcher_0", home), ("preview_lockscreen_0", lock), ("preview_icons_0", sheet), ("preview_cover_0", home)): add(z, "preview/%s.jpg" % n, jpg(s(im)))
print("CatTheme.mtz", os.path.getsize(out), "bytes,", len(seen), "icon names")
