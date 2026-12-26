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
        v.measure(View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(5000, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 1280, 5000);
        Bitmap b = Bitmap.createBitmap(1280, 5000, Bitmap.Config.ARGB_8888); v.draw(new Canvas(b)); save(b, "app");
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
    @Test public void everyLineHasASoundAndFits() throws Exception {
        android.content.Context c = RuntimeEnvironment.getApplication(); Set<String> used = new TreeSet<>(); Paint p = new Paint(); p.setTypeface(Typeface.createFromAsset(c.getAssets(), "Itim.ttf")); p.setTextSize(1280 * .046f);
        List<Banter.Step> all = new ArrayList<>(); for (Banter.Step[][] g : new Banter.Step[][][]{Banter.FIGHTS, Banter.CHATS}) for (Banter.Step[] x : g) all.addAll(Arrays.asList(x));
        for (int t = 0; t < Banter.ANSWER.length; t++) for (int w = 0; w < 4; w++) for (int k = 0; k < 12; k++) all.add(Banter.answer(0, w, t, new Random(k)));
        assertEquals(Banter.WORDS.length + 1, Banter.ANSWER.length);
        Scene s = scene(1); java.lang.reflect.Field ce = Scene.class.getDeclaredField("cells"); ce.setAccessible(true); Map<?, ?> cells = (Map<?, ?>) ce.get(s);
        for (Banter.Step x : all) { used.add(x.sound); assertTrue(x.say + " is too long: " + p.measureText(x.say), p.measureText(x.say) < 900); assertTrue(x.mood, cells.containsKey(Scene.ID[x.who] + "_" + Scene.pose(x.who, x.mood) + "1")); if (x.who == Scene.EURO) assertTrue("Euro only says ae: " + x.say, x.say.startsWith("แอะ")); }
        for (String[] a : Tease.SOUND) used.addAll(Arrays.asList(a)); for (int i = 0; i < 4; i++) for (String k : new String[]{"notify_", "alarm_"}) used.add(k + Scene.ID[i]);
        for (String l : Tease.SAY[Scene.EURO][0]) assertTrue(l.startsWith("แอะ"));
        for (String u : used) assertTrue("no sound file " + u, Voice.raw(c, u) != 0);
        for (Banter.Step[] f : Banter.FIGHTS) { boolean hurt = false; for (Banter.Step x : f) { assertFalse("Chiro never loses", x.who == Scene.CHIRO && x.mood.equals("hurt")); hurt |= x.who == Scene.HIGHLOW && x.mood.equals("hurt"); } assertTrue(hurt); }
    }
    @Test public void understandsWhatIsSaid() {
        Random r = new Random(1); String[][] q = {{"รถถังหิวไหม", "2", "2"}, {"ชิโร่ประชุมกี่โมง", "1", "8"}, {"เฟอเรโร่เบิ้ลเครื่องหน่อย", "3", "1"}, {"เปี๊ยกหล่อจัง", "0", "4"}, {"ยูโรอ้วนแล้วนะ", "2", "5"}, {"CEO เงียบหน่อย", "1", "7"}, {"เฟอเรโร่ฟ้าสีอะไร", "3", "10"}};
        for (String[] x : q) { Banter.Step[] a = Banter.hear(x[0], Scene.ALL, r); assertEquals(x[0], 1, a.length); assertEquals(x[0], Integer.parseInt(x[1]), a[0].who); assertTrue(x[0] + " -> " + a[0].say, Arrays.asList(Banter.ANSWER[Integer.parseInt(x[2])][a[0].who]).contains(a[0].say)); }
        assertEquals("both that were called answer", 2, Banter.hear("ชิโร่กับรถถังสวัสดี", Scene.ALL, r).length); assertEquals("nobody called: two answer", 2, Banter.hear("หิวข้าว", Scene.ALL, r).length);
        assertTrue("a fight", Banter.hear("เปี๊ยกต่อยกับชิโร่หน่อย", Scene.ALL, r).length > 5); assertEquals("alone on screen: only that cat", Scene.EURO, Banter.hear("ชิโร่หิวไหม", Scene.EURO, r)[0].who);
    }
    @Test public void wallpaperSpeaksOnlyWhenTapped() {
        Bitmap b = Bitmap.createBitmap(160, 347, Bitmap.Config.ARGB_8888); List<String> said = new ArrayList<>(); long d = at(9); int scenes = 0;
        Scene s = scene(5); s.speaker = (i, line, n) -> { assertNotNull(line); said.add(n); }; for (long t = d; t < d + 3600000L; t += 250) s.draw(new Canvas(b), 160, 347, t); assertEquals("an hour untouched", "[]", said.toString());
        for (int k = 0; k < 40; k++) { long t = d + 4000000L + k * 60000L; said.clear(); s.tap(Scene.CX[k % 4], Scene.FEET[k % 4] - 18, 160, 347, t); assertEquals("one sound at once", 1, said.size()); for (long u = t; u < t + 14000; u += 250) s.draw(new Canvas(b), 160, 347, u); if (said.size() > 3) scenes++; for (String n : said) assertTrue(n, Voice.raw(RuntimeEnvironment.getApplication(), n) != 0); }
        assertTrue("scenes together: " + scenes, scenes > 5 && scenes < 30);
        said.clear(); for (int k = 0; k < 20; k++) { long t = at(1) + k * 60000L; s.tap(Scene.CX[0], Scene.FEET[0] - 18, 160, 347, t); s.draw(new Canvas(b), 160, 347, t + 3000); } assertEquals("no scenes at bedtime", 20, said.size());
    }
    @Test public void silentPhoneMeansSilentCats() {
        android.content.Context c = RuntimeEnvironment.getApplication(); android.media.AudioManager a = c.getSystemService(android.media.AudioManager.class); a.setRingerMode(2); Voice.last = ""; Voice.play(c, "pow"); assertEquals("pow", Voice.last);
        a.setRingerMode(1); Voice.play(c, "euro_talk1"); assertEquals("vibrate", "pow", Voice.last); a.setRingerMode(2);
        c.getSharedPreferences("cat", 0).edit().putBoolean("sound", false).commit(); Voice.play(c, "euro_talk1"); assertEquals("switched off", "pow", Voice.last); c.getSharedPreferences("cat", 0).edit().putBoolean("sound", true).commit(); Voice.play(c, "euro_talk1"); assertEquals("euro_talk1", Voice.last);
    }
    static void size(View v, int w, int h) { v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); v.layout(0, 0, w, h); }
    @Test public void gangScreen() throws Exception {
        GangActivity a = Robolectric.buildActivity(GangActivity.class).setup().get(); View all = a.getWindow().getDecorView(); size(all, W, H); GangView v = a.view;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas k = new Canvas(b); long t0 = android.os.SystemClock.uptimeMillis(); v.play(Banter.FIGHTS[0], t0); int fps = 12;
        new File(System.getProperty("shots") + "/film").mkdirs(); PrintWriter log = new PrintWriter(System.getProperty("shots") + "/film/sounds.txt"); int n = 0, at = 0;
        for (Banter.Step[] x : new Banter.Step[][]{Banter.FIGHTS[0], Banter.CHATS[1], Banter.CHATS[0]}) {
            v.play(x, android.os.SystemClock.uptimeMillis()); for (Banter.Step q : x) log.println((at + q.at) + " " + q.sound);
            for (int f = 0; f < Banter.length(x) * fps / 1000; f++) {
                all.draw(k); Bitmap half = Bitmap.createScaledBitmap(b, 640, 1386, true); try (OutputStream o = new FileOutputStream(System.getProperty("shots") + "/film/" + String.format("%04d", n++) + ".jpg")) { half.compress(Bitmap.CompressFormat.JPEG, 90, o); }
                android.os.SystemClock.sleep(1000 / fps);
            }
            at = n * 1000 / fps;
        }
        log.close(); assertTrue("Chiro won", v.wins >= 1);
        a.got(new ArrayList<>(List.of("รถถังหิวไหม"))); all.draw(k); save(b, "gang_heard"); assertTrue(v.say[Scene.EURO].startsWith("แอะ")); assertTrue(a.note.getText().toString().contains("รถถังหิวไหม"));
        a.hush(); assertFalse("quiet while the owner speaks", v.picture(Scene.EURO, android.os.SystemClock.uptimeMillis()).startsWith("trick"));
        Voice.last = ""; v.play(Banter.FIGHTS[0], android.os.SystemClock.uptimeMillis()); Voice.last = ""; android.os.SystemClock.sleep(60000); v.draw(k); assertEquals("screen was off for a minute: nothing piles up", "", Voice.last); a.hush();
        finger(v, 1, W * .28f, H * .60f); all.draw(k); save(b, "gang_tap"); assertTrue(Arrays.asList(Tease.SAY[Scene.FERRERO][0]).contains(v.say[Scene.FERRERO]));
    }
    @Test public void microphoneAsksFirst() {
        PlayActivity a = Robolectric.buildActivity(PlayActivity.class).setup().get(); a.onRequestPermissionsResult(TalkActivity.MIC, new String[]{"x"}, new int[]{-1}); assertTrue(a.note.getText().toString().contains("อนุญาต")); assertFalse(a.listening);
        a.mic.performClick(); assertNotNull("no recogniser here, so the phone's window is tried", a.note.getText());
        a.got(new ArrayList<>(List.of("หิวไหม"))); assertEquals("trick", a.view.pose.equals("pet") ? "trick" : a.view.pose);
    }
    @Before public void freshVoice() { Talker.stop(); Talker.close(); Talker.last = ""; Voice.last = ""; }
    static void engine(int result) throws Exception { java.lang.reflect.Field f = Talker.class.getDeclaredField("tts"); f.setAccessible(true); org.robolectric.shadows.ShadowTextToSpeech.addLanguageAvailability(new Locale("th", "TH")); Shadows.shadowOf((android.speech.tts.TextToSpeech) f.get(null)).getOnInitListener().onInit(result); Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }
    @Test public void speaksThaiOrFallsBackToMeowing() throws Exception {
        android.content.Context c = RuntimeEnvironment.getApplication(); c.getSystemService(android.media.AudioManager.class).setRingerMode(2);
        Voice.say(c, Scene.CHIRO, "ไล่ออก! ป้าบ!", "chiro_angry"); assertEquals("waits for the engine", "", Talker.last); engine(0); c.getSharedPreferences("cat", 0).edit().putBoolean("phone3", true).commit(); assertEquals(Talker.READY, Talker.state); assertEquals("ไล่ออก! ป้าบ!", Talker.last);
        Voice.say(c, Scene.EURO, "แอะ แอะ (ขอเบียดหน่อยค่ะ)", "euro_talk2"); assertNotEquals("own voice, not the phone's", "แอะ แอะ ขอเบียดหน่อยค่ะ", Talker.last);
        Voice.say(c, Scene.FERRERO, "บรื้นๆๆๆๆๆ!", "ferrero_rev"); assertEquals("บรื้น บรื้น บรื้น!", Talker.last); assertEquals("engine underneath", "ferrero_rev", Voice.last);
        c.getSystemService(android.media.AudioManager.class).setRingerMode(1); Voice.say(c, 0, "โอ๊ย", "pow"); assertNotEquals("โอ๊ย", Talker.last); c.getSystemService(android.media.AudioManager.class).setRingerMode(2);
        freshVoice(); Voice.say(c, Scene.CHIRO, "มา", "chiro_talk1"); engine(-1); if (Talker.state == Talker.STARTING) engine(-1); assertEquals(Talker.NO_THAI, Talker.state); assertEquals("meows instead", "chiro_talk1", Voice.last); assertEquals("", Talker.last);
    }
    @Test public void everyLineCanBeReadAloud() throws Exception {
        List<String[]> all = new ArrayList<>(); for (Banter.Step[][] g : new Banter.Step[][][]{Banter.FIGHTS, Banter.CHATS}) for (Banter.Step[] x : g) for (Banter.Step q : x) all.add(new String[]{"" + q.who, q.say});
        for (int w = 0; w < 4; w++) { for (String[][] t : Banter.ANSWER) for (int k = 2; k < t[w].length; k++) all.add(new String[]{"" + w, t[w][k]}); for (String[] z : Tease.SAY[w]) for (String l : z) all.add(new String[]{"" + w, l}); all.add(new String[]{"" + w, Tones.HELLO[w]}); for (String[] l : Tones.LINE) all.add(new String[]{"" + w, l[w]}); }
        for (String[] l : all) { String t = Talker.spoken(Integer.parseInt(l[0]), l[1]); assertFalse(l[1], t.isEmpty()); assertFalse(l[1] + " -> " + t, t.matches(".*([()~]|555|ๆๆ|CEO|XXXL).*")); if (l[0].equals("2")) assertTrue(l[1], t.startsWith("แอะ")); }
        for (String l : new String[]{"แอะ! (มงลงแล้วค่ะ)", "แอะ~ (เกาพุงหน่อยค่ะ)"}) all.add(new String[]{"2", l}); for (String l : new String[]{"บรื้นๆๆๆๆๆ!", "ผีสิงมาแล้ว~", "แอออ้ ลำโพงฉัน"}) all.add(new String[]{"3", l});             // Scene.trick
        Map<String, String> out = new TreeMap<>(); for (String[] l : all) if (l[0].compareTo("2") >= 0) { String t = Talker.spoken(Integer.parseInt(l[0]), l[1]); out.put(Scene.ID[Integer.parseInt(l[0])] + "\t" + Talker.id(t), t); }
        try (PrintWriter w = new PrintWriter(System.getProperty("shots") + "/lines.txt", "UTF-8")) { for (Map.Entry<String, String> x : out.entrySet()) w.println(x.getKey() + "\t" + x.getValue()); }
        for (Map.Entry<String, String> x : out.entrySet()) assertTrue("run tools/make_voice.py, no voice for " + x.getValue(), Voice.raw(RuntimeEnvironment.getApplication(), "say_" + x.getKey().replace('\t', '_')) != 0);
        assertEquals("", Talker.spoken(1, "..."));
    }
    @Test public void humanTonesUseEachCatsPitch() { android.content.Context c = RuntimeEnvironment.getApplication(); Set<Integer> p = new HashSet<>(); for (int i = 0; i < 4; i++) p.add(Talker.pitch(c, i)); assertEquals(4, p.size()); c.getSharedPreferences("cat", 0).edit().putInt("pitch1", 60).commit(); assertEquals(60, Talker.pitch(c, 1)); }
    @Test public void insideTheAppTheyAnswerEvenOnSilent() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication(); app.getSystemService(android.media.AudioManager.class).setRingerMode(0); PlayActivity a = Robolectric.buildActivity(PlayActivity.class).setup().get(); engine(0);
        Voice.say(a, 0, "มา", "highlow_talk1"); assertEquals("มา", Talker.last); Talker.last = ""; Voice.say(app, 0, "มา", "highlow_talk1"); assertEquals("wallpaper and widgets stay quiet", "", Talker.last);
        app.getSharedPreferences("cat", 0).edit().putBoolean("always", true).commit(); Voice.say(app, 0, "มา", "highlow_talk1"); assertEquals("unless told", "มา", Talker.last);
    }
    @Test public void aDeadSpeechEngineMeansMeowing() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get(); engine(0); Voice.last = ""; int[] meow = {0}; Talker.say(a, 1, "มา", () -> meow[0]++); Talker.failed("x"); assertEquals(1, meow[0]); Talker.failed("y"); assertEquals("only once per line", 1, meow[0]); assertEquals(Talker.NO_THAI, Talker.state);
        Voice.say(a, 1, "มา", "chiro_talk2"); assertEquals("chiro_talk2", Voice.last); assertTrue(a.soundReport(), a.soundReport().contains("ใช้ไม่ได้ (y)"));
        freshVoice(); Voice.say(a, 1, "มา", "chiro_talk3"); Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(2 * Talker.START_MS + 500)); assertEquals("an engine that never starts", Talker.NO_THAI, Talker.state); assertEquals("chiro_talk3", Voice.last);
    }
}
