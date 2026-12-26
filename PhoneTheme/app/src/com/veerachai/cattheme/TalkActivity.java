package com.veerachai.cattheme;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;

/** A cat screen with a "talk to the cats" button. Listens only after that button is pressed, in Thai, with the phone's own speech recogniser; this app gets the words, never keeps them, and has no internet access itself. */
public abstract class TalkActivity extends Activity {
    static final int SPEECH = 11, MIC = 12;
    static final String TALK = "กดแล้วพูดกับแมว", LISTENING = "ฟังอยู่... พูดเลย";
    private SpeechRecognizer ear; boolean listening; TextView mic, note; LinearLayout buttons; Typeface font;

    /** What was understood. */
    abstract void heard(String text);
    /** The owner is about to speak: be quiet. */
    void hush() { Voice.cut(); }
    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    void show(View cats) {
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC); if (Voice.human(this)) Talker.open(this, () -> {});
        font = Typeface.createFromAsset(getAssets(), "Itim.ttf");
        FrameLayout root = new FrameLayout(this); root.setBackgroundColor(Color.rgb(0xFF, 0xF7, 0xEA)); root.setFitsSystemWindows(true); root.addView(cats);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(16), 0, dp(16), dp(14));
        note = new TextView(this); note.setTypeface(font); note.setTextSize(16); note.setTextColor(Scene.INK); note.setGravity(Gravity.CENTER); note.setPadding(0, 0, 0, dp(8)); col.addView(note);
        buttons = new LinearLayout(this); col.addView(buttons); mic = button(TALK, true); mic.setOnClickListener(v -> talk());
        root.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)); setContentView(root);
    }
    TextView button(String s, boolean main) {
        TextView t = new TextView(this); t.setText(s); t.setTypeface(font); t.setTextSize(18); t.setTextColor(Scene.INK); t.setGravity(Gravity.CENTER); t.setClickable(true); t.setFocusable(true); paint(t, main);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(54), 1); lp.setMargins(dp(4), 0, dp(4), 0); buttons.addView(t, lp); return t;
    }
    private void paint(View v, boolean on) { GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(10)); g.setColor(on ? Color.rgb(0xFF, 0xC9, 0x3C) : Color.WHITE); g.setStroke(dp(2), Scene.INK); v.setBackground(g); }

    @Override protected void onResume() { super.onResume(); note.setText(!Voice.on(this) ? "ปิดเสียงแมวไว้ในหน้าตั้งค่า" : Voice.volume(this) == 0 ? "ระดับเสียงสื่อเป็น 0 กดปุ่มเพิ่มเสียงข้างเครื่อง" : ""); }
    @Override protected void onPause() { super.onPause(); stop(); hush(); }
    @Override protected void onDestroy() { if (ear != null) ear.destroy(); super.onDestroy(); }

    private Intent ask() { return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "th-TH").putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true); }
    private void talk() {
        if (listening) { stop(); return; }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { window(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC); return; }
        listen();
    }
    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) { if (code == MIC) { if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) listen(); else note.setText("ต้องอนุญาตไมโครโฟนก่อน แมวถึงจะได้ยิน"); } }
    /** Phones without a recogniser in the background may still have the "speak now" window. */
    private void window() { try { startActivityForResult(ask(), SPEECH); } catch (ActivityNotFoundException e) { note.setText("เครื่องนี้ไม่มีตัวแปลงเสียงเป็นข้อความ ต้องมีแอป Google"); } }
    @Override protected void onActivityResult(int req, int res, Intent d) { super.onActivityResult(req, res, d); if (req == SPEECH && res == RESULT_OK && d != null) got(d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)); }

    private void listen() {
        if (ear == null) { ear = SpeechRecognizer.createSpeechRecognizer(this); ear.setRecognitionListener(new Ear()); }
        hush(); listening = true; mic.setText(LISTENING); note.setText("แตะปุ่มอีกครั้งเพื่อเลิกฟัง"); ear.startListening(ask());
    }
    private void stop() { if (!listening) return; rest(""); ear.cancel(); }
    private void rest(String msg) { listening = false; mic.setText(TALK); note.setText(msg); }
    void got(ArrayList<String> l) { if (l == null || l.isEmpty() || l.get(0).trim().isEmpty()) { rest("ไม่ได้ยินอะไรเลย ลองใหม่"); return; } rest("ได้ยินว่า: " + l.get(0)); heard(l.get(0)); }

    private final class Ear implements RecognitionListener {
        @Override public void onResults(Bundle b) { if (listening) got(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)); }
        @Override public void onPartialResults(Bundle b) { ArrayList<String> l = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); if (listening && l != null && !l.isEmpty() && !l.get(0).isEmpty()) note.setText(l.get(0)); }
        @Override public void onError(int e) {
            if (!listening) return;
            rest(e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ? "แมวฟังไม่ออก ลองพูดใกล้ๆ อีกที" : e == SpeechRecognizer.ERROR_NETWORK || e == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ? "แปลงเสียงไม่ได้ ต้องต่อเน็ตก่อน" : "ฟังไม่สำเร็จ (รหัส " + e + ")");
        }
        @Override public void onReadyForSpeech(Bundle b) {} @Override public void onBeginningOfSpeech() {} @Override public void onRmsChanged(float v) {} @Override public void onBufferReceived(byte[] b) {} @Override public void onEndOfSpeech() {} @Override public void onEvent(int t, Bundle b) {}
    }
}
