package com.veerachai.cattheme;

import android.app.Activity;
import android.os.Bundle;

/** Opens PlayView for the cat in the "who" extra. */
public class PlayActivity extends Activity {
    PlayView view;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); view = new PlayView(this, Math.max(0, Math.min(3, getIntent().getIntExtra("who", 0)))); setContentView(view); }
}
