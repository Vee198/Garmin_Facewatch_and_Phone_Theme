package com.veerachai.cattheme;

import android.app.WallpaperColors;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;

/** The live wallpaper. It only draws while the wallpaper can be seen, so it costs nothing with the screen off or inside an app. */
public class CatWallpaper extends WallpaperService {
    @Override public Engine onCreateEngine() { return new CatEngine(); }

    final class CatEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable tick = this::frame;
        private Scene scene;
        private boolean visible;
        private int w, h;
        private float downX, downY;
        private String room = "";

        @Override public void onCreate(SurfaceHolder holder) { super.onCreate(holder); scene = new Scene(CatWallpaper.this); scene.speaker = (i, line, n) -> Voice.say(CatWallpaper.this, i, line, n); setTouchEventsEnabled(true); }

        private void settings() {
            SharedPreferences p = getSharedPreferences("cat", MODE_PRIVATE);
            scene.who = p.getInt("who", Scene.ALL); scene.talk = p.getBoolean("talk", true);
        }
        @Override public void onVisibilityChanged(boolean v) { visible = v; handler.removeCallbacks(tick); if (v) { settings(); frame(); if (Voice.on(CatWallpaper.this) && !Voice.muted(CatWallpaper.this)) Voice.warmAll(CatWallpaper.this); } }
        @Override public void onSurfaceChanged(SurfaceHolder s, int format, int width, int height) { super.onSurfaceChanged(s, format, width, height); w = width; h = height; settings(); frame(); }
        @Override public void onSurfaceDestroyed(SurfaceHolder s) { visible = false; handler.removeCallbacks(tick); super.onSurfaceDestroyed(s); }
        @Override public void onDestroy() { handler.removeCallbacks(tick); super.onDestroy(); }

        @Override public void onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); }
            else if (e.getActionMasked() == MotionEvent.ACTION_UP && w > 0 && Math.hypot(e.getX() - downX, e.getY() - downY) < w / 30f
                    && e.getEventTime() - e.getDownTime() < 400 && scene.tap(e.getX(), e.getY(), w, h, System.currentTimeMillis())) frame();
        }

        private void frame() {
            handler.removeCallbacks(tick);
            if (w == 0 || h == 0) return;
            long now = System.currentTimeMillis();
            SurfaceHolder s = getSurfaceHolder(); Canvas c = null;
            try { c = s.getSurface().isValid() ? s.lockHardwareCanvas() : null; if (c != null) scene.draw(c, w, h, now); }
            catch (IllegalStateException | IllegalArgumentException gone) { /* the surface was taken away between two frames; the next one repaints */ }
            finally { if (c != null) try { s.unlockCanvasAndPost(c); } catch (IllegalStateException | IllegalArgumentException gone) { /* same */ } }
            String r = scene.roomNow(now);
            if (!r.equals("haunt") && !r.equals(room)) { room = r; if (Build.VERSION.SDK_INT >= 27) notifyColorsChanged(); }
            if (visible) handler.postDelayed(tick, Scene.FRAME_MS);
        }

        @Override public WallpaperColors onComputeColors() {
            if (Build.VERSION.SDK_INT < 27 || scene == null) return null;
            int[] k = scene.colors(scene.roomNow(System.currentTimeMillis()));
            return new WallpaperColors(Color.valueOf(k[0]), Color.valueOf(k[1]), Color.valueOf(k[2]));
        }
    }
}
