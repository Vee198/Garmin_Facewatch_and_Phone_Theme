package com.veerachai.cattheme;

import java.util.Random;

/** How each cat takes it when you play with it. Used by the widgets and by the play screen, so they always agree. */
public final class Tease {
    public static final int HEAD = 0, BELLY = 1, PAW = 2, TAIL = 3;
    static final long FORGET_MS = 12000;                                  // left alone this long, the cat is calm again
    /** Belly tickles each cat puts up with before it bites: Highlow bites at once, Euro loves it. */
    static final int[] PATIENCE = {1, 2, 5, 2};
    static final String[][][] SAY = {   // [cat][head, belly, bite, paw, tail]
        {{"เออ ลูบต่อดิ", "ขวาอีกนิด"}, {"555 จั๊กจี้", "กล้าดียังไง"}, {"งั่ม! ได้นิ้วแล้ว", "กัดก่อน ถามทีหลัง"}, {"ตบทีเดียวหลับ", "อย่าจับมือ!"}, {"ดึงหาง? โหม่งนะ!", "มีเรื่องเหรอ"}},
        {{"อืม... ผ่าน", "เลื่อนประชุมก่อน"}, {"อย่า! เสียภาพ CEO", "555 พอๆๆ"}, {"งั่ม! หักเงินเดือน", "กัดแล้วนะ ทาส!"}, {"ห้ามจับมือผู้บริหาร", "งานเสร็จยัง ทาส!"}, {"ใครอนุญาตให้จับหาง!", "ประชุมด่วน เดี๋ยวนี้!"}},
        {{"ลูบสิ รออะไร", "ชมว่าสวยด้วย"}, {"เกาต่อ ห้ามหยุด", "พุงนางงามนะ", "ตรงนั้นแหละ~"}, {"พอ! งั่ม!", "มือใหญ่จัง ขอกัด"}, {"มงลงแล้วค่ะ!", "โบกมือให้ทาส"}, {"หางนี้ระดับจักรวาล", "จ้องหน้าหาเรื่อง?"}},
        {{"ระวังมงกุฎ", "ลูบเบาๆ สิ"}, {"ใครให้จับพุง", "หึ... ก็ได้"}, {"งั่ม! สมน้ำหน้า", "กัดให้ผีเข้า"}, {"อย่ามายุ่ง", "ผีสิงมาแล้ว~"}, {"หางฉัน! ออกไป!", "คืนนี้เจอกัน~"}}};

    public static final class Reply { public final String pose, say; Reply(String p, String s) { pose = p; say = s; } }
    public final int who; public int count; public long last;
    private final Random rnd;
    public Tease(int who, int count, long last, Random rnd) { this.who = who; this.count = count; this.last = last; this.rnd = rnd; }

    /** One touch. pose is the picture name: pet, belly, bite or trick. */
    public Reply touch(int zone, long now) {
        if (now - last > FORGET_MS || now < last) count = 0;
        last = now;
        if (zone == HEAD) { count = Math.max(0, count - 1); return reply("pet", 0); }
        if (zone == PAW) return reply("trick", 3);
        if (zone == TAIL) { count++; return reply("trick", 4); }
        if (++count > PATIENCE[who]) { count = 0; return reply("bite", 2); }
        return reply("belly", 1);
    }
    private Reply reply(String pose, int line) { String[] s = SAY[who][line]; return new Reply(pose, s[rnd.nextInt(s.length)]); }

    /** Part of the sitting cat at (x, y), 0..1 of its square picture. Lying down, everything but the head is belly. */
    public static int zone(float x, float y, boolean lying) {
        if (lying) return x < .42f ? HEAD : BELLY;
        if (x > .74f && y > .45f) return TAIL;
        return y < .52f ? HEAD : y < .86f ? BELLY : PAW;
    }
}
