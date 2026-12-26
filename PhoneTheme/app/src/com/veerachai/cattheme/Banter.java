package com.veerachai.cattheme;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** What the cats say to each other and what they answer when spoken to. Pure rules, no drawing: used by the wallpaper and by the talking screens.
 *  Characters are the owner's own words (26 Dec 2026): Chiro = quiet CEO who screams, scratches and talks too much; Euro = XXXL girl, says only "แอะ", cuddly;
 *  Highlow = shaolin monk of the bodhisattva Guanyin, plays rough, has never once beaten Chiro; Ferrero = daddy's haunted princess, "แอออ้", grumpy, revs like an engine. */
public final class Banter {
    static final int H = Scene.HIGHLOW, C = Scene.CHIRO, E = Scene.EURO, F = Scene.FERRERO;
    /** mood: talk hit butt hurt love laugh angry rev scratch eat sleep spook. at = milliseconds from the start of the scene. */
    public static final class Step {
        public final int at, who; public final String mood, sound, say;
        Step(int at, int who, String mood, String sound, String say) { this.at = at; this.who = who; this.mood = mood; this.sound = sound; this.say = say; }
    }
    static final int SHOW_MS = 2600;                                                                    // how long one line stays
    private static Step s(int at, int who, String mood, String sound, String say) { return new Step(at, who, mood, sound.contains("_") || sound.equals("pow") || sound.equals("crunch") ? sound : Scene.ID[who] + "_" + sound, say); }

