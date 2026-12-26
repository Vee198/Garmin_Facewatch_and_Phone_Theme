package com.veerachai.cattheme;

import android.os.Bundle;
import android.os.SystemClock;
import java.util.Random;

/** All four 3D cats in one room: they chat and fight by themselves, answer when touched or spoken to. */
public class GangActivity extends TalkActivity {
    GangView view;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); view = new GangView(this, new Random()); show(view); for (int i = 0; i < 4; i++) Voice.warm(this, i);
        button("ยุให้ตีกัน", false).setOnClickListener(v -> view.play(Banter.fight(new Random()), SystemClock.uptimeMillis()));
        view.quiet = () -> listening;                                          // nobody starts talking while the owner speaks
    }
    @Override void hush() { super.hush(); view.stop(SystemClock.uptimeMillis()); }
    @Override void heard(String text) { view.play(Banter.hear(text, Scene.ALL, new Random()), SystemClock.uptimeMillis()); }
}
