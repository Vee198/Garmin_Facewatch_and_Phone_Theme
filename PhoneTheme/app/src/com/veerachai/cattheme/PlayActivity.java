package com.veerachai.cattheme;

import android.os.Bundle;
import java.util.Random;

/** Opens PlayView for the cat in the "who" extra. */
public class PlayActivity extends TalkActivity {
    PlayView view; private int who;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); who = Math.max(0, Math.min(3, getIntent().getIntExtra("who", 0))); view = new PlayView(this, who); show(view); Voice.warm(this, who); }
    @Override void heard(String text) { view.answer(Banter.hear(text, who, new Random())[0]); }
}