    static final Step[][] FIGHTS = {                                                                    // Chiro wins every one of them
        {s(0, H, "talk", "talk3", "อมิตาพุทธ... ขอท้า CEO"), s(2100, C, "talk", "talk3", "หึ... เข้ามาเลย ทาส!"), s(4300, H, "hit", "angry", "หมัดเกรียน! ป้าบ!"), s(5700, C, "hit", "angry", "หมัดผู้บริหาร!!!"), s(6500, H, "hurt", "pow", "โอ๊ย!"), s(7900, H, "hurt", "sad", "เจ้าแม่กวนอิมช่วยด้วย"), s(10000, C, "scratch", "scratch", "แพ้อีกละ... คันด้วย")},
        {s(0, H, "butt", "pow", "โหม่ง! ทดสอบระบบ"), s(1500, C, "angry", "talk2", "ใครโหม่ง! ใคร! ใครอนุญาต!"), s(3700, H, "laugh", "laugh", "555 แน่จริงมาดิ"), s(5500, C, "hit", "angry", "มาแล้ว! ป้าบๆๆ!"), s(6300, H, "hurt", "pow", "ขอเวลานอก!"), s(8100, H, "hurt", "sad", "ครั้งหน้าเอาคืนแน่"), s(10100, C, "talk", "talk1", "พูดแบบนี้ทุกครั้ง")},
        {s(0, C, "talk", "talk2", "เปี๊ยก! รายงานอยู่ไหน!"), s(2200, H, "hit", "angry", "รายงานอยู่ที่หมัดนี่!"), s(3600, C, "hit", "angry", "ไล่ออก! ป้าบ!"), s(4400, H, "hurt", "pow", "อั้ก!"), s(6000, E, "love", "talk3", "แอะๆๆ (กอดปลอบนะคะ)"), s(8200, H, "hurt", "sad", "ศิษย์วัดขอยอมแพ้")}};
    static final Step[][] CHATS = {
        {s(0, E, "love", "talk2", "แอะ แอะ (ขอเบียดหน่อยค่ะ)"), s(2000, F, "angry", "angry", "แอออ้! อย่ามาเบียด!"), s(4000, E, "love", "talk3", "แอะๆๆ (เบียดอยู่ดีค่ะ)"), s(6200, F, "rev", "love", "บรื้น... ก็ได้ แป๊บเดียว")},
        {s(0, F, "rev", "rev", "บรื้นๆๆๆๆๆ!"), s(2600, C, "angry", "talk3", "ใครเบิ้ลเครื่อง! ประชุมอยู่!"), s(4900, F, "talk", "talk2", "แอออ้! พ่อไม่ว่าสักคำ"), s(7000, H, "laugh", "laugh", "555 แว้นทั้งบ้าน")},
        {s(0, C, "scratch", "scratch", "คัน... ขอเกาแป๊บ"), s(2000, E, "love", "talk1", "แอะ? (เกาให้ไหมคะ)"), s(3900, C, "talk", "talk2", "ไม่ต้อง! ฟังก่อน! เรื่องงบ!"), s(6100, H, "sleep", "talk1", "พูดมากจัง หลับดีกว่า")},
        {s(0, H, "laugh", "talk2", "ผีแก้มแหลม~ ผีแก้มแหลม~"), s(2100, F, "spook", "talk3", "คืนนี้... เจอกัน..."), s(4300, H, "hurt", "sad", "อมิตาพุทธ! ผีหลอก!"), s(6500, F, "laugh", "laugh", "แอออ้ 555 สมน้ำหน้า")},
        {s(0, E, "love", "talk3", "แอะๆๆ (หิวแล้วค่ะ)"), s(2200, C, "talk", "talk1", "งบอาหารหมดแล้ว"), s(4200, E, "angry", "angry", "แอะ!! (ว่าไงนะคะ)"), s(6200, C, "hurt", "sad", "...อนุมัติ 2 ชาม"), s(8200, E, "eat", "crunch", "แอะ แอะ (อร่อยค่ะ)")},
        {s(0, E, "love", "talk2", "แอะ (ขอกอดหลวงจีนค่ะ)"), s(2000, H, "talk", "talk3", "สีกา... อาตมาหายใจไม่ออก"), s(4300, E, "love", "love", "แอะ~ (ไม่ปล่อยค่ะ)")},
        {s(0, F, "angry", "talk1", "แอออ้! ลำโพงฉัน!"), s(2000, C, "talk", "talk1", "เป็นทรัพย์สินบริษัท"), s(4100, F, "rev", "rev", "บรื้นๆๆๆ! พ่อออ!"), s(6900, C, "scratch", "scratch", "...ยกให้ก็ได้")}};
    static Step[] fight(Random r) { return FIGHTS[r.nextInt(FIGHTS.length)]; }
    static Step[] any(Random r) { return r.nextInt(3) == 0 ? fight(r) : CHATS[r.nextInt(CHATS.length)]; }
    /** A scene in which this cat speaks first. */
    static Step[] startedBy(int who, Random r) {
        List<Step[]> l = new ArrayList<>(); for (Step[] x : FIGHTS) if (x[0].who == who) l.add(x); for (Step[] x : CHATS) if (x[0].who == who) l.add(x);
        return l.get(r.nextInt(l.size()));
    }
    static int length(Step[] x) { return x[x.length - 1].at + SHOW_MS; }

