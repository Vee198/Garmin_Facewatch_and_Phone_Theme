package com.veerachai.cattheme;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Lets the cats speak Thai with a human voice: the phone's own text-to-speech, a different speaker, pitch and pace for each cat. All calls on the main thread. */
final class Talker {
    private Talker() {}
    static final int ASLEEP = 0, STARTING = 1, READY = 2, NO_THAI = 3;
    static final int IDLE_MS = 60000;                                          // lets go of the speech engine after a minute of silence
    //                                 Highlow Chiro Euro Ferrero: 100 = the speaker's natural pitch / pace
    static final int[] PITCH = {92, 70, 118, 155}, PACE = {112, 122, 88, 98};    // lad, deep and hurried CEO, slow cuddly girl, shrill princess
    static final int PITCH_MIN = 50, PITCH_MAX = 200;
    static int state = ASLEEP;
    static String last = "";
    private static TextToSpeech tts; private static List<android.speech.tts.Voice> voices = new ArrayList<>();
    private static long busyUntil; private static int serial; private static String current = "";
    private static final List<Runnable> waiting = new ArrayList<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Runnable sleep = Talker::close;
    private static Consumer<Boolean> fileDone;

    /** Runs then once the engine is up (READY) or known to be of no use (NO_THAI). */
    static void open(Context c, Runnable then) { open(c, then, null); }
    private static Context app; private static boolean triedGoogle, heard; private static Runnable mute; static String trouble = "";
    static final String GOOGLE = "com.google.android.tts";
    static final int START_MS = 6000, SPEAK_MS = 2500;                          // longest wait for the engine to start, and for a line to begin
    private static void open(Context c, Runnable then, String engine) {
        main.removeCallbacks(sleep); main.postDelayed(sleep, IDLE_MS);
        if (state == READY || state == NO_THAI && tts != null) { then.run(); return; }
        if (then != null) waiting.add(then); if (state == STARTING) return;
        app = c.getApplicationContext(); if (engine == null) triedGoogle = false; start(engine);
    }
    private static void start(String engine) {
        state = STARTING; trouble = ""; TextToSpeech[] me = new TextToSpeech[1];
        TextToSpeech.OnInitListener l = s -> main.post(() -> { if (tts != null && tts == me[0]) started(s); });
        me[0] = tts = engine == null ? new TextToSpeech(app, l) : new TextToSpeech(app, l, engine);
        main.postDelayed(() -> { if (tts != null && tts == me[0] && state == STARTING) { trouble = "ตัวอ่านไม่ตอบ"; started(TextToSpeech.ERROR); } }, START_MS);
    }
    /** Name of the speech engine in use, for the sound check. */
    static String engine() { String e = tts == null ? null : triedGoogle ? GOOGLE : tts.getDefaultEngine(); return e == null || e.isEmpty() ? "ไม่มี" : e; }
    /** The line never began or failed: the cat meows instead. First the plain default speaker is tried next time, then speech is given up until the engine is opened again. */
    static void failed(String why) {
        trouble = why; busyUntil = 0; if (!voices.isEmpty()) { voices.clear(); if (tts != null) tts.setLanguage(new Locale("th", "TH")); } else state = NO_THAI;
        Runnable r = mute; mute = null; if (r != null) r.run();
    }
    static void started(int s) {
        if (tts == null || state != STARTING) return;
        boolean ok = s == TextToSpeech.SUCCESS && tts.setLanguage(new Locale("th", "TH")) >= TextToSpeech.LANG_AVAILABLE;
        if (ok) {
            tts.setAudioAttributes(Voice.how()); voices.clear();
            try { for (android.speech.tts.Voice v : tts.getVoices()) if (v.getLocale().getLanguage().equals("th") && !v.isNetworkConnectionRequired() && !v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) voices.add(v); } catch (RuntimeException e) { voices.clear(); }     // some engines cannot list their speakers
            voices.sort((a, b) -> a.getName().compareTo(b.getName()));
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { main.post(() -> { if (id.equals(current)) { heard = true; mute = null; } }); }
                @Override public void onDone(String id) { main.post(() -> ended(id, true)); }
                @Override public void onError(String id) { onError(id, -1); }
                @Override public void onError(String id, int code) { main.post(() -> { if (id.equals(current)) failed("อ่านไม่สำเร็จ รหัส " + code); ended(id, false); }); }
                @Override public void onStop(String id, boolean cut) { main.post(() -> ended(id, false)); }
            });
        }
        if (!ok && !triedGoogle && !GOOGLE.equals(tts.getDefaultEngine())) { triedGoogle = true; tts.shutdown(); start(GOOGLE); return; }       // the phone's own engine has no Thai, Google's may
        if (!ok && trouble.isEmpty()) trouble = s == TextToSpeech.SUCCESS ? "ไม่มีเสียงไทย" : "เปิดตัวอ่านไม่ได้";
        state = ok ? READY : NO_THAI; List<Runnable> l = new ArrayList<>(waiting); waiting.clear(); for (Runnable r : l) r.run();
    }
    private static void ended(String id, boolean ok) { if (id.equals(current)) busyUntil = 0; if (id.startsWith("file") && fileDone != null) { Consumer<Boolean> f = fileDone; fileDone = null; f.accept(ok); } }
    static void close() { if (busy() || fileDone != null) { main.postDelayed(sleep, IDLE_MS); return; } if (tts != null) tts.shutdown(); tts = null; state = ASLEEP; busyUntil = 0; waiting.clear(); mute = null; }

    static boolean busy() { return System.currentTimeMillis() < busyUntil; }
    static void stop() { mute = null; current = ""; waiting.clear(); if (state == STARTING) { tts.shutdown(); tts = null; state = ASLEEP; } if (tts != null) tts.stop(); busyUntil = 0; }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("cat", Context.MODE_PRIVATE); }
    static int pitch(Context c, int who) { return prefs(c).getInt("pitch" + who, PITCH[who]); }
    static int speakers() { return voices.size(); }
    /** Which of the phone's Thai speakers this cat uses; by default each cat gets the next one in the list. */
    static int speaker(Context c, int who) { return voices.isEmpty() ? 0 : prefs(c).getInt("speaker" + who, who) % voices.size(); }
    private static void dress(Context c, int who) {
        if (!voices.isEmpty()) tts.setVoice(voices.get(speaker(c, who)));
        tts.setPitch(pitch(c, who) / 100f); tts.setSpeechRate(PACE[who] / 100f);
    }
    /** Call only when READY. */
    static void say(Context c, int who, String line, Runnable instead) {
        String t = spoken(who, line); if (t.isEmpty()) return;
        dress(c, who); last = t; heard = false; mute = instead; current = "say" + ++serial; busyUntil = System.currentTimeMillis() + 900 + t.length() * 130L;                 // upper limit in case the engine never reports the end
        if (tts.speak(t, TextToSpeech.QUEUE_FLUSH, new Bundle(), current) != TextToSpeech.SUCCESS) { failed("ตัวอ่านไม่รับประโยค"); return; }
        String mine = current; main.postDelayed(() -> { if (mine.equals(current) && !heard) { tts.stop(); failed("ตัวอ่านเงียบ"); } }, SPEAK_MS);
    }
    static void toFile(Context c, int who, String line, File f, Consumer<Boolean> done) {
        dress(c, who); fileDone = done; if (tts.synthesizeToFile(spoken(who, line), new Bundle(), f, "file" + ++serial) != TextToSpeech.SUCCESS) { fileDone = null; done.accept(false); }
    }

    /** What is read aloud for a line in a speech bubble. Euro says "ae" and then what it means, like a beauty queen (owner's wish, 26 Dec 2026). */
    /** Name of the recorded line in res/raw, see tools/make_voice.py. */
    static String id(String spoken) { return String.format(Locale.ROOT, "%08x", spoken.hashCode()); }
    static String spoken(int who, String s) {
        s = s.replace("555", "ฮ่า ฮ่า ฮ่า").replace("CEO", "ซีอีโอ").replace("XXXL", "สามเอ็กแอล").replace("Miss Galaxy", "มิสกาแล็กซี่").replaceAll("[()~]", " ").replaceAll("\\.{2,}", ", ");
        for (String w : new String[]{"บรื้น", "แอะ", "ป้าบ", "พอ", "ง่ำ", "แว้น"}) s = s.replaceAll(w + "ๆ{2,}", w + " " + w + " " + w).replaceAll(w + "ๆ", w + " " + w);
        s = s.replaceAll("บรื้น(น+)", "บรื้น").replaceAll("พ่ออ+", "พ่อ").replaceAll("!{2,}", "!").replaceAll("\\s+", " ").trim();
        return s.matches(".*[ก-๙a-zA-Z0-9].*") ? s.replaceAll("^[ ,]+|[ ,]+$", "") : "";
    }
}
