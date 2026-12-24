# make_icons.py - cat-head icons for the HyperOS theme (.mtz) and for launchers that read icon packs (appfilter.xml).
# Every icon is 32 x 32 art px, saved at 6x = 192 px. The glyphs are our own generic drawings, not brand logos.
import os
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, "..", "app", "res"); OUT = os.path.join(RES, "drawable-nodpi")
rgb = lambda h: tuple(int(h[i:i+2], 16) for i in (0, 2, 4)); LINE = "3A2A33"; N = 32; Z = 6
COAT = {  # coat, shade, inner ear, stripe
 "highlow": ("E99C45","CB7C2E","F7C9A0","A2521C"), "chiro": ("A9AEB6","858B95","F2A9B0","30333A"),
 "euro": ("F3EADB","D6C8B5","F7B7C4","32292A"),    "ferrero": ("DDAF6C","BE8A4E","F7C9A0","6B4F3A")}
C = {"#":LINE,"w":"FFFFFF","r":"F0506E","y":"FFC93C","b":"4FA8E8","l":"A9DBFF","g":"5FBF77","o":"F0933A","p":"FFA9BC","v":"9A7BC9","k":"5A5660","s":"C9CCD6"}
G = {  # 16 wide x 14 high
"phone":["","...##...........","..#gg#..........",".#gggg#.........",".#gggg#.........",".#ggg#..........","..#gg#..........","..#ggg#...##....","...#ggg#.#gg#...","....#ggg#gggg#..",".....#ggggggg#..","......##gggg#...","........####...."],
"message":["","..############..",".#wwwwwwwwwwww#.",".#wwwwwwwwwwww#.",".#wwbbwbbwbbww#.",".#wwbbwbbwbbww#.",".#wwwwwwwwwwww#.",".#wwwwwwwwwwww#.","..####ww######..","....#www#.......","....#ww#........","....###........."],
"contacts":["",".....######.....","....#pppppp#....","....#pppppp#....","....#pppppp#....","....#pppppp#....",".....######.....","...##bbbbbb##...","..#bbbbbbbbbb#..",".#bbbbbbbbbbbb#.",".#bbbbbbbbbbbb#.",".##############."],
"camera":["",".....######.....","....#kkkkkk#....",".##############.",".#ssss####sss#y#",".#sss#bbbb#sss#.",".#ss#bllbbb#ss#.",".#ss#blbbbb#ss#.",".#ss#bbbbbb#ss#.",".#sss#bbbb#sss#.",".#ssss####ssss#.",".##############."],
"gallery":["",".##############.",".#llllllllllll#.",".#lyyllllllllll#",".#lyylllllglll#.",".#lllllllgggll#.",".#llglllgggggl#.",".#lgggggggggggg#",".#gggggggggggg#.",".#gggggggggggg#.",".##############."],
"settings":["","......####......","..##..#ss#..##..",".#ss##ssss##ss#.",".#ssssssssssss#.","..#sss####sss#..",".##ss#wwww#ss##.","#sssss#wwww#sss#",".##ss#wwww#ss##.","..#sss####sss#..",".#ssssssssssss#.",".#ss##ssss##ss#.","..##..#ss#..##..","......####......"],
"clock":[".....######.....","...##wwwwww##...","..#wwww##wwww#..",".#wwwww##wwwww#.",".#wwwww##wwwww#.","#wwwwww##wwwwww#","#wwwwww##wwwwww#","#wwwwww#####www#","#wwwwwww####www#",".#wwwwwwwwwwww#.",".#wwwwwwwwwwww#.","..#wwwwrrwwww#..","...##wwwwww##...",".....######....."],
"calendar":["","...##......##...",".##############.",".#rrrrrrrrrrrr#.",".#rrrrrrrrrrrr#.",".##############.",".#wwwwwwwwwwww#.",".#wkkwkkwkkwww#.",".#wwwwwwwwwwww#.",".#wkkwkkwrrwww#.",".#wwwwwwwrrwww#.",".#wwwwwwwwwwww#.",".##############."],
"calculator":["..############..","..#kkkkkkkkkk#..","..#kllllllllk#..","..#kllllllllk#..","..#kkkkkkkkkk#..","..#kwwkwwkook#..","..#kwwkwwkook#..","..#kkkkkkkkkk#..","..#kwwkwwkook#..","..#kwwkwwkook#..","..#kkkkkkkkkk#..","..############.."],
"browser":[".....######.....","...##bbggbb##...","..#bbbggggbbb#..",".#bbbbgggbbbbb#.",".#ggbbbgbbbbbb#.","#gggbbbbbbbbggb#","#ggggbbbbbbgggg#","#ggggbbbbbggggg#","#bgggbbbbbbgggb#",".#bggbbbbbbggb#.",".#bbbbggbbbgbb#.","..#bbgggbbbbb#..","...##bbbbbb##...",".....######....."],
"files":["","..#####.........",".#yyyyy#........",".#yyyyyy#######.",".#yyyyyyyyyyyy#.",".##############.",".#yyyyyyyyyyyy#.",".#yyyyyyyyyyyy#.",".#yyyyyyyyyyyy#.",".#yyyyyyyyyyyy#.",".#yyyyyyyyyyyy#.",".##############."],
"notes":["..###########...","..#yyyyyyyyy#...","..###########...","..#wwwwwwwww#.##","..#wkkkkkkww##o#","..#wwwwwwwww#oo#","..#wkkkkkww#oo#.","..#wwwwwww#oo#..","..#wkkkkw#oo#...","..#wwwwww#p#....","..#wwwwww##w#...","..#wwwwwwwww#...","..###########..."],
"music":["......########..","......#vvvvvv#..","......#vvvvvv#..","......########..","......#....#.#..","......#....#.#..","......#....#.#..","......#....#.#..","...####.####.#..","..#vvv##vvvv##..",".#vvvv#vvvvv#...",".#vvv##vvvv#....","..###..####....."],
"weather":["","....#..#........","..#.####........","...#yyyy####....",".##yyyy#wwww#...","...#yy#wwwwww#..",".##yy##wwwwww##.","...##wwwwwwwwww#","..#wwwwwwwwwwww#","..#wwwwwwwwwwww#","...############.","....b...b...b...","...b...b...b...."],
"mail":["","",".##############.",".##wwwwwwwwww##.",".#w#wwwwwwww#w#.",".#ww#wwwwww#ww#.",".#www#wwww#www#.",".#wwww#rr#wwww#.",".#www#wrrw#www#.",".#ww#wwwwww#ww#.",".##wwwwwwwwww##.",".##############."],
"maps":[".....######.....","....#rrrrrr#....","...#rrrrrrrr#...","...#rrr##rrr#...","...#rr#ww#rr#...","...#rr#ww#rr#...","...#rrr##rrr#...","....#rrrrrr#....",".....#rrrr#.....","......#rr#......","..#####rr#####..",".#ggggg##ggggg#.","..############.."],
"store":[".....######.....","....#......#....","..############..","..#gggggggggg#..","..#gggggggggg#..","..#ggwwgggggg#..","..#ggwwwwgggg#..","..#ggwwwwwwgg#..","..#ggwwwwgggg#..","..#ggwwgggggg#..","..#gggggggggg#..","..#gggggggggg#..","..############.."],
"video":["",".##############.",".#w#kkkkkkkk#w#.",".###kkkkkkkk###.",".#w#kkwwkkkk#w#.",".###kkwwwwkk###.",".#w#kkwwwwkk#w#.",".###kkwwkkkk###.",".#w#kkkkkkkk#w#.",".##############."],
"security":[".......##.......",".....##gg##.....","..###gggggg###..","..#gggggggggg#..","..#gggggggwwg#..","..#ggggggwwgg#..","..#gwwggwwggg#..","..#ggwwwwgggg#..","...#ggwwgggg#...","...#gggggggg#...","....#gggggg#....",".....##gg##.....",".......##......."],
"themes":["............###.","...........#oo#.","..........#oo#..","...####..#oo#...","..#rrrr##oo#....",".#rrrrrr##b##...",".#rrwwrr#bbbb#..",".#wwwwwww#bb#...",".#wwyywwggw#....",".#wwyywwggww#...","..#wwwwwwwww#...","...##wwwww##....",".....#####......"],
"recorder":["......####......",".....#rrrr#.....",".....#rwrr#.....",".....#rwrr#.....",".....#rrrr#.....","...#.#rrrr#.#...","...#.#rrrr#.#...","...#..####..#...","....#......#....",".....######.....",".......##.......",".......##.......","....########...."],
"compass":[".....######.....","...##wwwwww##...","..#wwwwwwwww##..",".#wwwwwwwwrrw#..",".#wwwwwwrrrwww#.","#wwwwwwrrrwwwww#","#wwwwww##rwwwww#","#wwwwwb##wwwwww#","#wwwwbbbwwwwwww#",".#wwbbbwwwwwww#.",".#wbbwwwwwwwww#.","..#wwwwwwwwww#..","...##wwwwww##...",".....######....."],
"download":["......####......","......#gg#......","......#gg#......","......#gg#......","...####gg####...","...#gggggggg#...","....#gggggg#....",".....#gggg#.....","......#gg#......",".##....##....##.",".#s##########s#.",".#ssssssssssss#.",".##############."],
"scanner":[".####......####.",".#............#.",".#............#.",".#..##.##.##..#.",".#..##.##.##..#.","....##.##.##....","rrrrrrrrrrrrrrrr","....##.##.##....",".#..##.##.##..#.",".#..##.##.##..#.",".#............#.",".#............#.",".####......####."],
"remote":[".....######.....",".....#krrk#.....",".....#kkkk#.....",".....#wkkw#.....",".....#kkkk#.....",".....#wkkw#.....",".....#kkkk#.....",".....#wkkw#.....",".....#kkkk#.....",".....#kbbk#.....",".....#kkkk#.....",".....######....."],
"health":["","..###....###....",".#rrr#..#rrr#...","#rwwrr##rrrrr#..","#rwrrrrrrrrrr#..","#rrrrwrrrrrrr#..","wwwwwrwrwwwwwwww","#rrrrrwwrrrrr#..",".#rrrrwrrrrr#...","..#rrrrrrrr#....","...#rrrrrr#.....","....#rrrr#......",".....#rr#.......","......##........"],
"cloud":["","",".....####.......","....#wwww##.....","...#wwwwwww#....","..##wwwwwwww##..",".#wwwwwwwwwwww#.","#wwwwwwwwwwwwww#","#wwwwwwwwwwwwww#",".#llllllllllll#.","..############.."],
"wallet":["","...########.....","..#gggggggg#....",".#############..",".#oooooooooooo#.",".#oooooooooooo#.",".#ooooooo######.",".#ooooooo#yy#o#.",".#ooooooo######.",".#oooooooooooo#.",".#oooooooooooo#.",".##############."],
"watch":[".....######.....",".....#kkkk#.....","....########....","...#kkkkkkkk#...","..#kkkkkkkkkk#..","..#kk#kkkk#kk###","..#kk#kkkk#kk#..","..#kkkkppkkkk###","..#kkkkkkkkkk#..","...#kkkkkkkk#...","....########....",".....#kkkk#.....",".....######....."],
"cat":["",".##..........##.",".#o#........#o#.",".#oo########oo#.",".#oooooooooooo#.",".#oo##oooo##oo#.",".#oo#wooo##woo#.",".#oo##oooo##oo#.",".#ooooooppoooo#.",".#pooo#oo#ooop#.",".#oooooooooooo#.","..############.."],
}
# app -> glyph. First name is the package; the names after it are launcher activities used by some Xiaomi builds.
APPS = {
 "phone":["com.android.contacts","com.android.contacts.activities.TwelveKeyDialer","com.google.android.dialer/com.google.android.dialer.extensions.GoogleDialtactsActivity"],
 "contacts":["com.android.contacts.activities.PeopleActivity","com.google.android.contacts/com.android.contacts.activities.PeopleActivity"],
 "message":["com.android.mms","com.google.android.apps.messaging/com.google.android.apps.messaging.ui.ConversationListActivity"],
 "camera":["com.android.camera/com.android.camera.Camera"],
 "gallery":["com.miui.gallery/com.miui.gallery.activity.HomePageActivity","com.google.android.apps.photos/com.google.android.apps.photos.home.HomeActivity"],
 "settings":["com.android.settings/com.android.settings.MainSettings"],
 "clock":["com.android.deskclock/com.android.deskclock.DeskClockTabActivity"],
 "calendar":["com.google.android.calendar/com.android.calendar.AllInOneActivity","com.xiaomi.calendar/com.android.calendar.homepage.AllInOneActivity","com.android.calendar"],
 "calculator":["com.miui.calculator/com.miui.calculator.cal.CalculatorActivity","com.google.android.calculator/com.android.calculator2.Calculator"],
 "browser":["com.android.chrome/com.google.android.apps.chrome.Main","com.mi.globalbrowser","com.android.browser"],
 "files":["com.mi.android.globalFileexplorer/com.android.fileexplorer.FileExplorerTabActivity","com.google.android.apps.nbu.files","com.android.fileexplorer"],
 "notes":["com.miui.notes/com.miui.notes.ui.NotesListActivity"], "music":["com.miui.player"],
 "weather":["com.miui.weather2/com.miui.weather2.ActivityWeatherMain"], "mail":["com.google.android.gm/com.google.android.gm.ConversationListActivityGmail"],
 "maps":["com.google.android.apps.maps/com.google.android.maps.MapsActivity"], "store":["com.android.vending/com.android.vending.AssetBrowserActivity","com.xiaomi.mipicks","com.xiaomi.discover"],
 "video":["com.miui.videoplayer","com.miui.video"], "security":["com.miui.securitycenter/com.miui.securityscan.MainActivity"],
 "themes":["com.android.thememanager/com.android.thememanager.ThemeResourceTabActivity"], "recorder":["com.android.soundrecorder/com.android.soundrecorder.SoundRecorder"],
 "compass":["com.miui.compass/com.miui.compass.CompassActivity"], "download":["com.android.providers.downloads.ui"], "scanner":["com.xiaomi.scanner"],
 "remote":["com.duokan.phone.remotecontroller"], "health":["com.mi.health"], "cloud":["com.miui.cloudservice"], "wallet":["com.google.android.apps.walletnfcrel"],
 "watch":["com.garmin.android.apps.connectmobile"], "cat":["com.veerachai.cattheme/com.veerachai.cattheme.MainActivity"]}