    // ------------------------------------------------------------------ being spoken to
    static final String[][] NAME = {{"เปี๊ยก", "เปี้ยก", "เปียก", "ไฮโล", "ไฮโซ", "highlow", "high low", "หลวงจีน"}, {"ชิโร่", "ชิโร", "ซิโร่", "ซีโร่", "ซีอีโอ", "ceo", "chiro", "shiro"}, {"รถถัง", "ยูโร", "euro"}, {"เฟอเรโร่", "เฟอเรโร", "เฟอร์เรโร่", "เฟอร์เรโร", "เฟเรโร่", "เฟเรโร", "ferrero", "เฟอ"}};
    static final int FIGHT = 0, REV = 1, FOOD = 2, LOVE = 3, PRAISE = 4, FAT = 5, SLEEP = 6, SCOLD = 7, WORK = 8, HELLO = 9, OTHER = 10;
    static final String[][] WORDS = {{"ต่อย", "ตีกัน", "สู้", "ชก"}, {"เบิ้ล", "บรื้น", "บรึ้น", "แว้น", "เครื่อง"}, {"หิว", "กิน", "ข้าว", "ขนม", "อาหาร", "ปลา"}, {"รัก", "คิดถึง", "จุ๊บ", "กอด", "หอม"}, {"สวย", "น่ารัก", "หล่อ", "เก่ง", "เท่"}, {"อ้วน", "อวบ", "ตุ้ย", "ลดน้ำหนัก"}, {"นอน", "ง่วง", "ฝันดี"}, {"หยุด", "เงียบ", "ดื้อ", "ซน", "ดุ"}, {"งาน", "ประชุม", "เงินเดือน", "เหนื่อย"}, {"สวัสดี", "หวัดดี", "ฮัลโหล", "ว่าไง", "ทำอะไร"}};
    /** ANSWER[topic][cat] = {mood, sound, line, line}. */
    static final String[][][] ANSWER = {
        {{"hit", "angry", "ท้าใคร! หมัดเกรียนมาแล้ว!", "ขอท้า CEO... อีกรอบ"}, {"hit", "angry", "ใครอยากโดนหมัดผู้บริหาร!", "ชนะมาตลอด ไม่มีแพ้"}, {"angry", "angry", "แอะ! (นั่งทับเลยนะคะ)", "แอะ (กอดแทนได้ไหมคะ)"}, {"angry", "angry", "แอออ้! อย่าให้ผีขึ้น!", "ฟ้องพ่อแน่!"}},
        {{"laugh", "laugh", "หลวงจีนไม่แว้น 555", "ของแท้ต้องเฟอเรโร่"}, {"angry", "talk3", "ห้ามเบิ้ลในที่ประชุม!", "เสียงดัง! ฉันดังได้คนเดียว!"}, {"love", "love", "แอะ... (เคลิ้มเลยค่ะ)", "แอะ (รถถังไม่เบิ้ลค่ะ)"}, {"rev", "rev", "บรื้นๆๆๆๆๆ!", "บรื้นนน! หลบไป!"}},
        {{"eat", "talk2", "อาตมาฉันได้ทั้งวัน", "เนื้อมีไหม ศิษย์วัดหิว"}, {"talk", "talk2", "ชามว่าง! ชามว่าง! ชามว่าง!", "อนุมัติงบขนมด่วน!"}, {"love", "talk3", "แอะๆๆๆ! (สามชามค่ะ)", "แอะ! (ถามได้ หิวสิคะ)"}, {"talk", "talk2", "แอออ้! ป้อนด้วย", "ของแพงเท่านั้นนะ"}},
        {{"love", "love", "อย่ามาซึ้ง... อีกทีดิ", "รักก็ลูบหัวดิ"}, {"love", "love", "อืม... รับทราบ", "บันทึกในวาระแล้ว"}, {"love", "love", "แอะ~ แอะ~ (กอดเลยค่ะ)", "แอะ (รักที่สุดเลยค่ะ)"}, {"rev", "love", "บรื้น~ รู้อยู่แล้ว", "ลูกพ่อก็ต้องรักสิ"}},
        {{"laugh", "laugh", "แน่นอน ศิษย์มีครู", "555 เท่ใช่ไหมล่ะ"}, {"talk", "talk1", "ขึ้นเงินเดือนให้... ไม่ได้", "CEO ก็งี้แหละ"}, {"love", "talk3", "แอะ! (Miss Galaxy ค่ะ)", "แอะ (รู้ตัวอยู่แล้วค่ะ)"}, {"talk", "talk1", "แอออ้~ ก็ลูกสาวคนสวย", "ชมอีก สั่ง!"}},
        {{"angry", "angry", "นี่กล้ามเนื้อ!", "พลังลมปราณล้วนๆ"}, {"angry", "talk3", "พูดถึงใคร! ระวังตำแหน่ง!", "ฉันแค่ขนฟู"}, {"laugh", "laugh", "แอะ! (XXXL แล้วไงคะ)", "แอะๆ (อวบอย่างมีมงค่ะ)"}, {"angry", "angry", "แอออ้! ขนล้วนๆ!", "ใครอ้วน! จำหน้าไว้แล้ว"}},
        {{"sleep", "talk3", "นั่งสมาธิ... ครอก", "ฝันว่าชนะ CEO"}, {"talk", "talk2", "ยังนอนไม่ได้! ยังบ่นไม่จบ!", "ตีห้าเจอกัน จะแหกปากปลุก"}, {"love", "love", "แอะ (นอนทับนะคะ)", "แอะ~ (ขอซุกด้วยค่ะ)"}, {"sleep", "love", "บนลำโพงที่เดิม", "คืนนี้... ผีออก"}},
        {{"laugh", "laugh", "ไม่ฟัง 555", "ทำไมอะ จะทำอีก"}, {"talk", "talk2", "ฉันไม่ได้เสียงดัง! ฉันพูดปกติ!", "ใครสั่ง CEO ได้! ใคร!"}, {"hurt", "sad", "แอะ... (งอนแล้วค่ะ)", "แอะ (กอดก่อนค่อยดุค่ะ)"}, {"angry", "angry", "แอออ้! ดุทำไม!", "ผีขึ้นแล้วนะ!"}},
        {{"talk", "talk3", "ปล่อยวางเถอะโยม", "ต่อยหัวหน้าให้ไหม"}, {"talk", "talk2", "งานเสร็จยัง! ยัง! ใช่ไหม!", "ประชุมเดี๋ยวนี้! เอาขนมมาด้วย!"}, {"love", "talk2", "แอะ แอะ (พักก่อนนะคะ)", "แอะ (มา ซบพุงค่ะ)"}, {"talk", "talk1", "ทำงานไป หาเงินมาเลี้ยงฉัน", "แอออ้ ปิดคอมมาเล่นกัน"}},
        {{"talk", "talk1", "ว่าไง มีเรื่องเหรอ", "อมิตาพุทธ โยม"}, {"talk", "talk1", "มีธุระอะไร ว่ามา", "นัดไว้หรือเปล่า"}, {"love", "talk2", "แอะ แอะ! (มาแล้วเหรอคะ)", "แอะ! (อุ้มหน่อยค่ะ)"}, {"talk", "talk1", "แอออ้~ มาช้านะ", "พ่อมาแล้ว บรื้น~"}},
        {{"talk", "talk2", "พูดอะไร ไม่เห็นรู้เรื่อง", "หมัดเกรียนตอบแทนได้ไหม"}, {"talk", "talk2", "เข้าเรื่องสักที! เข้าเรื่อง!", "ส่งเป็นอีเมลมา!"}, {"love", "talk1", "แอะ? (อะไรนะคะ)", "แอะ (กอดเลยละกันค่ะ)"}, {"talk", "talk1", "แอออ้? น่ารำคาญ", "ไม่ฟัง จะเบิ้ลเครื่อง"}}};

