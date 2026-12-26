package com.veerachai.cattheme;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.BatteryManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Random;

/** The cat house. Used by the wallpaper, by the preview in the app and by the still pictures of the .mtz theme. */
public final class Scene {
    public static final int HIGHLOW = 0, CHIRO = 1, EURO = 2, FERRERO = 3, ALL = -1;
    public static final int FRAME_MS = 250;               // redraw step while the screen is on (4 per second)
    static final int W = 160, H = 347;                    // room size in art pixels
    static final int SLEEP_FROM = 23, SLEEP_TO = 6;       // same bedtime as the watch face
    static final int LOW_BATTERY = 20;
    static final String[] ID = {"highlow", "chiro", "euro", "ferrero"};
    static final int[] CX   = {124, 128, 58, 31};         // where each cat sits: centre x ...
    static final int[] FEET = {189, 260, 296, 226};       // ... and floor line y
    static final int INK = Color.rgb(0x3A, 0x2A, 0x33);

    /** Receives who speaks, the words and the matching cat sound. Only things started by a tap are given to it: left alone, the wallpaper is silent. */
    interface Speaker { void say(int who, String line, String sound); }
    Speaker speaker;
    private Banter.Step[] script; private int stepNo; private long scriptAt; private boolean loud;     // the scene the cats are playing together

    private static final class Cat { String pose = "idle"; boolean rev; long from, until; String say; long sayUntil; }

    private final Context ctx;
    private final Bitmap art = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    private final Canvas artCanvas = new Canvas(art);
    private final HashMap<String, Rect> cells = new HashMap<>();
    private final Bitmap sheet, plate;
    private final Paint pix = new Paint();                // no filter: keeps the pixels sharp
    private final Paint box = new Paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Cat[] cats = {new Cat(), new Cat(), new Cat(), new Cat()};
    private final Random rnd;
    private final Rect src = new Rect(), dst = new Rect();
    private final RectF view = new RectF();
    private String roomKey = "";
    private Bitmap room;
    private long nextTalk, batteryReadAt = Long.MIN_VALUE;
    private int battery = 100;
    private boolean charging;
    /** Settings: which cat fills the screen (ALL = the whole gang) and whether they talk without being touched. */
    public int who = ALL;
    public boolean talk = true;

