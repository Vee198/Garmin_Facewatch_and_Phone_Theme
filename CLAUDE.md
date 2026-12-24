# CLAUDE.md - cats on the watch and the phone
Read this and SKILL.md before changing anything; update both after every change.
- Owner speaks casual Thai. Every number on screen must name its source in a comment next to the code.
- Working folder for now: `C:\Users\vee.vs\Desktop\Theme`. Git: Vee198/Garmin_Facewatch_and_Phone_Theme.
- The repo can be read without logging in. NEVER commit `Config.mc`, `.token`, `developer_key`, `PhoneTheme/key/`, or the calendar ICS link.
## PhoneTheme (package com.veerachai.cattheme, minSdk 26, target 36, no permissions)
- `tools/make_art.py`: room (160x347 art px, 1 px = 8 phone px at 1280x2772) + packs `tools/watch_art` (copied from CatFace) into `sheet.png`.
- `tools/make_icons.py`: 29 cat-head icons, `APPS` = app to glyph map, `appfilter.xml`. Glyphs are generic, no brand logos.
- `app/src/.../Scene.java`: everything the cats do and how it is drawn. Shared by wallpaper, preview, tests and .mtz pictures.
- Sources: hour = phone clock (Calendar); low battery = ACTION_BATTERY_CHANGED. No link to the watch's food/love numbers.
- `CatWallpaper.java`: 4 frames/s, only while visible. `MainActivity.java`: settings, prefs file "cat" (who, talk).
- `Tease.java`: rules of playing (zones head/belly/paw/tail, PATIENCE = tickles before a bite, all lines). Shared by the two below.
- `CatWidget.java`: four 2x2 home-screen widgets with 3D cats. Widgets only get taps, so invisible touch areas split the cat; reaction shows 3.5 s. Tail swing, blink and reactions = ViewFlipper in the layout. Asleep 23-06 (refresh every 30 min).
- `PlayActivity`/`PlayView.java`: full screen; eyes follow the finger, rubbing counts one stroke per third of the cat's width. Counters on screen are counted there since it was opened.
- Owner's wishes: Ferrero = pointed cheeks, scowl, plump, very fluffy, crown. Euro = dark, fierce, chubby, sash "Miss Galaxy". Highlow = cheeky, hits. Chiro = CEO, complains.
- Marks taken from the owner's photos (24 Dec 2026; the photos are NOT in this repo, one shows his staff card):
  - Ferrero: golden with smoky streaks, dark forehead lines, brown nose bridge, white only on chin and a small wavy bib, dark socks and pads, smoky dark tail end, amber eyes.
  - Euro: black mask with silver hairs, pale brows, white crown and chin, brown patches on back and hips, left front paw dark, right front paw white, grey-blue eyes, big black nose.
  - Highlow: ginger, no white, long neck, big ears, wide pinkish nose, russet muzzle, ringed tail, olive eyes.
  - Chiro: silver with black bars, white belly/throat/eye lines, spots at the whiskers, brick nose with black rim, yellow-green eyes, black tail end.
- `tools/cat3d/`: Blender-in-Python sculpt with fur, coats copied by eye from the owner's photos (the photos are not in this repo). `renders/` holds the finished pictures; `make_widget_art.py` crops them and writes the layouts.
- `build.sh`: art > link > javac > tests (Robolectric, real drawing) > .mtz > d8 > sign > verify.
- `key/` signs updates. Lose it and the app must be uninstalled before a new version installs.
## Not verified
- Not yet confirmed on the owner's phone. HyperOS import of the .mtz, and frame files icon_mask/icon_border/icon_pattern, are untested. Same for the widgets on the HyperOS launcher.
- Watch apps never run in Garmin's simulator by Claude.
