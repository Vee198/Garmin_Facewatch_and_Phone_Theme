package com.veerachai.cattheme;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import java.util.HashMap;
import java.util.HashSet;

/** Plays the short sounds in res/raw (made by tools/make_sounds.py) at media volume. The wallpaper and the widgets follow silent/vibrate/Do Not Disturb unless told otherwise; inside the app the cats always answer, like a game. Never during a call. */
public final class Voice {
    private static SoundPool pool;
    private static final HashMap<String, Integer> ids = new HashMap<>();
    private static final HashSet<Integer> ready = new HashSet<>();
    private static final HashMap<Integer, Long> waiting = new HashMap<>();   // asked for before it finished loading, and when
    private static MediaPlayer sample; private static String sampleName = "";
    static String last = "";                                                  // the newest sound that was allowed to play (for the tests)
    private Voice() {}

    static boolean on(Context c) { return c.getSharedPreferences("cat", Context.MODE_PRIVATE).getBoolean("sound", true); }
    static boolean ringerOff(Context c) { return c.getSystemService(AudioManager.class).getRingerMode() != AudioManager.RINGER_MODE_NORMAL || c.getSystemService(NotificationManager.class).getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL; }
    static boolean inCall(Context c) { return c.getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL; }
    static int volume(Context c) { return c.getSystemService(AudioManager.class).getStreamVolume(AudioManager.STREAM_MUSIC); }
    static boolean muted(Context c) { return inCall(c) || !(c instanceof Activity) && ringerOff(c) && !c.getSharedPreferences("cat", Context.MODE_PRIVATE).getBoolean("always", false); }
    static int broken;                                                         // sound files the phone could not load
    static AudioAttributes how() { return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(); }
    static int raw(Context c, String name) { return c.getResources().getIdentifier(name, "raw", c.getPackageName()); }

    private static synchronized int load(Context c, String name) {
        if (pool == null) {
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(how()).build();
            pool.setOnLoadCompleteListener((p, id, status) -> { synchronized (Voice.class) {
                if (status != 0) { broken++; return; } ready.add(id); Long t = waiting.remove(id);
                if (t != null && System.currentTimeMillis() - t < 1500) start(id, level.getOrDefault(id, 1f)); } });          // too late is worse than silent
        }
        Integer id = ids.get(name); if (id == null) { id = pool.load(c.getApplicationContext(), raw(c, name), 1); ids.put(name, id); }
        return id;
    }
    /** Loads a cat's sounds ahead, so the first touch answers at once. */
    static void warm(Context c, int who) { for (String k : new String[]{"talk1", "talk2", "talk3", "love", "laugh", "bite", "angry", "sad"}) load(c, Scene.ID[who] + "_" + k); if (who == Scene.FERRERO) load(c, "ferrero_rev"); if (who == Scene.CHIRO) load(c, "chiro_scratch"); load(c, "pow"); }

    static void warmAll(Context c) { for (int i = 0; i < 4; i++) warm(c, i); }
    /** Human speech (default) or cat sounds. */
    static boolean human(Context c) { return c.getSharedPreferences("cat", Context.MODE_PRIVATE).getBoolean("human", true); }
    /** With a human voice only these kinds of sound stay, quietly underneath: purr, engine, scratching, biting, punches. */
    static String effect(String sound) { return sound.equals("highlow_angry") ? "pow" : sound.equals("pow") || sound.equals("crunch") || sound.endsWith("_love") || sound.endsWith("_rev") || sound.endsWith("_scratch") || sound.endsWith("_bite") ? sound : null; }
    /** A cat says a line. Without a Thai voice in the phone it falls back to the cat sound. */
    static void say(Context c, int who, String line, String sound) {
        if (sound == null || !on(c) || muted(c)) return;
        if (!human(c) || line == null) { play(c, sound); return; }
        int own = recorded(c, who, line); if (own != 0) { last = sound; Talker.stop(); if (sound.equals("pow")) play(c, sound); speech(c, who, own); return; }
        String e = effect(sound); long asked = System.currentTimeMillis(); last = sound;
        Talker.open(c, () -> {
            if (Talker.state != Talker.READY) { play(c, sound); return; }
            if (System.currentTimeMillis() - asked > 7000) { play(c, sound); return; }              // the engine took too long
            quietSpeech(); if (e != null) play(c, e, e.equals("pow") ? .8f : .3f);
            Talker.say(c, who, line, () -> play(c, sound));
        });
    }
    static boolean busy() { return Talker.busy() || System.currentTimeMillis() < speechEnd; }
    private static MediaPlayer speech; private static long speechEnd; static int lastRecorded;
    /** Euro and Ferrero have voices of their own inside the app. 0 = this line has none, or the owner chose a speaker of the phone. */
    static int recorded(Context c, int who, String line) { return c.getSharedPreferences("cat", Context.MODE_PRIVATE).getBoolean("phone" + who, false) ? 0 : raw(c, "say_" + Scene.ID[who] + "_" + Talker.id(Talker.spoken(who, line))); }
    static void speech(Context c, int who, int id) {
        quietSpeech(); lastRecorded = id; speech = MediaPlayer.create(c.getApplicationContext(), id, how(), 0); if (speech == null) { broken++; return; }
        float p = Talker.pitch(c, who) / (float) Talker.PITCH[who]; if (Math.abs(p - 1) > .02f) try { speech.setPlaybackParams(new android.media.PlaybackParams().setPitch(p)); } catch (RuntimeException e) { /* plays unchanged */ }      // the slider, relative to the recording
        speechEnd = System.currentTimeMillis() + Math.min(8000, speech.getDuration()) + 100; speech.setOnCompletionListener(m -> { if (m == speech) quietSpeech(); }); speech.start();
    }
    private static void quietSpeech() { if (speech != null) { speech.release(); speech = null; } speechEnd = 0; }

    static void play(Context c, String name) { play(c, name, 1); }
    private static synchronized void play(Context c, String name, float v) {
        if (name == null || !on(c) || muted(c)) return;
        last = name; int id = load(c, name); level.put(id, v);
        if (ready.contains(id)) start(id, v); else waiting.put(id, System.currentTimeMillis());
    }
    private static final int[] streams = new int[4]; private static int slot;
    private static final HashMap<Integer, Float> level = new HashMap<>();
    private static void start(int id, float v) { streams[slot++ % 4] = pool.play(id, v, v, 1, 0, 1); }
    /** Stops everything now: before listening to the owner, and when a screen closes. */
    static synchronized void cut() { Talker.stop(); quietSpeech(); waiting.clear(); if (pool != null) for (int s : streams) if (s != 0) pool.stop(s); }
    /** Listen to a notification or alarm tone in the settings; the same button again stops it. */
    static void listen(Context c, String name) {
        boolean again = sample != null && sampleName.equals(name); hush(); if (again) return;
        sample = MediaPlayer.create(c, raw(c, name), how(), 0); sampleName = name;
        if (sample != null) { sample.setOnCompletionListener(m -> hush()); sample.start(); }
    }
    static void hush() { if (sample != null) { sample.release(); sample = null; } }
}
