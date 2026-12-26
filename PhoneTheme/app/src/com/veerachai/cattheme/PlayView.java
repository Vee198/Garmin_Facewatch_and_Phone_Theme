package com.veerachai.cattheme;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashMap;
import java.util.Random;

/** Full-screen cat: the eyes follow the finger, stroking the head makes it purr, rubbing the belly makes it laugh and then bite. */
public class PlayView extends View {
    static final String[] LOOP = {"t2", "t3", "t4", "t4", "t3", "t2", "t1", "t0", "t0", "t1", "t2", "t3", "t4", "t4", "t3", "t2", "half", "shut", "half", "t2", "t1", "t0", "t0", "t1"};
    private final int who; private final Tease tease;
    private final HashMap<String, Bitmap> pics = new HashMap<>();
    private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG), box = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cat = new RectF();
    String pose = ""; private String say = ""; private long poseAt, poseEnd; private boolean rev; private int tickles, bites;
    private boolean down; private float x, y, startX, startY, rubbed;

    public PlayView(Context c, int who) {
        super(c); this.who = who; tease = new Tease(who, 0, 0, new Random()); setContentDescription(MainActivity.NAMES[who + 1]);
        text.setTypeface(Typeface.createFromAsset(c.getAssets(), "Itim.ttf")); text.setTextAlign(Paint.Align.CENTER); text.setColor(Scene.INK);
    }
    private Bitmap pic(String n) {
        Bitmap b = pics.get(n);
        if (b == null) { BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false; b = BitmapFactory.decodeResource(getResources(), getResources().getIdentifier("w_" + Scene.ID[who] + "_" + n, "drawable", getContext().getPackageName()), o); pics.put(n, b); }
        return b;
    }
    private boolean busy(long now) { return now < poseEnd; }
    private boolean lying() { return pose.equals("belly") || pose.equals("bite"); }

    /** Name of the picture for this moment. */
    String picture(long now) {
        if (busy(now)) return pose + ((now - poseAt) / (pose.equals("bite") ? 140 : pose.equals("pet") ? 450 : 220) % 2);
        if (down) { float dx = x - cat.centerX(), dy = y - (cat.top + cat.height() * .33f), w = cat.width(); if (dy < -w * .32f && Math.abs(dx) < w * .5f) return "looku"; return dx < -w * .16f ? "lookl" : dx > w * .16f ? "lookr" : "t2"; }
        return LOOP[(int) (now / 150 % LOOP.length)];
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis(); int w = getWidth(), h = getHeight(); float s = Math.min(w * .92f, h * .55f);
        cat.set((w - s) / 2, h * .80f - s, (w + s) / 2, h * .80f);
        c.drawColor(Color.rgb(0xFF, 0xF7, 0xEA)); box.setColor(Color.rgb(0xF7, 0xC9, 0xB8)); c.drawOval(cat.left - s * .02f, cat.bottom - s * .13f, cat.right + s * .02f, cat.bottom + s * .06f, box);
        c.save(); if (busy(now) && (pose.equals("bite") || rev)) c.translate((float) Math.sin(now * (rev ? .09 : .06)) * s * .012f, 0);                    // shakes the finger it caught, or like an engine
        c.drawBitmap(pic(picture(now)), null, cat, pic); c.restore();
        text.setTextSize(s * .078f); c.drawText(MainActivity.NAMES[who + 1], w / 2f, h * .11f, text);
        text.setTextSize(s * .050f); c.drawText("เกาพุงแล้ว " + tickles + " ที   โดนกัด " + bites + " ที", w / 2f, h * .11f + s * .10f, text);                    // counted here since the screen was opened
        c.drawText("ลูบหัว ถูพุง จิ้มอุ้งเท้า ดึงหาง", w / 2f, h * .862f, text);
        if (busy(now)) {
            text.setTextSize(s * .070f); float bw = text.measureText(say) + s * .13f, bh = s * .14f, bx = (w - bw) / 2, by = cat.top - bh - s * .04f;
            box.setColor(Scene.INK); c.drawRoundRect(bx - s * .008f, by - s * .008f, bx + bw + s * .008f, by + bh + s * .008f, bh / 2, bh / 2, box); box.setColor(Color.WHITE); c.drawRoundRect(bx, by, bx + bw, by + bh, bh / 2, bh / 2, box);
            c.drawText(say, w / 2f, by + bh * .68f, text);
        }
        postInvalidateDelayed(busy(now) || down ? 33 : 75);
    }

    private void touch(int zone) {
        long now = SystemClock.uptimeMillis(); Tease.Reply r = tease.touch(zone, now + 60000); boolean same = busy(now) && r.pose.equals(pose);
        if (same && Voice.busy()) r = new Tease.Reply(r.pose, say, r.sound);                                  // rubbing on: finish the sentence first
        else if (!same || now - soundAt > 900) { soundAt = now; Voice.say(getContext(), who, r.say, r.sound); }                       // rubbing on does not stack the same sound
        if (!same) poseAt = now; pose = r.pose; rev = r.sound.equals("ferrero_rev") || r.sound.equals("ferrero_love"); say = r.say; poseEnd = now + (pose.equals("bite") ? 1500 : 1300);
        if (pose.equals("belly")) tickles++;
        if (pose.equals("bite")) { bites++; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } else performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        invalidate();
    }
    private long soundAt;
    /** Answers something the owner said into the microphone. */
    void answer(Banter.Step s) {
        poseAt = SystemClock.uptimeMillis(); poseEnd = poseAt + Banter.SHOW_MS; say = s.say; rev = s.mood.equals("rev"); Voice.say(getContext(), who, s.say, s.sound);
        pose = s.mood.equals("love") || rev || s.mood.equals("eat") || s.mood.equals("sleep") ? "pet" : s.mood.equals("laugh") ? "belly" : "trick"; invalidate();
    }
    private int zoneAt() { return Tease.zone((x - cat.left) / cat.width(), (y - cat.top) / cat.height(), busy(SystemClock.uptimeMillis()) && lying()); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float ox = x, oy = y; x = e.getX(); y = e.getY(); long now = SystemClock.uptimeMillis();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: down = true; startX = x; startY = y; rubbed = 0; break;
            case MotionEvent.ACTION_MOVE:                                          // rubbing: every third of a cat's width counts as one stroke
                if (!cat.contains(x, y) || busy(now) && pose.equals("bite")) { rubbed = 0; break; }
                rubbed += Math.hypot(x - ox, y - oy);
                if (rubbed > cat.width() * .34f) { rubbed = 0; int z = zoneAt(); if (z == Tease.HEAD || z == Tease.BELLY) touch(z); }
                break;
            case MotionEvent.ACTION_UP: down = false; performClick();
                if (cat.contains(x, y) && Math.hypot(x - startX, y - startY) < cat.width() * .05f && !(busy(now) && pose.equals("bite"))) touch(zoneAt());
                break;
            case MotionEvent.ACTION_CANCEL: down = false; break;
        }
        invalidate(); return true;
    }
    @Override public boolean performClick() { return super.performClick(); }
}
