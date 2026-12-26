package com.veerachai.cattheme;

import java.util.Random;

/** How each cat takes it when you play with it. Used by the widgets and by the play screen, so they always agree. */
public final class Tease {
    public static final int HEAD = 0, BELLY = 1, PAW = 2, TAIL = 3;
    static final long FORGET_MS = 12000;                                  // left alone this long, the cat is calm again
    /** Belly tickles each cat puts up with before it bites: Highlow bites at once, Euro loves it. */
    static final int[] PATIENCE = {1, 2, 5, 2};
    static final String[][][] SAY = {   // [cat][head, belly, bite, paw, tail]
        {{"เออ ลูบต่อดิ", "สาธุ ขวาอีกนิด"}, {"555 จั๊กจี้", "กล้าดียังไง"}, {"งั่ม! ได้นิ้วแล้ว", "กัดก่อน ถามทีหลัง"}, {"หมัดเกรียน! ป้าบ!", "ฝ่ามืออรหันต์!"}, {"ดึงหาง? มีเรื่อง!", "เดี๋ยวฟ้องกวนอิม!"}},
        {{"อืม... ผ่าน", "...ลูบต่อ อย่าพูด"}, {"อย่า! เสียภาพ CEO", "555 พอๆๆ"}, {"งั่ม! หักเงินเดือน", "กัดแล้วนะ ทาส!"}, {"คัน! เกาให้หน่อย!", "งานเสร็จยัง! ทาส!"}, {"ใครจับหาง! ใคร!", "ประชุมด่วนเดี๋ยวนี้!"}},
        {{"แอะ~ (ลูบอีกค่ะ)", "แอะ (รักนะคะ)"}, {"แอะๆๆ (เกาต่อค่ะ)", "แอะ! (ห้ามหยุดค่ะ)", "แอะ~ (ตรงนั้นแหละค่ะ)"}, {"แอะ! งั่ม!", "แอะ (ขอชิมนิ้วค่ะ)"}, {"แอะ! (มงลงแล้วค่ะ)", "แอะ (จับมือกันนะคะ)"}, {"แอะ? (หางอวบไหมคะ)", "แอะ!! (ไม่เอาหางค่ะ)"}},
        {{"บรื้น~ เบาๆ มงกุฎ", "บรื้นๆๆ ต่อสิ"}, {"แอออ้! ใครให้จับ", "หึ... ก็ได้"}, {"งั่ม! สมน้ำหน้า", "กัดให้ผีเข้า"}, {"แอออ้! อย่ายุ่ง", "ผีสิงมาแล้ว~"}, {"บรื้นๆๆ! ออกไป!", "ฟ้องพ่อแน่!"}}};
    /** The sound that goes with each kind of touch, same order. Ferrero's purr is her engine; Chiro's paw means an itch. */
    static final String[][] SOUND = {{"highlow_love", "highlow_laugh", "highlow_bite", "highlow_angry", "highlow_angry"}, {"chiro_love", "chiro_laugh", "chiro_bite", "chiro_scratch", "chiro_angry"}, {"euro_love", "euro_laugh", "euro_bite", "euro_talk2", "euro_angry"}, {"ferrero_love", "ferrero_angry", "ferrero_bite", "ferrero_talk2", "ferrero_rev"}};

    public static final class Reply { public final String pose, say, sound; Reply(String p, String s, String v) { pose = p; say = s; sound = v; } }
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
    private Reply reply(String pose, int line) { String[] s = SAY[who][line]; return new Reply(pose, s[rnd.nextInt(s.length)], SOUND[who][line]); }

    /** Part of the sitting cat at (x, y), 0..1 of its square picture. Lying down, everything but the head is belly. */
    public static int zone(float x, float y, boolean lying) {
        if (lying) return x < .42f ? HEAD : BELLY;
        if (x > .74f && y > .45f) return TAIL;
        return y < .52f ? HEAD : y < .86f ? BELLY : PAW;
    }
}
