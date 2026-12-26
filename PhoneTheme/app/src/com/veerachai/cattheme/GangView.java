package com.veerachai.cattheme;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashMap;
import java.util.Random;
import java.util.function.BooleanSupplier;

/** Draws the four 3D cats and plays the scenes of Banter. Highlow and Chiro sit side by side at the back, so the fights have room. */
public class GangView extends View {
    static final int GAP_MS = 5000;                                              // pause before they start on their own again
    private static final float[] X = {.25f, .75f, .72f, .28f}, FOOT = {.43f, .43f, .79f, .79f};         // Highlow, Chiro, Euro, Ferrero: centre and floor line, parts of the screen
    private final Random rnd; private final Tease[] tease = new Tease[4];
    private final HashMap<String, Bitmap> pics = new HashMap<>();
    private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG), box = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF(); private final Path star = new Path();
    final String[] mood = {"", "", "", ""}, say = {"", "", "", ""}; private final long[] from = new long[4], until = new long[4];
    private Banter.Step[] script; private int stepNo; private long scriptAt, next;
    int wins; BooleanSupplier quiet = () -> false;

    public GangView(Context c, Random rnd) {
        super(c); this.rnd = rnd; for (int i = 0; i < 4; i++) tease[i] = new Tease(i, 0, 0, rnd); next = SystemClock.uptimeMillis() + 1500; setContentDescription("แมวทั้งสี่ตัว");
        text.setTypeface(Typeface.createFromAsset(c.getAssets(), "Itim.ttf")); text.setTextAlign(Paint.Align.CENTER); text.setColor(Scene.INK);
    }
    private Bitmap pic(int i, String n) {
        String k = "w_" + Scene.ID[i] + "_" + n; Bitmap b = pics.get(k);
        if (b == null) { BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false; b = BitmapFactory.decodeResource(getResources(), getResources().getIdentifier(k, "drawable", getContext().getPackageName()), o); pics.put(k, b); }
        return b;
    }
    private boolean busy(int i, long now) { return now < until[i]; }

    void play(Banter.Step[] s, long now) { script = s; stepNo = 0; scriptAt = now; steps(now); invalidate(); }
    void stop(long now) { script = null; next = now + GAP_MS; for (int i = 0; i < 4; i++) until[i] = 0; }
    private void steps(long now) {
        if (script != null && now > scriptAt + Banter.length(script)) { script = null; next = now + GAP_MS; }
        if (script == null) { if (now >= next) { if (quiet.getAsBoolean()) next = now + 2000; else play(Banter.any(rnd), now); } return; }
        while (stepNo < script.length && now >= scriptAt + script[stepNo].at) {
            if (Voice.busy()) { scriptAt = now - script[stepNo].at; return; }                                     // let the other cat finish the sentence
            Banter.Step s = script[stepNo++]; act(s.who, s.mood, s.say, now - scriptAt - s.at < 600 ? s.sound : null, now, Banter.SHOW_MS);                  // a line missed while the screen was off stays silent
            if (s.who == Banter.H && s.sound.equals("pow") && s.mood.equals("hurt")) { wins++; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); }                                     // the punch that lands on Highlow
        }
    }
    private void act(int i, String m, String line, String sound, long now, long ms) { mood[i] = m; say[i] = line; from[i] = now; until[i] = now + ms; Voice.say(getContext(), i, line, sound); }

    /** The 3D picture for a mood. */
    String picture(int i, long now) {
        if (!busy(i, now)) return PlayView.LOOP[(int) ((now / 150 + i * 7) % PlayView.LOOP.length)];
        String f = "" + (now - from[i]) / (mood[i].equals("bite") ? 140 : 220) % 2;
        switch (mood[i]) {
            case "love": case "eat": case "pet": case "rev": return "pet" + (now - from[i]) / 450 % 2;
            case "laugh": case "belly": return "belly" + f;
            case "bite": return "bite" + f;
            case "hurt": return (now - from[i]) / 500 % 2 == 0 ? "shut" : "half";
            case "sleep": return "shut";
            default: return "trick" + f;
        }
    }
    /** Where cat i is now. A hit jumps at the other fighter, a hurt cat is thrown back, an engine shakes. */
    private void place(int i, long now) {
        float w = getWidth(), h = getHeight(), s = Math.min(w * .52f, h * .27f), cx = X[i] * w, y = FOOT[i] * h;
        if (busy(i, now)) {
            float t = now - from[i], side = i == Banter.H ? 1 : -1;
            if ((mood[i].equals("hit") || mood[i].equals("butt")) && t < 700) { cx += side * s * .42f * (float) Math.sin(Math.PI * t / 700); y -= s * .12f * (float) Math.sin(Math.PI * t / 700); }
            if (mood[i].equals("hurt") && t < 500) cx -= side * s * .16f * (float) Math.sin(Math.PI * t / 500);
            if (mood[i].equals("rev")) cx += (float) Math.sin(t * .09) * s * .014f;
        }
        r.set(cx - s / 2, y - s, cx + s / 2, y);
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis(); int w = getWidth(), h = getHeight(); steps(now);
        c.drawColor(Color.rgb(0xFF, 0xF7, 0xEA)); box.setColor(Color.rgb(0xDD, 0xF1, 0xF7)); c.drawRect(0, 0, w, h * .33f, box); box.setColor(Color.rgb(0xF3, 0xE0, 0xC4)); c.drawRect(0, h * .33f, w, h, box);
        text.setTextSize(w * .062f); c.drawText("ทั้งแก๊ง", w / 2f, h * .055f, text);
        text.setTextSize(w * .042f); c.drawText("หมัดเข้าเป้า  CEO " + wins + " : เปี๊ยก 0", w / 2f, h * .087f, text);                       // punches Highlow took since this screen was opened; every scene in Banter.FIGHTS ends with Chiro winning
        for (int i = 0; i < 4; i++) { place(i, now); float s = r.width(); box.setColor(Color.rgb(0xF7, 0xC9, 0xB8)); c.drawOval(r.left + s * .04f, r.bottom - s * .12f, r.right - s * .04f, r.bottom + s * .05f, box); }
        int[] order = {Banter.H, Banter.C, Banter.F, Banter.E};
        for (int i : order) {
            place(i, now); c.drawBitmap(pic(i, picture(i, now)), null, r, pic);
            if (busy(i, now) && mood[i].equals("hurt") && now - from[i] < 700) burst(c, i == Banter.H ? r.right - r.width() * .12f : r.left + r.width() * .12f, r.centerY(), r.width() * .20f);
        }
        for (int i : order) if (busy(i, now)) { place(i, now); if (mood[i].equals("rev")) smoke(c, now); bubble(c, i, w); }
        postInvalidateDelayed(33);
    }
    private void smoke(Canvas c, long now) { for (int k = 0; k < 4; k++) { float t = (now % 900 / 900f + k / 4f) % 1, s = r.width(); box.setColor(Color.argb((int) (150 * (1 - t)), 0x9A, 0x94, 0xA6)); c.drawCircle(r.right - s * .10f + t * s * .16f, r.bottom - s * .22f - t * s * .40f, s * (.03f + .05f * t), box); } }
    private void burst(Canvas c, float x, float y, float s) {
        star.reset(); for (int k = 0; k < 16; k++) { double a = Math.PI * k / 8; float d = k % 2 == 0 ? s : s * .55f, px = x + (float) Math.cos(a) * d, py = y + (float) Math.sin(a) * d; if (k == 0) star.moveTo(px, py); else star.lineTo(px, py); } star.close();
        box.setColor(Color.rgb(0xFF, 0xC9, 0x3C)); c.drawPath(star, box); box.setStyle(Paint.Style.STROKE); box.setStrokeWidth(s * .06f); box.setColor(Scene.INK); c.drawPath(star, box); box.setStyle(Paint.Style.FILL);
        text.setTextSize(s * .5f); c.drawText("ป้าบ!", x, y + s * .16f, text);
    }
    private void bubble(Canvas c, int i, int w) {
        float u = w * .010f, bh = w * .088f; text.setTextSize(w * .046f); float bw = text.measureText(say[i]) + u * 6, x = Math.max(u, Math.min(w - bw - u, X[i] * w - bw / 2)), y = r.top - bh - u;
        box.setColor(Scene.INK); c.drawRoundRect(x - u / 2, y - u / 2, x + bw + u / 2, y + bh + u / 2, bh / 2, bh / 2, box); box.setColor(Color.WHITE); c.drawRoundRect(x, y, x + bw, y + bh, bh / 2, bh / 2, box);
        c.drawText(say[i], x + bw / 2, y + bh * .67f, text);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
        performClick(); long now = SystemClock.uptimeMillis();
        for (int i : new int[]{Banter.E, Banter.F, Banter.C, Banter.H}) {
            place(i, now); if (!r.contains(e.getX(), e.getY())) continue;
            Tease.Reply a = tease[i].touch(Tease.zone((e.getX() - r.left) / r.width(), (e.getY() - r.top) / r.height(), busy(i, now) && (mood[i].equals("belly") || mood[i].equals("bite"))), now + 60000);
            script = null; next = now + GAP_MS; act(i, a.sound.equals("ferrero_rev") ? "rev" : a.pose, a.say, a.sound, now, 1800); performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); break;
        }
        invalidate(); return true;
    }
    @Override public boolean performClick() { return super.performClick(); }
}
