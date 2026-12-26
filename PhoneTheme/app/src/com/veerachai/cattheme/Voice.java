package com.veerachai.cattheme;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import java.util.HashMap;
import java.util.HashSet;

/** Plays the short sounds in res/raw (made by tools/make_sounds.py) at media volume. Silent when the phone is on silent/vibrate, in Do Not Disturb, in a call, or when switched off in the app. */
public final class Voice {
    private static SoundPool pool;
    private static final HashMap<String, Integer> ids = new HashMap<>();
    private static final HashSet<Integer> ready = new HashSet<>();
    private static final HashMap<Integer, Long> waiting = new HashMap<>();   // asked for before it finished loading, and when
    private static MediaPlayer sample; private static String sampleName = "";
    static String last = "";                                                  // the newest sound that was allowed to play (for the tests)
    private Voice() {}

    static boolean on(Context c) { return c.getSharedPreferences("cat", Context.MODE_PRIVATE).getBoolean("sound", true); }
    /** The phone itself asks for silence. */
    static boolean phoneSilent(Context c) {
        AudioManager a = c.getSystemService(AudioManager.class); NotificationManager n = c.getSystemService(NotificationManager.class);
        return a.getRingerMode() != AudioManager.RINGER_MODE_NORMAL || a.getMode() != AudioManager.MODE_NORMAL || n.getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL;
    }
    static AudioAttributes how() { return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(); }
    static int raw(Context c, String name) { return c.getResources().getIdentifier(name, "raw", c.getPackageName()); }

    private static synchronized int load(Context c, String name) {
        if (pool == null) {
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(how()).build();
            pool.setOnLoadCompleteListener((p, id, status) -> { synchronized (Voice.class) {
                if (status != 0) return; ready.add(id); Long t = waiting.remove(id);
                if (t != null && System.currentTimeMillis() - t < 700) start(id, level.getOrDefault(id, 1f)); } });          // too late is worse than silent
        }
        Integer id = ids.get(name); if (id == null) { id = pool.load(c.getApplicationContext(), raw(c, name), 1); ids.put(name, id); }
        return id;
    }
    /** Loads a cat's sounds ahead, so the first touch answers at once. */
    static void warm(Context c, int who) { for (String k : new String[]{"talk1", "talk2", "talk3", "love", "laugh", "bite", "angry", "sad"}) load(c, Scene.ID[who] + "_" + k); if (who == Scene.FERRERO) load(c, "ferrero_rev"); if (who == Scene.CHIRO) load(c, "chiro_scratch"); load(c, "pow"); }

    /** Human speech (default) or cat sounds. */
    static boolean human(Context c) { return c.getSharedPreferences("cat", Context.MODE_PRIVATE).getBoolean("human", true); }
    /** With a human voice only these kinds of sound stay, quietly underneath: purr, engine, scratching, biting, punches. */
    static String effect(String sound) { return sound.equals("highlow_angry") ? "pow" : sound.equals("pow") || sound.equals("crunch") || sound.endsWith("_love") || sound.endsWith("_rev") || sound.endsWith("_scratch") || sound.endsWith("_bite") ? sound : null; }
    /** A cat says a line. Without a Thai voice in the phone it falls back to the cat sound. */
    static void say(Context c, int who, String line, String sound) {
        if (sound == null || !on(c) || phoneSilent(c)) return;
        if (!human(c) || line == null) { play(c, sound); return; }
        String e = effect(sound); long asked = System.currentTimeMillis(); last = sound;
        Talker.open(c, () -> {
            if (Talker.state != Talker.READY) { play(c, sound); return; }
            if (System.currentTimeMillis() - asked > 2500) return;                                // the engine woke up too late for this line
            if (e != null) play(c, e, e.equals("pow") ? .8f : .3f);
            Talker.say(c, who, line);
        });
    }
    static boolean busy() { return Talker.busy(); }

    static void play(Context c, String name) { play(c, name, 1); }
    private static synchronized void play(Context c, String name, float v) {
        if (name == null || !on(c) || phoneSilent(c)) return;
        last = name; int id = load(c, name); level.put(id, v);
        if (ready.contains(id)) start(id, v); else waiting.put(id, System.currentTimeMillis());
    }
    private static final int[] streams = new int[4]; private static int slot;
    private static final HashMap<Integer, Float> level = new HashMap<>();
    private static void start(int id, float v) { streams[slot++ % 4] = pool.play(id, v, v, 1, 0, 1); }
    /** Stops everything now: before listening to the owner, and when a screen closes. */
    static synchronized void cut() { Talker.stop(); waiting.clear(); if (pool != null) for (int s : streams) if (s != 0) pool.stop(s); }
    /** Listen to a notification or alarm tone in the settings; the same button again stops it. */
    static void listen(Context c, String name) {
        boolean again = sample != null && sampleName.equals(name); hush(); if (again) return;
        sample = MediaPlayer.create(c, raw(c, name), how(), 0); sampleName = name;
        if (sample != null) { sample.setOnCompletionListener(m -> hush()); sample.start(); }
    }
    static void hush() { if (sample != null) { sample.release(); sample = null; } }
}
