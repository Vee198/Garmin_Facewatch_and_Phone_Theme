# make_widget_art.py - crops the 3D renders (tools/cat3d) to 480 px WebP and writes the widget layouts.
# The renders are kept in tools/cat3d/renders so a normal build does not need Blender.
import os
from PIL import Image
H = os.path.dirname(os.path.abspath(__file__)); SRC = os.path.join(H, "cat3d", "renders"); RES = os.path.join(H, "..", "app", "res")
CATS = ("highlow", "chiro", "euro", "ferrero"); SHOTS = ("t0", "t1", "t2", "t3", "t4", "half", "shut", "trick0", "trick1", "pet0", "pet1", "belly0", "belly1", "bite0", "bite1", "lookl", "lookr", "looku")
STEP = 150                                                                     # ms per picture
LOOP = "t2 t3 t4 t4 t3 t2 t1 t0 t0 t1 t2 t3 t4 t4 t3 t2 half shut half t2 t1 t0 t0 t1".split()    # tail swing, one blink every 3.6 s
A = 'xmlns:android="http://schemas.android.com/apk/res/android"'; FILL = 'android:layout_width="match_parent" android:layout_height="match_parent"'
def flip(c, names, ms):
    return '  <ViewFlipper %s android:layout_marginTop="%%s" android:autoStart="true" android:flipInterval="%d" android:measureAllChildren="false">\n%s  </ViewFlipper>\n' % (FILL, ms, "".join('    <ImageView %s android:scaleType="fitEnd" android:src="@drawable/w_%s_%s"/>\n' % (FILL, c, n) for n in names))
def text(i, size, style): return '  <TextView android:id="@+id/%s" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="%s" android:maxLines="2" android:gravity="center" android:textStyle="bold" android:textSize="%s" %s/>\n' % (i, "top|center_horizontal", size, style)
def zones(lying):                                                               # invisible touch areas, same split as Tease.zone()
    if lying: x = '  <LinearLayout %s android:orientation="horizontal">\n' % FILL+"".join('    <TextView android:id="@+id/%s" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="%d"/>\n' % q for q in (("head", 42), ("belly", 56), ("paw", 1), ("tail", 1)))+"  </LinearLayout>\n"; return x
    v = lambda i, w: '      <TextView android:id="@+id/%s" android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="%d"/>\n' % (i, w)
    return ('  <LinearLayout %s android:orientation="horizontal">\n    <LinearLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="74" android:orientation="vertical">\n' % FILL+v("head", 52)+v("belly", 34)+v("paw", 14)
            +'    </LinearLayout>\n    <TextView android:id="@+id/tail" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="26"/>\n  </LinearLayout>\n')
for c in CATS:
    ims = {n: Image.open(os.path.join(SRC, "%s_%s.webp" % (c, n))).convert("RGBA").resize((600, 600), Image.LANCZOS) for n in SHOTS}
    b = [im.getchannel("A").point(lambda v: 255 if v > 20 else 0).getbbox() for im in ims.values()]; x0, y0, x1, y1 = min(q[0] for q in b), min(q[1] for q in b), max(q[2] for q in b), max(q[3] for q in b)
    s = max(x1-x0, y1-y0); x0 = (x0+x1-s)//2; y0 = y1-s                         # square, feet on the bottom edge
    for n, im in ims.items(): im.crop((x0, y0, x0+s, y0+s)).resize((480, 480), Image.LANCZOS).save(os.path.join(RES, "drawable-nodpi", "w_%s_%s.webp" % (c, n)), "WEBP", quality=88, method=6)
    head = '<?xml version="1.0" encoding="utf-8"?>\n<!-- written by tools/make_widget_art.py -->\n<FrameLayout %s android:id="@+id/cat" %s>\n' % (A, FILL)
    bubble = text("say", "13sp", 'android:textColor="#3A2A33" android:background="@drawable/bubble" android:paddingLeft="10dp" android:paddingRight="10dp" android:paddingTop="4dp" android:paddingBottom="4dp"')
    W = lambda k, body: open(os.path.join(RES, "layout", "widget_%s_%s.xml" % (c, k)), "w").write(head+body+zones(k in ("belly", "bite"))+"</FrameLayout>\n")
    W("awake", flip(c, LOOP, STEP) % "0dp"); 
    for k, ms in (("trick", 350), ("pet", 500), ("belly", 250), ("bite", 160)): W(k, flip(c, (k+"0", k+"1"), ms) % "28dp"+bubble)
    z = "".join('    <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="end" android:text="%s" android:textColor="#FFFFFF" android:textStyle="bold" android:textSize="18sp" android:shadowColor="#3A2A33" android:shadowRadius="4"/>\n' % t for t in ("z", "z z", "z z Z"))
    W("sleep", '  <ImageView %s android:scaleType="fitEnd" android:src="@drawable/w_%s_shut"/>\n  <ViewFlipper android:layout_width="64dp" android:layout_height="wrap_content" android:layout_gravity="top|end" android:layout_marginTop="8dp" android:autoStart="true" android:flipInterval="900">\n%s  </ViewFlipper>\n' % (FILL, c, z))
    open(os.path.join(RES, "xml", "widget_%s.xml" % c), "w").write('<?xml version="1.0" encoding="utf-8"?>\n<appwidget-provider %s android:minWidth="110dp" android:minHeight="110dp" android:minResizeWidth="60dp" android:minResizeHeight="60dp" android:targetCellWidth="2" android:targetCellHeight="2" android:resizeMode="horizontal|vertical" android:widgetCategory="home_screen" android:updatePeriodMillis="1800000" android:initialLayout="@layout/widget_%s_awake" android:previewImage="@drawable/w_%s_t2"/>\n' % (A, c, c))