    public Scene(Context c) { this(c, new Random()); }
    Scene(Context c, Random r) {
        ctx = c; rnd = r;
        pix.setFilterBitmap(false); pix.setAntiAlias(false); pix.setDither(false);
        text.setTypeface(Typeface.createFromAsset(c.getAssets(), "Itim.ttf")); text.setColor(INK); text.setTextAlign(Paint.Align.CENTER);
        sheet = load("sheet"); plate = load("plate");
        try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getAssets().open("sheet.txt")))) {
            for (String l; (l = in.readLine()) != null; ) {
                String[] p = l.split(" "); int x = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]);
                cells.put(p[0], new Rect(x, y, x + Integer.parseInt(p[3]), y + Integer.parseInt(p[4])));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    private Bitmap load(String name) {
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false;
        return BitmapFactory.decodeResource(ctx.getResources(), ctx.getResources().getIdentifier(name, "drawable", ctx.getPackageName()), o);
    }

    static int hour(long now) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(now); return c.get(Calendar.HOUR_OF_DAY); }  // the phone's own clock
    static boolean bedtime(int h) { return h >= SLEEP_FROM || h < SLEEP_TO; }

    /** Name of the room picture shown now; the wallpaper reports new colours to Android when it changes. */
    public String roomNow(long now) {
        if (shown(FERRERO) && "spook".equals(cats[FERRERO].pose) && now < cats[FERRERO].until) return "haunt";
        int h = hour(now);
        return h >= 5 && h < 8 ? "dawn" : h >= 8 && h < 17 ? "day" : h >= 17 && h < 19 ? "dusk" : "night";
    }
    private boolean shown(int i) { return who == ALL || who == i; }

    // ------------------------------------------------------------------ what each cat does
    private void readBattery(long now) {
        if (batteryReadAt != Long.MIN_VALUE && now - batteryReadAt < 60000) return;
        batteryReadAt = now;
        Intent b = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));           // the phone's battery level
        if (b == null) return;
        int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (level >= 0 && scale > 0) battery = level * 100 / scale;
        charging = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    private void act(int i, String pose, long now, long ms, String say) {
        Cat c = cats[i]; c.pose = pose; c.from = now; c.until = now + ms; c.rev = false;
        if (say != null) { c.say = say; c.sayUntil = now + 3500; }
    }

    private static String nap(int i) { return i == EURO ? "belly" : "sleep"; }                             // Euro sleeps belly-up

    private void next(int i, long now) {
        int h = hour(now), n = rnd.nextInt(10);
        boolean speak = talk && now >= nextTalk && script == null;
        String pose, say;
        if (bedtime(h)) {
            if (i == FERRERO && h < 4 && n == 0) { pose = "spook"; say = "ผีสิงมาแล้ว~"; }
            else { pose = nap(i); say = n == 1 ? i == EURO ? "แอะ (มานอนกอดกันค่ะ)" : "นอนได้แล้ว ทาส" : null; }
        } else if (battery < LOW_BATTERY && !charging && n < 5) { pose = "sad"; say = i == EURO ? "แอะ... (ชาร์จด้วยค่ะ)" : "ชาร์จมือถือด้วย"; }
        else if (n < 4) { pose = "idle"; say = n == 0 ? pick(LIFE[i]) : null; }
        else if (n < 6) { pose = nap(i); say = i == FERRERO ? "ลำโพงนี้ของฉัน" : i == EURO ? "แอะ (ขอพุงอุ่นๆค่ะ)" : null; }
        else if (n == 6) { pose = "happy"; say = i == EURO ? "แอะ~ (รักทาสนะคะ)" : i == FERRERO ? "แอออ้~ พ่อจ๋า" : "รักทาสนะ"; }
        else if (n == 7) { pose = "eat"; say = i == EURO ? "แอะๆ (อร่อยค่ะ)" : "ง่ำๆ อร่อย"; }
        else if (speak && who == ALL && n == 8) { idle(i, now); play(Banter.any(rnd), now, false); return; }
        else { trick(i, n == 8, now, speak); if (speak) nextTalk = now + 25000; return; }
        long ms = pose.equals("idle") || pose.equals(nap(i)) ? 9000 + rnd.nextInt(9000) : 5000;
        act(i, pose, now, ms, speak ? say : null);
        if (speak && say != null) nextTalk = now + 25000;
    }
    private String pick(String... s) { return s[rnd.nextInt(s.length)]; }

    private static final String[][] LIFE = {{"มองอะไร มีเรื่องเหรอ", "อมิตาพุทธ โยม", "วันนี้จะชนะ CEO"}, {"...", "ชามว่าง! ใครดูแล!", "ไปหาเงินมาซื้อขนม"}, {"แอะ", "แอะ แอะ (อุ้มหน่อยค่ะ)", "แอะ (มาเบียดกันค่ะ)"}, {"แอออ้~", "น่ารำคาญ", "พ่ออยู่ไหน"}};
    private void idle(int i, long now) { act(i, "idle", now, 3000, null); }

    /** Every cat's own moves (the first two are the same as on the watch face). Returns the sound that goes with the move. */
    private String trick(int i, boolean first, long now, boolean speak) {
        String pose, say, sound; boolean rev = false;
        if (i == HIGHLOW)      { pose = first ? "butt" : "slap";  say = first ? "โหม่ง! โป๊ก!" : "หมัดเกรียน! ป้าบ!"; sound = first ? "pow" : "highlow_angry"; }
        else if (i == CHIRO)   { pose = first ? "rant" : "groom"; say = first ? pick("ประชุมด่วน! เดี๋ยวนี้!", "งานเสร็จยัง! ทาส!", "ใครทำชามว่าง! ใคร!") : "คัน ขอเกาแป๊บ"; sound = first ? pick("chiro_talk1", "chiro_talk2", "chiro_talk3") : "chiro_scratch"; }
        else if (i == EURO)    { pose = first ? "queen" : "belly"; say = first ? "แอะ! (มงลงแล้วค่ะ)" : "แอะ~ (เกาพุงหน่อยค่ะ)"; sound = first ? "euro_talk3" : "euro_love"; }
        else if (first && rnd.nextBoolean()) { pose = "play"; say = "บรื้นๆๆๆๆๆ!"; sound = "ferrero_rev"; rev = true; }
        else                   { pose = first ? "spook" : "sleep"; say = first ? "ผีสิงมาแล้ว~" : "แอออ้ ลำโพงฉัน"; sound = first ? "ferrero_talk3" : "ferrero_talk1"; }
        act(i, pose, now, rev ? 2600 : 5000, speak ? say : null); cats[i].rev = rev;
        return sound;
    }

    // ------------------------------------------------------------------ scenes played together (words in Banter)
    void play(Banter.Step[] s, long now, boolean withSound) { script = s; stepNo = 0; scriptAt = now; loud = withSound; nextTalk = now + Banter.length(s) + 25000; steps(now); }
    private void steps(long now) {
        if (script == null) return;
        if (who != ALL || now < scriptAt || now > scriptAt + Banter.length(script)) { script = null; return; }       // the clock jumped, another cat was chosen, or it is over
        while (stepNo < script.length && now >= scriptAt + script[stepNo].at) {
            if (loud && Voice.busy()) { scriptAt = now - script[stepNo].at; return; }                             // let the other cat finish the sentence
            Banter.Step s = script[stepNo++]; act(s.who, pose(s.who, s.mood), now, Banter.SHOW_MS, s.say); cats[s.who].sayUntil = now + Banter.SHOW_MS; cats[s.who].rev = s.mood.equals("rev");
            if (loud && speaker != null && now - scriptAt - s.at < 600) speaker.say(s.who, s.say, s.sound);
        }
    }
    /** The pixel picture for a mood. */
    static String pose(int i, String mood) {
        switch (mood) {
            case "hit": return i == HIGHLOW ? "slap" : "claw";
            case "angry": return i == CHIRO ? "rant" : "claw";
            case "talk": return i == CHIRO ? "rant" : i == EURO ? "queen" : "play";
            case "hurt": return "sad";
            case "love": case "laugh": return "happy";
            case "rev": return "play";
            case "scratch": return i == CHIRO ? "groom" : "claw";
            default: return mood;                                             // butt, eat, sleep, spook have pictures of their own
        }
    }

    /** A tap at screen position (x, y). Returns true when it hit a cat. */
    public boolean tap(float x, float y, int w, int h, long now) {
        place(w, h);
        float ax = view.left + x / w * view.width(), ay = view.top + y / h * view.height();
        for (int i : new int[]{EURO, CHIRO, FERRERO, HIGHLOW}) {
            if (shown(i) && Math.abs(ax - CX[i]) <= 23 && ay <= FEET[i] + 2 && ay >= FEET[i] - 43) {
                if (who == ALL && script == null && !bedtime(hour(now)) && rnd.nextInt(5) < 2) play(Banter.startedBy(i, rnd), now, true);             // two taps in five start a scene with the others
                else { script = null; String s = trick(i, rnd.nextInt(3) > 0, now, true); if (speaker != null) speaker.say(i, cats[i].say, s); }
                return true;
            }
        }
        return false;
    }
    void force(int i, String pose, String say, long now) { act(i, pose, now, 60000, say); }                 // for the pictures and tests

    // ------------------------------------------------------------------ drawing
    /** Which part of the room is on screen: everything, or a 2x close-up of one cat. */
    private void place(int w, int h) {
        float unit = Math.max(w / (float) W, h / (float) H), vw = w / unit, vh = h / unit;
        if (who == ALL) { view.set((W - vw) / 2, H - vh, (W + vw) / 2, H); return; }
        vw /= 2; vh /= 2;
        float l = Math.max(0, Math.min(W - vw, CX[who] - vw / 2)), t = Math.max(0, Math.min(H - vh, FEET[who] - vh * .76f));
        view.set(l, t, l + vw, t + vh);
    }

    private void sprite(String name, int x, int y) {
        Rect r = cells.get(name); if (r == null) return;
        dst.set(x, y, x + r.width(), y + r.height()); artCanvas.drawBitmap(sheet, r, dst, pix);
    }

    private void cat(int i, long now) {
        Cat c = cats[i]; long t = now - c.from; int f = (int) (t / 400 % 2), x = CX[i] - 23, y = FEET[i] - 41;
        if (c.pose.equals("idle")) f = t / 400 % 9 == 8 ? 2 : (int) (t / 800 % 2);
        if (c.rev) { x += t / 250 % 2 == 0 ? 1 : -1; box.setColor(0xFFB9B4C4); for (int q = 0; q < 3; q++) { int a = (int) (t / 250 + q * 2) % 6, z = 2 + a / 2; artCanvas.drawRect(x + 44 + a * 2, y + 34 - a * 2 - z, x + 44 + a * 2 + z, y + 34 - a * 2, box); } }        // shakes and blows exhaust
        sprite(ID[i] + "_" + c.pose + f, x, y);
        int k = (int) (t / 250);
        if (c.pose.equals("butt") && f == 1) sprite("bam", x + 19, y - 5);
        else if (c.pose.equals("slap") && f == 1) sprite("bam", x - 2, y + 14);
        else if (c.pose.equals("happy")) sprite("heart", x + 38, y + 8 - k % 12);
        else if (c.pose.equals("sleep") || c.pose.equals("belly") && bedtime(hour(now))) sprite("zed", x + 34 + k / 2 % 3 * 2, y + 12 - k % 12);
        else if (c.pose.equals("spook")) { sprite("ghost", x + 44 + k / 2 % 2, y - k / 3 % 4); sprite("ghost", x + 58 - k / 2 % 2, y + 12 + k / 3 % 4); }
    }

    public void draw(Canvas out, int w, int h, long now) {
        readBattery(now); steps(now);
        for (int i = 0; i < 4; i++) if (now >= cats[i].until || now < cats[i].from) next(i, now);
        String key = roomNow(now);
        if (!key.equals(roomKey)) { roomKey = key; if (room != null) room.recycle(); room = load("room_" + key); }
        artCanvas.drawBitmap(room, 0, 0, pix);
        for (int i : new int[]{HIGHLOW, FERRERO, CHIRO, EURO}) { if (shown(i)) cat(i, now); if (i == CHIRO) artCanvas.drawBitmap(plate, 134, 258, pix); }
        place(w, h);
        float u = w / view.width();
        out.save(); out.scale(u, u); out.translate(-view.left, -view.top); out.drawBitmap(art, 0, 0, pix); out.restore();
        for (int i = 0; i < 4; i++) if (shown(i) && cats[i].say != null && now < cats[i].sayUntil && now >= cats[i].from) bubble(out, w, u, i);
    }

    private void bubble(Canvas out, int w, float u, int i) {
        float p = w / 160f;                                                   // bubble pixel, same size in both views
        text.setTextSize(7.2f * p);
        float bw = Math.max(text.measureText(cats[i].say) + 10 * p, 26 * p), bh = 13 * p;
        float cx = (CX[i] - view.left) * u, x = Math.max(3 * p, Math.min(w - bw - 3 * p, cx - bw / 2)), y = (FEET[i] - 43 - view.top) * u - bh - 3 * p;
        box.setColor(INK);
        out.drawRect(x + 2 * p, y, x + bw - 2 * p, y + bh, box); out.drawRect(x + p, y + p, x + bw - p, y + bh - p, box); out.drawRect(x, y + 2 * p, x + bw, y + bh - 2 * p, box);
        box.setColor(Color.WHITE);
        out.drawRect(x + 2 * p, y + p, x + bw - 2 * p, y + bh - p, box); out.drawRect(x + p, y + 2 * p, x + bw - p, y + bh - 2 * p, box);
        box.setColor(INK); out.drawRect(cx - 2 * p, y + bh, cx + 2 * p, y + bh + p, box); out.drawRect(cx - p, y + bh + p, cx + p, y + bh + 2 * p, box);
        box.setColor(Color.WHITE); out.drawRect(cx - p, y + bh - p, cx + p, y + bh + p, box);
        out.drawText(cats[i].say, x + bw / 2, y + bh / 2 + 2.6f * p, text);
    }

    /** Average colours of the room, for Android's wallpaper-based colours. */
    public int[] colors(String key) {
        switch (key) {
            case "dawn":  return new int[]{0xFFFFE3D6, 0xFFE58695, 0xFFE99C45};
            case "day":   return new int[]{0xFFDDF1F7, 0xFF6DBB9A, 0xFFE99C45};
            case "dusk":  return new int[]{0xFFF9D3B4, 0xFF9A7BC9, 0xFFE99C45};
            default:      return new int[]{0xFF2B2F55, 0xFF5A4E94, 0xFFE99C45};
        }
    }
}
