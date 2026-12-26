# SKILL.md - how to do common jobs
1. **New phrase / behaviour**: `Scene.next()` (random life) or `Scene.trick()` (tap). Then `bash build.sh`; look at `build/shots/*.png`.
2. **Move a cat or furniture**: `CX`/`FEET` in Scene.java together with the furniture in `make_art.room()`.
3. **New icon**: add a 16x14 text drawing to `G` and the package to `APPS` in `make_icons.py`. Find a package name with `adb shell pm list packages`.
4. **New cat pose from the watch**: copy the PNG from `Garmin/CatFace/resources/drawables` to `PhoneTheme/tools/watch_art`.
5. **New version**: raise `versionCode` in AndroidManifest.xml, keep the same `key/`.
6. **Build tools** come from Maven as open-source artifacts (aapt2, r8, apksig, Robolectric android-all). HTTP 429 from Maven Central: use the Google mirror already set in build.gradle.
7. **.mtz**: outer zip and inner `icons` zip, entries stored without compression; PNGs in `res/drawable-xxhdpi/`, named by package and by activity.
8. **Change a 3D cat**: `CATS` (colours, fur, ears, eyelids) or `outfit()` in `tools/cat3d/cat3d.py`. Test: `python cat3d.py chiro idle 0.5 1 out.png 400 20` (10 s). All 72 pictures: `render_all.py <folder>` (~40 min on 2 cores; it skips files that exist, so delete one cat to redo only that cat), convert to WebP in `renders/`, then `build.sh`. Needs `pip install bpy scikit-image`.
9. **Fur flicker between pictures**: the body mesh must not depend on the tail; tail hairs are placed by (position, angle).
10. **New reaction**: pose in `cat3d.py` + `render_all.py` SHOTS, name in `make_widget_art.py` (SHOTS and the `for k, ms` line), rule and words in `Tease.java`.
11. **New scene or answer**: add steps to `FIGHTS`/`CHATS` or lines to `ANSWER` in `Banter.java` (keep lines under about 24 letters). New topic: same position in `WORDS` and `ANSWER`. The test checks sound files, pictures and width.
12. **Change a sound**: the `S` table in `make_sounds.py`; loudness per cat in `LOUD`. The test `gangScreen` writes a film to `build/shots/film` with `sounds.txt` (time, sound) for a demo video.
13. **Human voice sounds wrong**: pitch and pace in `Talker.PITCH`/`PACE`; words the phone misreads in `Talker.spoken()` (test `everyLineCanBeReadAloud`). Words of the tones: `Tones.LINE`.
14. **Change what Euro or Ferrero say**: edit the Java line, run `build.sh` (the test fails and writes `build/shots/lines.txt`), run `python tools/make_voice.py build/shots/lines.txt check`, run `build.sh` again. Voice character: `WHO` in that file. The first run downloads the model (63 MB) to `$VOICE_TMP/voices`.