    static int topic(String t) { for (int k = 0; k < WORDS.length; k++) for (String w : WORDS[k]) if (t.contains(w)) return k; return OTHER; }
    static Step answer(int at, int who, int topic, Random r) { String[] a = ANSWER[topic][who]; return s(at, who, a[0], a[1], a[2 + r.nextInt(a.length - 2)]); }
    /** text = what the phone's speech recogniser wrote down. only = the cat on screen, or Scene.ALL: then the cats that were called answer, or two at random. */
    static Step[] hear(String text, int only, Random r) {
        String t = text.toLowerCase(Locale.ROOT); List<Integer> called = new ArrayList<>();
        for (int i = 0; i < 4; i++) for (String n : NAME[i]) if (t.contains(n)) { if (!called.contains(i)) called.add(i); t = t.replace(n, " "); }     // names go first: "รถถัง" is not about a car
        int topic = topic(t.replace("แน่นอน", " "));
        if (only != Scene.ALL) return new Step[]{answer(0, only, topic, r)};
        if (topic == FIGHT && (called.isEmpty() || called.contains(H) || called.contains(C))) return fight(r);
        if (called.isEmpty()) { int a = topic == REV ? F : r.nextInt(4); called.add(a); called.add((a + 1 + r.nextInt(3)) % 4); }
        Step[] out = new Step[called.size()]; for (int k = 0; k < out.length; k++) out[k] = answer(k * 2200, called.get(k), topic, r);
        return out;
    }
}
