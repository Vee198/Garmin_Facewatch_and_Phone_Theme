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
import android.widget.SeekBar;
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
        prefs = getSharedPreferences("cat", MODE_PRIVATE); setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC); if (Voice.human(this)) Talker.open(this, () -> {}); font = Typeface.createFromAsset(getAssets(), "Itim.ttf");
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
        CheckBox sound = new CheckBox(this); sound.setText("เปิดเสียงแมว"); sound.setTypeface(font); sound.setTextSize(18); sound.setTextColor(Scene.INK); sound.setMinHeight(dp(48)); sound.setChecked(prefs.getBoolean("sound", true));
        sound.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean("sound", on).apply()); col.addView(sound, wide(0));
        CheckBox always = new CheckBox(this); always.setText("วอลเปเปอร์/วิดเจ็ตดังแม้เครื่องปิดเสียง"); always.setTypeface(font); always.setTextSize(18); always.setTextColor(Scene.INK); always.setMinHeight(dp(48)); always.setChecked(prefs.getBoolean("always", false));
        always.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean("always", on).apply()); col.addView(always, wide(0));
        TextView check = button("ตรวจเสียง", false); check.setOnClickListener(v -> soundCheck()); col.addView(check, tall(6)); report = label("", 15); report.setTextIsSelectable(true); col.addView(report, wide(4));
        LinearLayout kind = new LinearLayout(this); kind.setGravity(Gravity.CENTER); col.addView(kind, wide(4)); TextView[] k = new TextView[2];
        for (int i = 0; i < 2; i++) { final boolean h = i == 0; k[i] = button(h ? "พูดเสียงคน" : "ร้องเสียงแมว", h == Voice.human(this)); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1); lp.setMargins(dp(4), 0, dp(4), 0); kind.addView(k[i], lp);
            k[i].setOnClickListener(v -> { prefs.edit().putBoolean("human", h).apply(); paint(k[0], h); paint(k[1], !h); Voice.cut(); if (h) sample(Scene.CHIRO); else Voice.play(this, "chiro_talk1"); }); }
        TextView set = button("ตั้งเป็นวอลเปเปอร์", true); set.setOnClickListener(v -> setWallpaper()); col.addView(set, tall(8));
        TextView gang = button("ทั้งแก๊งคุยและตีกัน", true); gang.setOnClickListener(v -> startActivity(new Intent(this, GangActivity.class))); col.addView(gang, tall(10));
        row(col, "แหย่แมวเต็มจอ", who -> startActivity(new Intent(this, PlayActivity.class).putExtra("who", who)));
        row(col, "วางแมว 3D บนหน้าโฮม", who -> { if (!CatWidget.pin(this, who)) toast("กดค้างที่หน้าโฮม > Widgets > บ้านแมว แล้วลากมาวาง"); });
        col.addView(label("ปรับเสียงคน: ซ้ายทุ้ม ขวาแหลม", 18), wide(18));
        for (int i = 0; i < 4; i++) {
            final int who = i; LinearLayout line = new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL); col.addView(line, wide(6)); TextView n = label(NAMES[i + 1], 17); line.addView(n, new LinearLayout.LayoutParams(dp(72), dp(48)));
            SeekBar bar = new SeekBar(this); bar.setMax(Talker.PITCH_MAX - Talker.PITCH_MIN); bar.setProgress(Talker.pitch(this, i) - Talker.PITCH_MIN); bar.setContentDescription("ความสูงเสียง " + NAMES[i + 1]); line.addView(bar, new LinearLayout.LayoutParams(0, dp(48), 1));
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { @Override public void onProgressChanged(SeekBar b, int p, boolean user) {} @Override public void onStartTrackingTouch(SeekBar b) {}
                @Override public void onStopTrackingTouch(SeekBar b) { prefs.edit().putInt("pitch" + who, b.getProgress() + Talker.PITCH_MIN).apply(); sample(who); } });
        }
        row(col, "เปลี่ยนคนพากย์", this::nextSpeaker);
        row(col, "ฟังเสียงแจ้งเตือน", who -> tone(who, 0));
        row(col, "ฟังเสียงปลุก (แตะซ้ำเพื่อหยุด)", who -> tone(who, 1));
        TextView tone = button("เพิ่มเสียงแมวเข้าเครื่อง", false); tone.setOnClickListener(v -> saveTones()); col.addView(tone, tall(10));
        col.addView(label("แล้วไปเลือกเองที่ตั้งค่าเสียง และแอปนาฬิกา", 14), wide(6));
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
    @Override protected void onPause() { super.onPause(); Voice.hush(); Voice.cut(); }
    private TextView report;
    /** Plays one cat sound, then one spoken line, then writes down everything that decides whether they can be heard. */
    void soundCheck() {
        report.setText("1. เสียงแมว... 2. เสียงคน..."); Voice.cut(); if (!Voice.on(this)) { report.setText("ปิดสวิตช์ \"เปิดเสียงแมว\" อยู่"); return; }
        Voice.play(this, "chiro_talk1");
        report.postDelayed(() -> Talker.open(this, () -> { if (Talker.state == Talker.READY) Talker.say(this, Scene.CHIRO, Tones.HELLO[Scene.CHIRO], null); }), 1600);
        report.postDelayed(() -> report.setText(soundReport()), 9000);
    }
    /** Every value is read from the phone at this moment. */
    String soundReport() {
        android.media.AudioManager a = getSystemService(android.media.AudioManager.class); int m = a.getRingerMode();
        return "ผลตรวจ v1.6\nเสียงสื่อ " + Voice.volume(this) + "/" + a.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) + "   เครื่อง: " + (m == 2 ? "เสียงปกติ" : m == 1 ? "สั่น" : "เงียบ") + (m == 2 && Voice.ringerOff(this) ? " (ห้ามรบกวน)" : "") + (Voice.inCall(this) ? " กำลังโทร" : "")
            + "\nไฟล์เสียงที่โหลดไม่ได้ " + Voice.broken + "\nตัวอ่าน " + Talker.engine() + "\nเสียงไทย: " + (Talker.state == Talker.READY ? "ใช้ได้ คนพากย์ " + Talker.speakers() : "ใช้ไม่ได้") + (Talker.trouble.isEmpty() ? "" : " (" + Talker.trouble + ")");
    }
    /** Speaks in the settings, or tells why it cannot. */
    private void speak(int who, String line) {
        if (Voice.volume(this) == 0) { toast("ระดับเสียงสื่อเป็น 0 กดปุ่มเพิ่มเสียงข้างเครื่อง"); return; }
        int own = Voice.recorded(this, who, line); if (own != 0) { Voice.cut(); Voice.speech(this, who, own); return; }
        Talker.open(this, () -> { if (Talker.state == Talker.READY) Talker.say(this, who, line, () -> Voice.play(this, Scene.ID[who] + "_talk1")); else noThai(); });
    }
    private void sample(int who) { speak(who, Tones.HELLO[who]); }
    private void noThai() {
        Talker.close();                                                          // look again next time, a Thai voice may have been installed
        toast("เครื่องนี้ยังไม่มีเสียงอ่านภาษาไทย ลงเสียงไทยก่อน ระหว่างนี้แมวจะร้องเสียงแมว");
        try { startActivity(new Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); } catch (ActivityNotFoundException e) { /* the message above says what to do */ }
    }
    private void nextSpeaker(int who) {
        Talker.open(this, () -> {
            if (Talker.state != Talker.READY) { if (Voice.raw(this, "say_" + Scene.ID[who] + "_" + Talker.id(Talker.spoken(who, Tones.HELLO[who]))) != 0) { toast("เสียงประจำตัว (เครื่องไม่มีเสียงไทยอื่น)"); sample(who); } else noThai(); return; }
            boolean has = who == Scene.EURO || who == Scene.FERRERO, phone = prefs.getBoolean("phone" + who, false); int count = Math.max(1, Talker.speakers());
            if (has) {                                                             // own voice, then each speaker of the phone, then her own again
                int s = phone ? prefs.getInt("speaker" + who, 0) + 1 : 0; boolean own = phone && s >= count; prefs.edit().putBoolean("phone" + who, !own).putInt("speaker" + who, own ? 0 : s).apply();
                toast(own ? "เสียงประจำตัว" : "เสียงจากเครื่อง " + (s + 1) + " จาก " + count); Voice.cut(); sample(who); return;
            }
            int n = Talker.speakers(); if (n < 2) toast("เครื่องนี้มีคนพากย์ไทยแค่เสียงเดียว ใช้แถบทุ้มแหลมแทน");
            else { int s = (Talker.speaker(this, who) + 1) % n; prefs.edit().putInt("speaker" + who, s).apply(); toast("คนพากย์ที่ " + (s + 1) + " จาก " + n); }        // n = Thai speakers the phone's engine reports
            sample(who);
        });
    }
    private void tone(int who, int kind) {
        if (!Voice.human(this)) { Voice.listen(this, Tones.KIND[kind] + "_" + Scene.ID[who]); return; }
        if (Voice.busy()) { Voice.cut(); return; }
        speak(who, Tones.LINE[kind][who]);
    }
    private void saveTones() {
        Voice.cut(); if (Voice.human(this)) toast("กำลังอัดเสียง 8 ไฟล์...");
        Tones.saveAll(this, Voice.human(this), (n, error) -> {
            if (error != null) { toast("เพิ่มเสียงไม่สำเร็จ: " + error); return; }
            toast("เพิ่มแล้ว " + n + " เสียง ชื่อขึ้นต้นด้วย CatTheme");
            try { startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)); } catch (ActivityNotFoundException e) { /* the tones are saved anyway */ }
        });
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
