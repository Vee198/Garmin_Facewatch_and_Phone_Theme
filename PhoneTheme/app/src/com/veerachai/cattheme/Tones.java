package com.veerachai.cattheme;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Puts the cats' notification and alarm tones into the phone's own Notifications/Alarms folders, where the sound settings and the Clock app can pick them. Needs no permission from Android 10 on. */
final class Tones {
    private Tones() {}
    static final String[] KIND = {"notify", "alarm"}, FOLDER = {"Notifications/", "Alarms/"}, THAI = {"แจ้งเตือน", "ปลุก"};
    static final String[] HELLO = {"อมิตาพุทธ โยม หมัดเกรียนมาแล้ว", "หึ... งานเสร็จยัง! ทาส!", "แอะ! (สวัสดีค่ะ Miss Galaxy ค่ะ)", "แอออ้! ลูกพ่อมาแล้ว บรื้นๆๆ"};
    /** Words of the human tones, [notification, alarm][cat]. */
    static final String[][] LINE = {{"อมิตาพุทธ มีข้อความเข้า", "มีข้อความ! อ่านเดี๋ยวนี้!", "แอะ แอะ! (มีข้อความค่ะ)", "แอออ้! มีข้อความมา"},
        {"ตื่นได้แล้วโยม! เดี๋ยวโดนหมัดเกรียน!", "ตื่น! ตื่น! ประชุมด่วน! เดี๋ยวนี้! ทาส!", "แอะ แอะ! (ตื่นได้แล้วค่ะ คนสวยรออยู่ค่ะ)", "แอออ้! ตื่นมาเลี้ยงฉัน! บรื้นๆๆ!"}};
    interface Done { void done(int saved, String error); }

    /** Saves the 8 tones: cat sounds from the app, or lines read by the phone's Thai voice with each cat's pitch. */
    static void saveAll(Context c, boolean human, Done done) {
        if (Build.VERSION.SDK_INT < 29) { done.done(0, "ต้องใช้ Android 10 ขึ้นไป"); return; }
        if (!human) { try { for (int j = 0; j < 8; j++) put(c, j / 4, j % 4, "", "ogg", "audio/ogg", c.getResources().openRawResource(Voice.raw(c, KIND[j / 4] + "_" + Scene.ID[j % 4]))); done.done(8, null); } catch (IOException | RuntimeException e) { done.done(0, e.getMessage()); } return; }
        Talker.open(c, () -> { if (Talker.state != Talker.READY) done.done(0, "เครื่องนี้ยังไม่มีเสียงอ่านภาษาไทย"); else record(c, 0, done); });
    }
    private static void record(Context c, int j, Done done) {
        if (j == 8) { done.done(8, null); return; }
        int k = j / 4, i = j % 4, own = Voice.recorded(c, i, LINE[k][i]);
        if (own != 0) { try { put(c, k, i, "_voice", "ogg", "audio/ogg", c.getResources().openRawResource(own)); } catch (IOException | RuntimeException e) { done.done(j, e.getMessage()); return; } record(c, j + 1, done); return; }
        File f = new File(c.getCacheDir(), "tone.wav"); String l = LINE[k][i];
        Talker.toFile(c, i, k == 0 ? l : l + " , " + l + " , " + l, f, ok -> {                                   // an alarm says it three times; the Clock app repeats the file
            try { if (!ok || f.length() == 0) throw new IOException("ตัวอ่านเสียงอัดไฟล์ไม่ได้"); put(c, k, i, "_human", "wav", "audio/x-wav", new FileInputStream(f)); }
            catch (IOException | RuntimeException e) { done.done(j, e.getMessage()); return; } finally { f.delete(); }
            record(c, j + 1, done);
        });
    }
    private static void put(Context c, int k, int i, String tag, String ext, String mime, InputStream from) throws IOException {
        ContentResolver r = c.getContentResolver(); Uri all = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        String name = "CatTheme_" + KIND[k] + "_" + Scene.ID[i] + tag + "." + ext; Uri to = null; boolean fresh = false;
        try (Cursor q = r.query(all, new String[]{"_id"}, "_display_name=? AND relative_path=?", new String[]{name, FOLDER[k]}, null)) { if (q != null && q.moveToFirst()) to = ContentUris.withAppendedId(all, q.getLong(0)); }        // saved before: write over it, no copies
        if (to == null) {
            ContentValues v = new ContentValues(); v.put("_display_name", name); v.put("title", MainActivity.NAMES[i + 1] + " " + THAI[k]); v.put("mime_type", mime); v.put("relative_path", FOLDER[k]);
            v.put(MediaStore.Audio.Media.IS_NOTIFICATION, k == 0); v.put(MediaStore.Audio.Media.IS_ALARM, k == 1); to = r.insert(all, v); fresh = true;
        }
        if (to == null) throw new IOException("สร้างไฟล์เสียงไม่ได้");
        try (InputStream in = from; OutputStream out = r.openOutputStream(to, "wt")) {
            if (out == null) throw new IOException("เขียนไฟล์เสียงไม่ได้");
            byte[] b = new byte[65536]; for (int m; (m = in.read(b)) > 0; ) out.write(b, 0, m);
        } catch (IOException e) { if (fresh) r.delete(to, null, null); throw e; }
    }
}
