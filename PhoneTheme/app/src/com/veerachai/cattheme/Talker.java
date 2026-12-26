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
    static void open(Context c, Runnable then) {
        main.removeCallbacks(sleep); main.postDelayed(sleep, IDLE_MS);
        if (state == READY || state == NO_THAI && tts != null) { then.run(); return; }
        waiting.add(then); if (state == STARTING) return;
        state = STARTING; tts = new TextToSpeech(c.getApplicationContext(), s -> main.post(() -> started(s)));
    }
    static void started(int s) {
        if (tts == null || state != STARTING) return;
        boolean ok = s == TextToSpeech.SUCCESS && tts.setLanguage(new Locale("th", "TH")) >= TextToSpeech.LANG_AVAILABLE;
        if (ok) {
            tts.setAudioAttributes(Voice.how()); voices.clear();
            try { for (android.speech.tts.Voice v : tts.getVoices()) if (v.getLocale().getLanguage().equals("th") && !v.isNetworkConnectionRequired() && !v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) voices.add(v); } catch (RuntimeException e) { voices.clear(); }     // some engines cannot list their speakers
            voices.sort((a, b) -> a.getName().compareTo(b.getName()));
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) { main.post(() -> ended(id, true)); }
                @Override public void onError(String id) { main.post(() -> ended(id, false)); }
                @Override public void onStop(String id, boolean cut) { main.post(() -> ended(id, false)); }
            });
        }
        state = ok ? READY : NO_THAI; List<Runnable> l = new ArrayList<>(waiting); waiting.clear(); for (Runnable r : l) r.run();
    }
    private static void ended(String id, boolean ok) { if (id.equals(current)) busyUntil = 0; if (id.startsWith("file") && fileDone != null) { Consumer<Boolean> f = fileDone; fileDone = null; f.accept(ok); } }
    static void close() { if (busy() || fileDone != null) { main.postDelayed(sleep, IDLE_MS); return; } if (tts != null) tts.shutdown(); tts = null; state = ASLEEP; busyUntil = 0; waiting.clear(); }

    static boolean busy() { return System.currentTimeMillis() < busyUntil; }
    static void stop() { waiting.clear(); if (state == STARTING) { tts.shutdown(); tts = null; state = ASLEEP; } if (tts != null) tts.stop(); busyUntil = 0; }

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
    static void say(Context c, int who, String line) {
        String t = spoken(who, line); if (t.isEmpty()) return;
        dress(c, who); last = t; current = "say" + ++serial; busyUntil = System.currentTimeMillis() + 900 + t.length() * 130L;                 // upper limit in case the engine never reports the end
        if (tts.speak(t, TextToSpeech.QUEUE_FLUSH, new Bundle(), current) != TextToSpeech.SUCCESS) busyUntil = 0;
    }
    static void toFile(Context c, int who, String line, File f, Consumer<Boolean> done) {
        dress(c, who); fileDone = done; if (tts.synthesizeToFile(spoken(who, line), new Bundle(), f, "file" + ++serial) != TextToSpeech.SUCCESS) { fileDone = null; done.accept(false); }
    }

    /** What is read aloud for a line in a speech bubble. Euro says only "ae": the part in brackets stays on screen as her subtitle. */
    static String spoken(int who, String s) {
        if (who == Scene.EURO) s = s.replaceAll("\\([^)]*\\)", " ");
        s = s.replace("555", "ฮ่า ฮ่า ฮ่า").replace("CEO", "ซีอีโอ").replace("XXXL", "สามเอ็กแอล").replace("Miss Galaxy", "มิสกาแล็กซี่").replaceAll("[()~]", " ").replaceAll("\\.{2,}", ", ");
        for (String w : new String[]{"บรื้น", "แอะ", "ป้าบ", "พอ", "ง่ำ", "แว้น"}) s = s.replaceAll(w + "ๆ{2,}", w + " " + w + " " + w).replaceAll(w + "ๆ", w + " " + w);
        s = s.replaceAll("บรื้น(น+)", "บรื้น").replaceAll("พ่ออ+", "พ่อ").replaceAll("!{2,}", "!").replaceAll("\\s+", " ").trim();
        return s.matches(".*[ก-๙a-zA-Z0-9].*") ? s.replaceAll("^[ ,]+|[ ,]+$", "") : "";
    }
}