yy, xx = np.mgrid[0:N, 0:N].astype(float)
def sq(x0, y0, x1, y1, r):
    cx = np.clip(xx, x0+r, x1-r); cy = np.clip(yy, y0+r, y1-r); return (xx-cx)**2 + (yy-cy)**2 <= r*r+.5
def tri(ax, ay, hw, h, lean): return (yy >= ay) & (yy <= ay+h) & (np.abs(xx-(ax+lean*(yy-ay)/h)) <= hw*(yy-ay)/h+.4)
def grow(m):
    g = m.copy(); g[1:] |= m[:-1]; g[:-1] |= m[1:]; g[:,1:] |= m[:,:-1]; g[:,:-1] |= m[:,1:]; return g
HEAD = sq(1, 7, 30, 30, 7); EARS = tri(5, 1, 5, 11, 2) | tri(26, 1, 5, 11, -2); BODY = HEAD | EARS; PANEL = sq(4, 10, 27, 28, 5)
def frame(c, panel=True):
    base, shade, ear, st = COAT[c]; a = np.zeros((N, N, 4), np.uint8)
    def put(m, h): a[m] = rgb(h)+(255,)
    inside = BODY & ~(grow(~BODY) | (xx == 0) | (xx == 31) | (yy == 0) | (yy == 31))
    put(BODY, LINE); put(inside, base); put(inside & (yy > 26), shade)
    if c == "euro": put(inside & (yy < 9) & ((xx < 11) | (xx > 20)), st)
    put(inside & (tri(6, 6, 1.7, 3, .5) | tri(25, 6, 1.7, 3, -.5)), ear)
    for x in (12, 15, 16, 19): put(inside & (xx == x) & (yy < 10), st)
    if panel: put(PANEL, "FFF7EA")
    return a
