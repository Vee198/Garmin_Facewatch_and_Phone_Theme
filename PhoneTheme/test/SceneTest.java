package com.veerachai.cattheme;
import static org.junit.Assert.*;
import android.graphics.*;
import android.view.*;
import java.io.*; import java.util.*; import android.graphics.Rect;
import org.junit.*; import org.junit.runner.RunWith;
import org.robolectric.*; import org.robolectric.annotation.*;

/** Runs the real app code on Android 16 framework classes with real drawing (Robolectric), and saves the pictures. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 36, qualifiers = "w411dp-h891dp-xxhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SceneTest {
    static final int W = 1280, H = 2772;
    static long at(int h) { Calendar c = Calendar.getInstance(); c.set(2026, 11, 24, h, 10, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }
    Scene scene(long seed) { return new Scene(RuntimeEnvironment.getApplication(), new Random(seed)); }
    static void save(Bitmap b, String n) throws IOException { try (OutputStream o = new FileOutputStream(System.getProperty("shots") + "/" + n + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } }
    static Bitmap shot(Scene s, long t) { Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); s.draw(new Canvas(b), W, H, t); return b; }
    void set(Scene s, long t, String a, String b, String c, String d) { String[] p = {a, b, c, d}; for (int i = 0; i < 4; i++) s.force(i, p[i], null, t); }

    @Test public void pictures() throws Exception {
        long d = at(11); Scene s = scene(1);
        set(s, d, "idle", "idle", "queen", "sleep"); save(shot(s, d + 200), "mtz_home");
        long n = at(1); s = scene(1); set(s, n, "sleep", "sleep", "belly", "sleep"); save(shot(s, n + 1600), "mtz_lock");
        s = scene(1); s.force(0, "slap", "ตบทีเดียวหลับ", d); s.force(1, "rant", "ประชุมด่วน เดี๋ยวนี้!", d); s.force(2, "queen", "มงลงแล้วค่ะ!", d); s.force(3, "sleep", "ลำโพงนี้ของฉัน", d); save(shot(s, d + 500), "gang_talk");
        s = scene(1); set(s, n, "sleep", "sleep", "belly", "spook"); s.force(3, "spook", "ผีสิงมาแล้ว~", n); save(shot(s, n + 600), "haunt");
        long[] hr = {at(6), at(18), at(11), at(1)}; String[] pose = {"butt", "rant", "queen", "spook"}, say = {"โหม่ง! โป๊ก!", "งานเสร็จยัง ทาส!", "มงลงแล้วค่ะ!", "ผีสิงมาแล้ว~"};
        for (int i = 0; i < 4; i++) { s = scene(1); s.who = i; set(s, hr[i], "idle", "idle", "idle", "idle"); s.force(i, pose[i], say[i], hr[i]); save(shot(s, hr[i] + 500), "solo_" + Scene.ID[i]); }
    }
    @Test public void aWholeDayHasAPictureForEveryPose() throws Exception {
        java.lang.reflect.Field cf = Scene.class.getDeclaredField("cats"), ce = Scene.class.getDeclaredField("cells"); cf.setAccessible(true); ce.setAccessible(true);
        Scene s = scene(7); Map<?, ?> cells = (Map<?, ?>) ce.get(s); Bitmap b = Bitmap.createBitmap(160, 347, Bitmap.Config.ARGB_8888); Set<String> used = new TreeSet<>(), rooms = new TreeSet<>(); int awakeAtNight = 0;
        for (long t = at(0); t < at(0) + 86400000L; t += 4000) {
            s.draw(new Canvas(b), 160, 347, t); rooms.add(s.roomNow(t)); Object[] cats = (Object[]) cf.get(s);
            for (int i = 0; i < 4; i++) { java.lang.reflect.Field p = cats[i].getClass().getDeclaredField("pose"); p.setAccessible(true); String pose = (String) p.get(cats[i]); used.add(Scene.ID[i] + "_" + pose);
                if (Scene.hour(t) == 5 && !pose.equals("sleep") && !pose.equals("belly")) awakeAtNight++; }
        }
        for (String u : used) for (int f = 0; f < (u.endsWith("idle") ? 3 : 2); f++) assertTrue("missing picture " + u + f, cells.containsKey(u + f));
        assertEquals("[dawn, day, dusk, haunt, night]", rooms.toString()); assertEquals("cats sleep at 05:00", 0, awakeAtNight); System.out.println("poses seen in a day: " + used);
    }
    @Test public void tapping() {
        Scene s = scene(3); long d = at(11); s.draw(new Canvas(Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)), W, H, d);
        for (int i = 0; i < 4; i++) assertTrue(s.tap(Scene.CX[i] * 8, (Scene.FEET[i] - 18) * 8, W, H, d));
        assertFalse("empty wall", s.tap(640, 400, W, H, d));
        for (int i = 0; i < 4; i++) { s.who = i; int hits = 0; for (int y = 0; y < H; y += 40) if (s.tap(W / 2f, y, W, H, d)) hits++; assertTrue("solo " + i, hits > 5); }
    }
    @Test public void appScreen() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get(); View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(3000, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 1280, 3000);
        Bitmap b = Bitmap.createBitmap(1280, 3000, Bitmap.Config.ARGB_8888); v.draw(new Canvas(b)); save(b, "app");
    }
    @Test public void wallpaperServiceStarts() { assertNotNull(Robolectric.setupService(CatWallpaper.class).onCreateEngine()); }
    static View show(android.widget.RemoteViews rv, int size) {
        android.content.Context c = RuntimeEnvironment.getApplication(); android.os.Parcel p = android.os.Parcel.obtain(); rv.writeToParcel(p, 0); p.setDataPosition(0);          // the same trip it makes to the launcher
        View v = new android.widget.RemoteViews(p).apply(c, new android.widget.FrameLayout(c)); v.measure(View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)); v.layout(0, 0, size, size); return v;
    }
    @Test public void widgets() throws Exception {
        android.content.Context c = RuntimeEnvironment.getApplication(); String[] st = {"awake", "sleep", "trick", "pet", "belly", "bite"};
        Bitmap all = Bitmap.createBitmap(4 * 400, st.length * 400, Bitmap.Config.ARGB_8888); Canvas k = new Canvas(all); k.drawColor(0xFFA0B098); k.scale(400 / 560f, 400 / 560f);
        for (int w = 0; w < 4; w++) for (int j = 0; j < st.length; j++) {
            int line = Math.max(0, Arrays.asList("pet", "belly", "bite", "trick").indexOf(st[j]));
            View v = show(CatWidget.views(c, w, 5, st[j], j < 2 ? null : Tease.SAY[w][line][0]), 560); k.save(); k.translate(w * 560, j * 560); v.draw(k); k.restore();
            for (int z : CatWidget.ZONE_VIEW) assertTrue("tap works", v.findViewById(z).hasOnClickListeners());
            if (j == 0) for (int[] q : new int[][]{{200, 150, 0}, {200, 380, 1}, {200, 530, 2}, {500, 400, 3}}) { View z = v.findViewById(CatWidget.ZONE_VIEW[q[2]]); Rect r = new Rect(); z.getDrawingRect(r); ((ViewGroup) v).offsetDescendantRectToMyCoords(z, r); assertTrue("zone " + q[2], r.contains(q[0], q[1])); assertEquals(q[2], Tease.zone(q[0] / 560f, q[1] / 560f, false)); }
        }
        save(all, "widgets");
        List<android.content.pm.ResolveInfo> l = c.getPackageManager().queryBroadcastReceivers(new android.content.Intent("android.appwidget.action.APPWIDGET_UPDATE").setPackage(c.getPackageName()), android.content.pm.PackageManager.GET_META_DATA);
        assertEquals("four widgets in the picker", 4, l.size()); for (android.content.pm.ResolveInfo r : l) assertNotNull(r.activityInfo.loadXmlMetaData(c.getPackageManager(), "android.appwidget.provider"));
    }
    @Test public void tickleUntilItBites() {
        for (int w = 0; w < 4; w++) {
            Tease t = new Tease(w, 0, 0, new Random(1)); StringBuilder s = new StringBuilder(); for (int i = 0; i <= Tease.PATIENCE[w]; i++) s.append(t.touch(Tease.BELLY, 1000000 + i * 1000).pose).append(' ');
            assertTrue(s.toString(), s.toString().trim().endsWith("bite")); assertEquals("only the last one is a bite", s.indexOf("bite"), s.lastIndexOf("bite"));
            t.touch(Tease.BELLY, 2000000); assertEquals("calm after a while", "belly", new Tease(w, 9, 0, new Random(1)).touch(Tease.BELLY, 2000000).pose); assertEquals("pet", t.touch(Tease.HEAD, 2000500).pose); assertEquals("trick", t.touch(Tease.TAIL, 2000900).pose);
        }
    }
    @Test public void widgetTapsReactAndCalmDown() {
        android.content.Context c = RuntimeEnvironment.getApplication(); android.appwidget.AppWidgetManager m = android.appwidget.AppWidgetManager.getInstance(c); android.os.Looper main = android.os.Looper.getMainLooper();
        int id = Shadows.shadowOf(m).createWidget(CatWidget.Highlow.class, R.layout.widget_highlow_awake); android.content.Intent belly = new android.content.Intent(CatWidget.TAP).putExtra("appWidgetId", id).putExtra("zone", Tease.BELLY);
        new CatWidget.Highlow().onReceive(c, belly); assertNotNull("speech bubble", Shadows.shadowOf(m).getViewFor(id).findViewById(R.id.say));
        Shadows.shadowOf(main).idleFor(java.time.Duration.ofMillis(2000)); new CatWidget.Highlow().onReceive(c, belly);
        String said = ((android.widget.TextView) Shadows.shadowOf(m).getViewFor(id).findViewById(R.id.say)).getText().toString(); assertTrue("second tickle: bite, said " + said, Arrays.asList(Tease.SAY[0][2]).contains(said));
        Shadows.shadowOf(main).idleFor(java.time.Duration.ofMillis(2000)); assertNotNull("the first tap must not cut the second one short", Shadows.shadowOf(m).getViewFor(id).findViewById(R.id.say));
        Shadows.shadowOf(main).idleFor(java.time.Duration.ofMillis(2000)); assertNull("calm again", Shadows.shadowOf(m).getViewFor(id).findViewById(R.id.say));
    }
    static void finger(View v, int action, float x, float y) { long t = android.os.SystemClock.uptimeMillis(); MotionEvent e = MotionEvent.obtain(t, t, action, x, y, 0); v.dispatchTouchEvent(e); e.recycle(); }
    @Test public void playScreen() throws Exception {
        PlayActivity a = Robolectric.buildActivity(PlayActivity.class, new android.content.Intent().putExtra("who", Scene.EURO)).setup().get(); PlayView v = a.view;
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY)); v.layout(0, 0, W, H);
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas k = new Canvas(b); Set<String> seen = new LinkedHashSet<>(); v.draw(k);
        finger(v, 0, 150, 1400); seen.add(v.picture(android.os.SystemClock.uptimeMillis())); finger(v, 3, 150, 1400); finger(v, 0, 1200, 1400); seen.add(v.picture(android.os.SystemClock.uptimeMillis())); finger(v, 3, 1200, 1400);
        finger(v, 0, 560, 1950);
        for (int i = 0; i < 40 && !v.pose.equals("bite"); i++) { android.os.SystemClock.sleep(120); finger(v, 2, i % 2 == 0 ? 860 : 560, 1950); if (!v.pose.isEmpty()) seen.add(v.pose); v.draw(k); if (v.pose.equals("belly") && i < 12) save(b, "play_belly"); }
        v.draw(k); save(b, "play_bite"); finger(v, 1, 560, 1950); assertEquals("[lookl, lookr, belly, bite]", seen.toString());
    }
}
