package com.veerachai.cattheme;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;
import java.util.Random;

/** One 3D cat on the home screen. Head, belly, paws and tail are separate touch areas; what happens is decided in Tease. The pictures are flipped by the launcher itself (ViewFlipper). */
public abstract class CatWidget extends AppWidgetProvider {
    static final String TAP = "com.veerachai.cattheme.TAP";
    static final int SHOW_MS = 3500;
    static final int[] ZONE_VIEW = {R.id.head, R.id.belly, R.id.paw, R.id.tail};                       // in the order of Tease.HEAD .. TAIL
    static final Class<?>[] KIND = {Highlow.class, Chiro.class, Euro.class, Ferrero.class};
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static final int[] turn = new int[4];                                                      // the newest tap decides when the cat calms down

    abstract int who();
    public static final class Highlow extends CatWidget { @Override int who() { return Scene.HIGHLOW; } }
    public static final class Chiro   extends CatWidget { @Override int who() { return Scene.CHIRO; } }
    public static final class Euro    extends CatWidget { @Override int who() { return Scene.EURO; } }
    public static final class Ferrero extends CatWidget { @Override int who() { return Scene.FERRERO; } }

    static int layout(Context c, int who, String state) { return c.getResources().getIdentifier("widget_" + Scene.ID[who] + "_" + state, "layout", c.getPackageName()); }

    /** state: awake, sleep, or a Tease pose. Asleep 23:00-06:00 by the phone's clock; Android refreshes widgets every 30 minutes, so bedtime can be up to 30 minutes late. */
    static RemoteViews views(Context c, int who, int id, String state, String say) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout(c, who, state));
        if (say != null) v.setTextViewText(R.id.say, say);
        v.setContentDescription(R.id.cat, MainActivity.NAMES[who + 1]);
        for (int z = 0; z < 4; z++) {
            Intent i = new Intent(TAP).setClass(c, KIND[who]).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("zone", z);
            v.setOnClickPendingIntent(ZONE_VIEW[z], PendingIntent.getBroadcast(c, id * 4 + z, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        return v;
    }
    static String calm(long now) { return Scene.bedtime(Scene.hour(now)) ? "sleep" : "awake"; }
    private void rest(Context c, int id) { AppWidgetManager.getInstance(c).updateAppWidget(id, views(c, who(), id, calm(System.currentTimeMillis()), null)); }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) rest(c, id); }
    @Override public void onReceive(Context c, Intent i) {
        if (!TAP.equals(i.getAction())) { super.onReceive(c, i); return; }
        int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID), w = who();
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return;
        SharedPreferences p = c.getSharedPreferences("tease", Context.MODE_PRIVATE);                   // remembers how annoyed the cat is between taps
        Tease t = new Tease(w, p.getInt("n" + w, 0), p.getLong("t" + w, 0), new Random());
        Tease.Reply r = t.touch(i.getIntExtra("zone", Tease.HEAD), System.currentTimeMillis());
        p.edit().putInt("n" + w, t.count).putLong("t" + w, t.last).apply();
        AppWidgetManager.getInstance(c).updateAppWidget(id, views(c, w, id, r.pose, r.say));
        Voice.say(c, w, r.say, r.sound);
        int mine = ++turn[w]; PendingResult wait = goAsync();
        HANDLER.postDelayed(() -> { if (mine == turn[w]) rest(c, id); if (wait != null) wait.finish(); }, SHOW_MS);
    }
    /** Asks the launcher to place the widget. False when the launcher cannot do it. */
    static boolean pin(Context c, int who) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        return m.isRequestPinAppWidgetSupported() && m.requestPinAppWidget(new ComponentName(c, KIND[who]), null, null);
    }
}