def save(a, p): Image.fromarray(a, "RGBA").resize((a.shape[1]*Z, a.shape[0]*Z), Image.NEAREST).save(p)
def icon(g, c):
    a = frame(c)
    for y, r in enumerate(G[g]):
        for x, ch in enumerate(r):
            if ch in C: a[12+y, 8+x] = rgb(C[ch])+(255,)
    return a
names = list(APPS); cats = ["highlow","chiro","euro","ferrero"]
for i, g in enumerate(names):
    assert all(len(r) <= 16 for r in G[g]) and len(G[g]) <= 14, g
    save(icon(g, "highlow" if g == "cat" else cats[i % 4]), os.path.join(OUT, "ic_%s.png" % g))
# frames for all other apps: back (drawn under the app's own icon), mask, and "upon" (ears and rim drawn over it)
for c in cats: save(frame(c), os.path.join(OUT, "frame_%s.png" % c))
m = np.zeros((N, N, 4), np.uint8); m[PANEL] = (0, 0, 0, 255); save(m, os.path.join(OUT, "frame_mask.png"))
u = frame("highlow"); u[PANEL] = 0; save(u, os.path.join(OUT, "frame_upon.png"))
x = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
x += ['  <iconback %s/>' % " ".join('img%d="frame_%s"' % (i+1, c) for i, c in enumerate(cats)), '  <iconmask img1="frame_mask"/>', '  <scale factor="0.56"/>']
for g, l in APPS.items():
    for a in l:
        if "/" in a: x.append('  <item component="ComponentInfo{%s}" drawable="ic_%s"/>' % (a, g))
x.append("</resources>"); t = "\n".join(x)+"\n"
open(os.path.join(RES, "xml", "appfilter.xml"), "w").write(t); open(os.path.join(HERE, "..", "app", "assets", "appfilter.xml"), "w").write(t)
d = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n  <version>1</version>\n  <category title=\"CatTheme\"/>\n" + "".join('  <item drawable="ic_%s"/>\n' % g for g in names) + "</resources>\n"
open(os.path.join(RES, "xml", "drawable.xml"), "w").write(d); open(os.path.join(HERE, "..", "app", "assets", "drawable.xml"), "w").write(d)
