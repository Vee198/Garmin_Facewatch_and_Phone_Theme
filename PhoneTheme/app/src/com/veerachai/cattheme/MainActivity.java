package com.veerachai.cattheme;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Settings: which cat, talking on/off, set the wallpaper, save the HyperOS theme file. */
public class MainActivity extends Activity {
    static final String[] NAMES = {"ทั้งแก๊ง", "เปี๊ยก", "ชิโร่", "รถถัง", "เฟอเรโร่"};      // index - 1 = Scene.who
    static final int SAVE = 7;
    private SharedPreferences prefs;
    private PreviewView preview;
    private final TextView[] chips = new TextView[NAMES.length];
    private Typeface font;
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("cat", MODE_PRIVATE); font = Typeface.createFromAsset(getAssets(), "Itim.ttf");
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(20), dp(16), dp(20), dp(28)); col.setGravity(Gravity.CENTER_HORIZONTAL);
        ScrollView root = new ScrollView(this); root.setFitsSystemWindows(true); root.setBackgroundColor(Color.rgb(0xFF, 0xF7, 0xEA)); root.addView(col);
        col.addView(label("บ้านแมว", 30), wide(0));
        preview = new PreviewView(this); LinearLayout.LayoutParams pv = new LinearLayout.LayoutParams(dp(210), ViewGroup.LayoutParams.WRAP_CONTENT); pv.topMargin = dp(8); col.addView(preview, pv);
        col.addView(label("แตะแมวในภาพเพื่อดูท่าประจำตัว", 15), wide(6));
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(this); line.setGravity(Gravity.CENTER); col.addView(line, wide(8));
            for (int i = row == 0 ? 0 : 3; i < (row == 0 ? 3 : 5); i++) {
                final int who = i - 1; TextView t = chips[i] = button(NAMES[i], false); t.setOnClickListener(v -> choose(who));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1); lp.setMargins(dp(4), 0, dp(4), 0); line.addView(t, lp);
            }
        }
        CheckBox talk = new CheckBox(this); talk.setText("ให้แมวพูดเองเป็นระยะ"); talk.setTypeface(font); talk.setTextSize(18); talk.setTextColor(Scene.INK); talk.setMinHeight(dp(48)); talk.setChecked(prefs.getBoolean("talk", true));
        talk.setOnCheckedChangeListener((v, on) -> { prefs.edit().putBoolean("talk", on).apply(); preview.scene.talk = on; });
        col.addView(talk, wide(6));
        TextView set = button("ตั้งเป็นวอลเปเปอร์", true); set.setOnClickListener(v -> setWallpaper()); col.addView(set, tall(8));
        row(col, "แหย่แมวเต็มจอ", who -> startActivity(new Intent(this, PlayActivity.class).putExtra("who", who)));
        row(col, "วางแมว 3D บนหน้าโฮม", who -> { if (!CatWidget.pin(this, who)) toast("กดค้างที่หน้าโฮม > Widgets > บ้านแมว แล้วลากมาวาง"); });
        TextView mtz = button("บันทึกไฟล์ธีมไอคอน (.mtz)", false); mtz.setOnClickListener(v -> saveTheme()); col.addView(mtz, tall(18));
        col.addView(label("ไฟล์ธีมใช้กับแอป Themes ของ Xiaomi ที่มีปุ่ม Import เท่านั้น", 14), wide(6));
        setContentView(root); preview.scene.talk = talk.isChecked(); choose(prefs.getInt("who", Scene.ALL));
    }

    /** A title and one button per cat. */
    private void row(LinearLayout col, String title, java.util.function.IntConsumer tap) {
        col.addView(label(title, 18), wide(18)); LinearLayout line = new LinearLayout(this); line.setGravity(Gravity.CENTER); col.addView(line, wide(8));
        for (int i = 0; i < 4; i++) {
            final int who = i; TextView t = button(NAMES[i + 1], false); t.setOnClickListener(v -> tap.accept(who));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1); lp.setMargins(dp(3), 0, dp(3), 0); line.addView(t, lp);
        }
    }

    private LinearLayout.LayoutParams wide(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); p.topMargin = dp(top); return p; }
    private LinearLayout.LayoutParams tall(int top) { LinearLayout.LayoutParams p = wide(top); p.height = dp(54); return p; }
    private TextView label(String s, float sp) { TextView t = new TextView(this); t.setText(s); t.setTypeface(font); t.setTextSize(sp); t.setTextColor(Scene.INK); t.setGravity(Gravity.CENTER); return t; }
    private TextView button(String s, boolean main) { TextView t = label(s, 18); paint(t, main); t.setClickable(true); t.setFocusable(true); return t; }
    private void paint(View v, boolean on) { GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(10)); g.setColor(on ? Color.rgb(0xFF, 0xC9, 0x3C) : Color.WHITE); g.setStroke(dp(2), Scene.INK); v.setBackground(g); }

    private void choose(int who) {
        prefs.edit().putInt("who", who).apply(); preview.scene.who = who; preview.invalidate();
        for (int i = 0; i < chips.length; i++) { paint(chips[i], i - 1 == who); chips[i].setSelected(i - 1 == who); }
    }
    private void setWallpaper() {
        Intent direct = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, new ComponentName(this, CatWallpaper.class));
        try { startActivity(direct); }
        catch (ActivityNotFoundException | SecurityException e) {
            try { startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
            catch (ActivityNotFoundException | SecurityException e2) { toast("เครื่องนี้ไม่มีหน้าตั้ง Live Wallpaper ให้เปิดจาก Settings > Wallpaper"); }
        }
    }
    private void saveTheme() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, "CatTheme.mtz");
        try { startActivityForResult(i, SAVE); } catch (ActivityNotFoundException e) { toast("เปิดหน้าบันทึกไฟล์ไม่ได้"); }
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != SAVE || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri to = data.getData();
        try (InputStream in = getAssets().open("CatTheme.mtz"); OutputStream out = getContentResolver().openOutputStream(to)) {
            if (out == null) throw new IOException("no output");
            byte[] buf = new byte[65536]; for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            toast("บันทึกแล้ว เปิดแอป Themes เพื่อ Import");
        } catch (IOException e) { toast("บันทึกไม่สำเร็จ: " + e.getMessage()); }
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
