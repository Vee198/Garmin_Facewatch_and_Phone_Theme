package com.veerachai.cattheme;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

/** Small live picture of the wallpaper inside the app. */
public class PreviewView extends View {
    final Scene scene;
    public PreviewView(Context c) { super(c); scene = new Scene(c); scene.speaker = (i, line, n) -> Voice.say(c, i, line, n); setContentDescription("ตัวอย่างวอลเปเปอร์"); }
    @Override protected void onMeasure(int ws, int hs) { int w = MeasureSpec.getSize(ws); setMeasuredDimension(w, w * 2772 / 1280); }
    @Override protected void onDraw(Canvas c) { scene.draw(c, getWidth(), getHeight(), System.currentTimeMillis()); postInvalidateDelayed(Scene.FRAME_MS); }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) { performClick(); if (scene.tap(e.getX(), e.getY(), getWidth(), getHeight(), System.currentTimeMillis())) invalidate(); }
        return true;
    }
    @Override public boolean performClick() { return super.performClick(); }
}
