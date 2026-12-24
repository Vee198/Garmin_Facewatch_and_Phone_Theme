// CatFaceView.mc - Garmin Venu (390x390 AMOLED). Draws the room, the cat and the numbers.
//   AWAKE  (wrist raised, about 10 s) : animated, 5 frames a second
//   ALWAYS-ON                         : black, dotted outline of a sleeping cat + time, moves every minute
import Toybox.Activity;
import Toybox.ActivityMonitor;
import Toybox.Application.Storage;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;
import Toybox.SensorHistory;
import Toybox.System;
import Toybox.Time;
import Toybox.Time.Gregorian;
import Toybox.Timer;
import Toybox.WatchUi;

class CatFaceView extends WatchUi.WatchFace {

    const C_INK   = 0x3A2A33;
    const C_WHITE = 0xFFFFFF;
    const C_RING  = 0xFFC93C;       // step ring
    const C_GOAL  = 0x7ED957;       // step ring when the goal is reached
    const C_FOOD  = 0x4FA8E8;
    const C_LOVE  = 0xF0506E;
    const C_BOLT  = 0xFFC93C;
    const C_EMPTY = 0xE9DDE2;
    const C_AOD   = 0xB8B0A8;

    const FRAME_MS    = 200;        // animation speed
    const SAY_FRAMES  = 25;         // speech bubble stays 25 frames = 5 s
    const SLEEP_FROM  = 23;         // the cat sleeps 23:00-06:00
    const SLEEP_TO    = 6;
    const HUNGRY      = 25;         // food below this -> sad, empty bowl
    const LONELY      = 20;         // love below this -> sad
    const TIRED       = 15;         // Body Battery below this -> cat naps, asks you to rest
    const STRESSED    = 70;         // stress above this -> "breathe"
    const LOW_BATTERY = 15;         // watch battery %

    const CAT_X = 103;              // top-left corner of the 184x172 cat picture
    const CAT_Y = 144;

    private var _cat as CatEngine;
    private var _timer as Timer.Timer?;
    private var _awake = true;
    private var _f     = 0;         // animation frame counter
    private var _looks = 0;         // counts wrist raises, to vary the idle scenes
    private var _pose  = "idle";
    private var _imgs  as Array = [];
    private var _imgKey = "";
    private var _room  = null;
    private var _roomKey = "";
    private var _say   = null;      // speech bubble picture
    private var _name  = null;
    private var _big;
    private var _small;
    private var _icons as Array;
    private var _heart;
    private var _yarn;
    private var _zed;
    private var _wear  as Array = [null, null, null];     // collar, bow, crown
    private var _aod   = null;
    private var _props as Array = [];                    // furniture of the current scene: [picture, x, y], drawn behind the cat
    private var _bam   = null;      // impact star, or little ghost
    private var _thai;
    private var _who   = 0;         // 0 Highlow, 1 Chiro, 2 Euro, 3 Ferrero
    private var _bb    = null;      // Body Battery, refreshed every 60 s
    private var _stress = null;     // stress, refreshed every 60 s
    private var _sensT = 0;
    private var _saveT = 0;

    function initialize() {
        WatchFace.initialize();
        _cat = new CatEngine();
        _big   = WatchUi.loadResource(Rez.Fonts.Big);
        _small = WatchUi.loadResource(Rez.Fonts.Small);
        _thai  = WatchUi.loadResource(Rez.Fonts.Thai);
        _icons = [WatchUi.loadResource(Rez.Drawables.ic_food), WatchUi.loadResource(Rez.Drawables.ic_love), WatchUi.loadResource(Rez.Drawables.ic_bolt)];
        _heart = WatchUi.loadResource(Rez.Drawables.heart);
        _yarn  = WatchUi.loadResource(Rez.Drawables.yarn);
        _zed   = WatchUi.loadResource(Rez.Drawables.zed);
    }

    // ------------------------------------------------------------ life cycle
    function onShow() as Void {
        _cat.load();                                    // the Customize menu may have changed it
        if (_awake) { wake(); }
    }

    function onHide() as Void {
        stopTimer();
        _cat.save();
    }

    function onExitSleep() as Void {                    // wrist raised: timers are allowed from here on
        _awake = true;
        wake();
    }

    function onEnterSleep() as Void {                   // timers must stop here
        _awake = false;
        stopTimer();
        _cat.save();
        WatchUi.requestUpdate();
    }

    function onTick() as Void {
        _f += 1;
        WatchUi.requestUpdate();
    }

    private function wake() as Void {
        _f = 0;
        _looks += 1;
        passTime();
        _cat.look(Time.now().value());
        readSensors();
        chooseScene();
        _cat.save();
        if (_timer == null) {
            _timer = new Timer.Timer();
            _timer.start(method(:onTick), FRAME_MS, true);
        }
        WatchUi.requestUpdate();
    }

    private function stopTimer() as Void {
        if (_timer != null) {
            _timer.stop();
            _timer = null;
        }
    }

    private function stepsNow() as Number {
        var s = ActivityMonitor.getInfo().steps;                        // ActivityMonitor.getInfo().steps
        return s == null ? 0 : s;
    }

    private function stepGoal() as Number {
        var g = ActivityMonitor.getInfo().stepGoal;                     // ActivityMonitor.getInfo().stepGoal
        return (g == null || g == 0) ? 10000 : g;
    }

    private function passTime() as Void {
        _cat.tick(Time.now().value(), Time.today().value(), stepsNow());
    }

    private function readSensors() as Void {
        var now = Time.now().value();
        if (now - _sensT < 60) { return; }
        _sensT = now;
        if (Toybox has :SensorHistory) {
            if (SensorHistory has :getBodyBatteryHistory) {             // SensorHistory.getBodyBatteryHistory
                var a = newest(SensorHistory.getBodyBatteryHistory({:period => 10, :order => SensorHistory.ORDER_NEWEST_FIRST}));
                if (a != null) { _bb = a; }
            }
            if (SensorHistory has :getStressHistory) {                  // SensorHistory.getStressHistory
                var b = newest(SensorHistory.getStressHistory({:period => 10, :order => SensorHistory.ORDER_NEWEST_FIRST}));
                if (b != null) { _stress = b; }
            }
        }
    }

    // The latest sample is often empty on this watch family, so take the newest one that has a value.
    private function newest(iter) {
        for (var i = 0; i < 10; i += 1) {
            var smp = iter.next();
            if (smp == null) { return null; }
            if (smp.data != null && smp.data <= 100) { return smp.data; }
        }
        return null;
    }

    // ------------------------------------------------------------ what is the cat doing? (first match wins)
    private function chooseScene() as Void {
        var hour  = System.getClockTime().hour;
        var act   = _cat.action;
        var lv    = _cat.level();
        var alt   = _looks % 2 == 0;
        _cat.action = "";
        _who = _cat.catIndex(Time.today().value());

        if ("treat".equals(act)) {
            scene("eat", Rez.Drawables.say_eat);
        } else if ("pet".equals(act)) {
            scene("happy", Rez.Drawables.say_love2);
        } else if ("play".equals(act)) {
            scene("play", Rez.Drawables.say_play);
        } else if ("trick".equals(act)) {
            signature(alt);
        } else if (lv > _cat.levelSeen) {
            _cat.levelSeen = lv;
            scene("happy", Rez.Drawables.say_level);
        } else if (hour >= SLEEP_FROM || hour < SLEEP_TO) {
            scene(napPose(), alt ? Rez.Drawables.say_sleep1 : Rez.Drawables.say_sleep2);
        } else if (System.getSystemStats().battery < LOW_BATTERY) {     // System.getSystemStats().battery
            scene("sad", Rez.Drawables.say_charge);
        } else if (_cat.food < HUNGRY) {
            scene("sad", alt ? Rez.Drawables.say_hungry1 : Rez.Drawables.say_hungry2);
        } else if (_cat.love < LONELY) {
            scene("sad", Rez.Drawables.say_miss);
        } else if (_bb != null && _bb < TIRED) {
            scene(napPose(), Rez.Drawables.say_tired);
        } else if (_stress != null && _stress > STRESSED && alt) {
            scene("idle", Rez.Drawables.say_calm);
        } else if (_cat.gained >= 300) {                                // you walked: the bowl was filled
            scene("eat", Rez.Drawables.say_eat);
        } else if (stepsNow() >= stepGoal() && alt) {
            scene("happy", Rez.Drawables.say_goal);
        } else {
            var n = _looks % 8;
            if (n == 0 || n == 4)  { signature(true); }
            else if (n == 2)       { signature(false); }
            else if (n == 1)       { scene("claw",  Rez.Drawables.say_claw); }
            else if (n == 3)       { scene("idle",  Rez.Drawables.say_idle3); }
            else if (n == 5)       { scene("play",  Rez.Drawables.say_play); }
            else if (n == 6)       { scene("happy", Rez.Drawables.say_love1); }
            else                   { scene("idle",  _looks % 16 == 7 ? Rez.Drawables.say_idle1 : Rez.Drawables.say_idle2); }
        }
        _cat.gained = 0;
    }

    // every cat has two moves of its own
    private function signature(first as Boolean) as Void {
        if (_who == 0) {
            if (first) { scene("butt", Rez.Drawables.say_butt); } else { scene("slap", Rez.Drawables.say_slap); }
        } else if (_who == 1) {
            if (first) {
                scene("rant", [Rez.Drawables.say_rant1, Rez.Drawables.say_rant2, Rez.Drawables.say_rant3][(_looks / 4).toNumber() % 3]);
            } else {
                scene("groom", Rez.Drawables.say_groom);
            }
        } else if (_who == 2) {
            if (first) { scene("belly", Rez.Drawables.say_belly); } else { scene("queen", Rez.Drawables.say_queen); }
        } else {
            if (first) { scene("perch", Rez.Drawables.say_perch); } else { scene("spook", Rez.Drawables.say_spook); }
        }
    }

    // how each cat sleeps
    private function napPose() as String {
        if (_who == 2) { return "belly"; }
        if (_who == 3) { return "perch"; }
        return "sleep";
    }

    private function loadProps() as Void {
        _props = [];
        _bam = null;
        if ("perch".equals(_pose)) {
            _props.add([WatchUi.loadResource(Rez.Drawables.purifier), 244, 242]);
            _props.add([WatchUi.loadResource(Rez.Drawables.speaker), 106, 262]);
        } else if ("claw".equals(_pose)) {
            _props.add([WatchUi.loadResource(Rez.Drawables.board), 268, 178]);
        } else if ("butt".equals(_pose) || "slap".equals(_pose)) {
            _bam = WatchUi.loadResource(Rez.Drawables.bam);
        } else if ("spook".equals(_pose)) {
            _bam = WatchUi.loadResource(Rez.Drawables.ghost);
        }
    }

    private function scene(pose as String, say as ResourceId) as Void {
        _pose = pose;
        _say = null;
        _say = WatchUi.loadResource(say);
        loadCat();
        loadProps();
        loadRoom();
        var lv = _cat.level();
        _wear[0] = lv >= 2  ? WatchUi.loadResource(Rez.Drawables.collar) : null;
        _wear[1] = lv >= 5  ? WatchUi.loadResource(Rez.Drawables.bow)    : null;
        _wear[2] = lv >= 10 ? WatchUi.loadResource(Rez.Drawables.crown)  : null;
    }

    private function loadCat() as Void {
        var who = _who;
        var key = who.toString() + _pose;
        if (key.equals(_imgKey)) { return; }
        _imgKey = key;
        _imgs = [];                                     // free the old pictures before loading new ones
        var ids = poseIds(who);
        for (var i = 0; i < ids.size(); i += 1) {
            _imgs.add(WatchUi.loadResource(ids[i]));
        }
        _name = WatchUi.loadResource([Rez.Drawables.name_highlow, Rez.Drawables.name_chiro, Rez.Drawables.name_euro, Rez.Drawables.name_ferrero][who]);
    }

    private function poseIds(who as Number) as Array {
        if (who == 0) {
            if ("idle".equals(_pose)) { return [Rez.Drawables.highlow_idle0, Rez.Drawables.highlow_idle1, Rez.Drawables.highlow_idle2]; }
            if ("happy".equals(_pose)) { return [Rez.Drawables.highlow_happy0, Rez.Drawables.highlow_happy1]; }
            if ("sad".equals(_pose)) { return [Rez.Drawables.highlow_sad0, Rez.Drawables.highlow_sad1]; }
            if ("eat".equals(_pose)) { return [Rez.Drawables.highlow_eat0, Rez.Drawables.highlow_eat1]; }
            if ("play".equals(_pose)) { return [Rez.Drawables.highlow_play0, Rez.Drawables.highlow_play1]; }
            if ("sleep".equals(_pose)) { return [Rez.Drawables.highlow_sleep0, Rez.Drawables.highlow_sleep1]; }
            if ("claw".equals(_pose)) { return [Rez.Drawables.highlow_claw0, Rez.Drawables.highlow_claw1]; }
            if ("butt".equals(_pose)) { return [Rez.Drawables.highlow_butt0, Rez.Drawables.highlow_butt1]; }
            if ("slap".equals(_pose)) { return [Rez.Drawables.highlow_slap0, Rez.Drawables.highlow_slap1]; }
        }
        if (who == 1) {
            if ("idle".equals(_pose)) { return [Rez.Drawables.chiro_idle0, Rez.Drawables.chiro_idle1, Rez.Drawables.chiro_idle2]; }
            if ("happy".equals(_pose)) { return [Rez.Drawables.chiro_happy0, Rez.Drawables.chiro_happy1]; }
            if ("sad".equals(_pose)) { return [Rez.Drawables.chiro_sad0, Rez.Drawables.chiro_sad1]; }
            if ("eat".equals(_pose)) { return [Rez.Drawables.chiro_eat0, Rez.Drawables.chiro_eat1]; }
            if ("play".equals(_pose)) { return [Rez.Drawables.chiro_play0, Rez.Drawables.chiro_play1]; }
            if ("sleep".equals(_pose)) { return [Rez.Drawables.chiro_sleep0, Rez.Drawables.chiro_sleep1]; }
            if ("claw".equals(_pose)) { return [Rez.Drawables.chiro_claw0, Rez.Drawables.chiro_claw1]; }
            if ("rant".equals(_pose)) { return [Rez.Drawables.chiro_rant0, Rez.Drawables.chiro_rant1]; }
            if ("groom".equals(_pose)) { return [Rez.Drawables.chiro_groom0, Rez.Drawables.chiro_groom1]; }
        }
        if (who == 2) {
            if ("idle".equals(_pose)) { return [Rez.Drawables.euro_idle0, Rez.Drawables.euro_idle1, Rez.Drawables.euro_idle2]; }
            if ("happy".equals(_pose)) { return [Rez.Drawables.euro_happy0, Rez.Drawables.euro_happy1]; }
            if ("sad".equals(_pose)) { return [Rez.Drawables.euro_sad0, Rez.Drawables.euro_sad1]; }
            if ("eat".equals(_pose)) { return [Rez.Drawables.euro_eat0, Rez.Drawables.euro_eat1]; }
            if ("play".equals(_pose)) { return [Rez.Drawables.euro_play0, Rez.Drawables.euro_play1]; }
            if ("sleep".equals(_pose)) { return [Rez.Drawables.euro_sleep0, Rez.Drawables.euro_sleep1]; }
            if ("claw".equals(_pose)) { return [Rez.Drawables.euro_claw0, Rez.Drawables.euro_claw1]; }
            if ("belly".equals(_pose)) { return [Rez.Drawables.euro_belly0, Rez.Drawables.euro_belly1]; }
            if ("queen".equals(_pose)) { return [Rez.Drawables.euro_queen0, Rez.Drawables.euro_queen1]; }
        }
        if (who == 3) {
            if ("idle".equals(_pose)) { return [Rez.Drawables.ferrero_idle0, Rez.Drawables.ferrero_idle1, Rez.Drawables.ferrero_idle2]; }
            if ("happy".equals(_pose)) { return [Rez.Drawables.ferrero_happy0, Rez.Drawables.ferrero_happy1]; }
            if ("sad".equals(_pose)) { return [Rez.Drawables.ferrero_sad0, Rez.Drawables.ferrero_sad1]; }
            if ("eat".equals(_pose)) { return [Rez.Drawables.ferrero_eat0, Rez.Drawables.ferrero_eat1]; }
            if ("play".equals(_pose)) { return [Rez.Drawables.ferrero_play0, Rez.Drawables.ferrero_play1]; }
            if ("sleep".equals(_pose) || "perch".equals(_pose)) { return [Rez.Drawables.ferrero_sleep0, Rez.Drawables.ferrero_sleep1]; }
            if ("claw".equals(_pose)) { return [Rez.Drawables.ferrero_claw0, Rez.Drawables.ferrero_claw1]; }
            if ("spook".equals(_pose)) { return [Rez.Drawables.ferrero_spook0, Rez.Drawables.ferrero_spook1]; }
        }
        return [];
    }

    private function loadRoom() as Void {
        var h = System.getClockTime().hour;                             // System.getClockTime()
        var key = "night";
        var id = Rez.Drawables.room_night;
        if ("spook".equals(_pose))  { key = "night"; }  // lights out for the ghost
        else if (h >= 5 && h < 8)   { key = "dawn"; id = Rez.Drawables.room_dawn; }
        else if (h >= 8 && h < 17)  { key = "day";  id = Rez.Drawables.room_day; }
        else if (h >= 17 && h < 19) { key = "dusk"; id = Rez.Drawables.room_dusk; }
        if (!key.equals(_roomKey)) {
            _room = null;
            _room = WatchUi.loadResource(id);
            _roomKey = key;
        }
    }

    // ------------------------------------------------------------ drawing
    function onUpdate(dc as Dc) as Void {
        if (_awake) {
            drawRoom(dc);
        } else {
            drawAlwaysOn(dc);
        }
    }

    private function drawRoom(dc as Dc) as Void {
        var night = "night".equals(_roomKey);
        var ink   = night ? C_WHITE : C_INK;
        var MID   = Graphics.TEXT_JUSTIFY_CENTER;
        if (_room != null) { dc.drawBitmap(0, 0, _room); }

        // step ring: today's steps / goal
        var steps = stepsNow();
        var pct = steps.toFloat() / stepGoal().toFloat();
        dc.setPenWidth(8);
        dc.setColor(night ? 0x3A3D68 : C_WHITE, Graphics.COLOR_TRANSPARENT);
        dc.drawCircle(195, 195, 190);
        dc.setColor(pct >= 1.0 ? C_GOAL : C_RING, Graphics.COLOR_TRANSPARENT);
        if (pct >= 1.0) {
            dc.drawCircle(195, 195, 190);
        } else if (pct > 0.005) {
            var end = 90 - (pct * 360.0).toNumber();
            if (end < 0) { end += 360; }
            dc.drawArc(195, 195, 190, Graphics.ARC_CLOCKWISE, 90, end);
        }
        dc.setPenWidth(1);

        // watch battery, time, date
        dc.setColor(ink, Graphics.COLOR_TRANSPARENT);
        dc.drawText(195, 13, _small, System.getSystemStats().battery.format("%d") + "%", MID);      // System.getSystemStats().battery
        dc.drawText(195, 40, _big, timeText(), MID);                                                // System.getClockTime()
        var d = Gregorian.info(Time.now(), Time.FORMAT_MEDIUM);                                     // Time.now()
        dc.drawText(195, 96, _small, (d.day_of_week + " " + d.day.format("%d") + " " + d.month).toUpper(), MID);

        drawCat(dc);

        // name (left) and level (right)
        if (_name != null) { dc.drawBitmap(72 - (_name.getWidth() / 2).toNumber(), 250, _name); }
        dc.setColor(C_INK, Graphics.COLOR_TRANSPARENT);
        dc.fillRoundedRectangle(290, 250, 72, 38, 8);
        dc.setColor(C_WHITE, Graphics.COLOR_TRANSPARENT);
        dc.drawText(326, 259, _small, "L" + _cat.level().format("%d"), MID);                        // 1 + total steps / 10,000

        // meters
        meter(dc, 90,  0, _cat.food, C_FOOD);                                                       // CatEngine.food
        meter(dc, 163, 1, _cat.love, C_LOVE);                                                       // CatEngine.love
        meter(dc, 236, 2, _bb, C_BOLT);                                                             // SensorHistory.getBodyBatteryHistory
        dc.setColor(ink, Graphics.COLOR_TRANSPARENT);
        dc.drawText(195, 355, _small, thousands(steps), MID);                                       // ActivityMonitor.getInfo().steps
    }

    private function drawCat(dc as Dc) as Void {
        var n = _imgs.size();
        if (n == 0) { return; }
        var fr = (_f / 3).toNumber() % 2;
        if ("idle".equals(_pose)) {
            fr = (_f / 5).toNumber() % 2;
            if (_f % 17 == 8) { fr = 2; }               // blink
        } else if ("sleep".equals(_pose) || "perch".equals(_pose) || "belly".equals(_pose)) {
            fr = (_f / 6).toNumber() % 2;               // slow breathing
        }
        var y0 = CAT_Y;
        if ("perch".equals(_pose)) { y0 = CAT_Y - 44; }
        if ("claw".equals(_pose))  { fr = _f % 2; }     // fast paws
        for (var p = 0; p < _props.size(); p += 1) { dc.drawBitmap(_props[p][1], _props[p][2], _props[p][0]); }
        dc.drawBitmap(CAT_X, ("butt".equals(_pose) && fr == 1) ? y0 + 6 : y0, _imgs[fr]);
        drawWear(dc, fr, y0);

        // toys and effects
        var t = _f.toFloat();
        if ("play".equals(_pose)) {
            var hop = Math.sin(t * 0.52);
            if (hop < 0) { hop = -hop; }
            dc.drawBitmap(246 + (Math.sin(t * 0.26) * 10).toNumber(), 284 - (hop * 44).toNumber(), _yarn);
        } else if ("happy".equals(_pose)) {
            for (var i = 0; i < 3; i += 1) {
                var up = (_f * 5 + i * 37) % 110;
                dc.drawBitmap([88, 272, 294][i] + (Math.sin(t * 0.5 + i) * 6).toNumber(), 236 - up, _heart);
            }
        } else if ("butt".equals(_pose) || "slap".equals(_pose)) {
            if (fr == 1 && _bam != null) { dc.drawBitmap("butt".equals(_pose) ? 262 : 74, "butt".equals(_pose) ? 168 : 196, _bam); }
        } else if ("spook".equals(_pose) && _bam != null) {
            for (var g = 0; g < 2; g += 1) {
                dc.drawBitmap([64, 296][g] + (Math.sin(t * 0.3 + g * 2) * 12).toNumber(), 224 - (_f * 3 + g * 40) % 90, _bam);
            }
        } else if ("sleep".equals(_pose) || "perch".equals(_pose)) {
            for (var j = 0; j < 2; j += 1) {
                var z = (_f * 3 + j * 30) % 60;
                dc.drawBitmap(222 + (z / 2).toNumber(), y0 + 62 - (z * (y0 == CAT_Y ? 1.0 : 0.6)).toNumber(), _zed);
            }
        }
        if (!drawNext(dc) && _say != null && _f < SAY_FRAMES) {
            dc.drawBitmap(195 - (_say.getWidth() / 2).toNumber(), 119, _say);
        }
    }

    // next appointment: [title, start epoch] pairs written by the background service (Worker GET /next)
    // Waits for the cat to finish talking, unless it starts within 10 minutes. Returns true when it was drawn.
    private function drawNext(dc as Dc) as Boolean {
        var list = Storage.getValue("next");
        if (!(list instanceof Array)) { return false; }
        var now = Time.now().value();
        for (var i = 0; i < list.size(); i += 1) {
            var left = list[i][1] - now;
            if (left > -300) {                          // keep showing "NOW" for the first 5 minutes
                if (left > 43200) { return false; }     // more than 12 hours away
                var mins = ((left + 59) / 60).toNumber();
                var soon = mins <= 10;
                if (!soon && _f < SAY_FRAMES) { return false; }
                var t = "NOW";
                if (mins >= 60)     { t = (mins / 60).toNumber().format("%d") + "H" + (mins % 60).format("%02d"); }
                else if (mins >= 1) { t = mins.format("%d") + "M"; }
                dc.setColor(C_INK, Graphics.COLOR_TRANSPARENT);
                dc.fillRoundedRectangle(62, 118, 266, 42, 10);
                dc.setColor(soon ? 0xFFB45C : C_WHITE, Graphics.COLOR_TRANSPARENT);
                dc.fillRoundedRectangle(66, 122, 258, 34, 7);
                dc.setColor(C_INK, Graphics.COLOR_TRANSPARENT);
                var w = dc.getTextWidthInPixels(t, _small);
                dc.drawText(318 - w, 129, _small, t, Graphics.TEXT_JUSTIFY_LEFT);
                ThaiText.draw(dc, 74, 119, _thai, list[i][0], 236 - w);
                return true;
            }
        }
        return false;
    }

    // level rewards: collar (level 2), bow (level 5), crown (level 10)
    private function drawWear(dc as Dc, fr as Number, y0 as Number) as Void {
        if ("belly".equals(_pose) || "butt".equals(_pose) || "spook".equals(_pose)) { return; }
        var dx = 0;
        var dy = 0;
        if ("happy".equals(_pose))      { dy = -8 * fr; }
        else if ("sad".equals(_pose))   { dy = 8; }
        else if ("eat".equals(_pose))   { dy = 32 + 4 * fr; }
        else if ("rant".equals(_pose))  { dy = -4 * fr; }
        else if ("claw".equals(_pose) || "groom".equals(_pose)) { dx = -12; }
        else if ("sleep".equals(_pose) || "perch".equals(_pose)) { dx = -28; dy = 44; }
        if (_wear[0] != null && dy <= 8 && dx == 0 && _who != 1) { dc.drawBitmap(CAT_X + 58, y0 + 116 + dy, _wear[0]); }
        if (_wear[2] != null && _who != 3) {            // Ferrero already has his own crown
            dc.drawBitmap(CAT_X + 70 + dx, y0 + 8 + dy, _wear[2]);
        }
        if (_wear[1] != null) { dc.drawBitmap(CAT_X + 118 + dx, y0 + 26 + dy, _wear[1]); }
    }

    // icon + 5 pips, each pip = 20 points
    private function meter(dc as Dc, x as Number, icon as Number, value as Numeric?, color as Number) as Void {
        dc.drawBitmap(x, 322, _icons[icon]);
        dc.setColor(C_INK, Graphics.COLOR_TRANSPARENT);
        dc.fillRectangle(x + 30, 324, 37, 20);
        for (var i = 0; i < 5; i += 1) {
            var on = value != null && value > i * 20;
            dc.setColor(on ? color : C_EMPTY, Graphics.COLOR_TRANSPARENT);
            dc.fillRectangle(x + 32 + i * 7, 327, 5, 14);
        }
    }

    // ------------------------------------------------------------ always-on (AMOLED rule: under 10 % lit, nothing lit for 3 minutes)
    private function drawAlwaysOn(dc as Dc) as Void {
        var now = Time.now().value();
        passTime();
        if (now - _saveT > 1800) {                      // protect the state without wearing out the flash
            _saveT = now;
            _cat.save();
        }
        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();
        var m  = System.getClockTime().min % 3;
        var ox = [0, 10, -14][m];
        var oy = [0, -14, 14][m];
        if (_aod == null) { _aod = WatchUi.loadResource(Rez.Drawables.aod_cat); }
        dc.drawBitmap(100 + ox, 160 + oy, _aod);

        dc.setColor(C_AOD, Graphics.COLOR_TRANSPARENT);
        var s = timeText();                                             // System.getClockTime()
        var x = 88 + ox;
        for (var i = 0; i < s.length(); i += 1) {
            var ch = s.substring(i, i + 1);
            if (":".equals(ch)) {
                dc.fillRectangle(x, 104 + oy + 18, 5, 5);
                dc.fillRectangle(x, 104 + oy + 36, 5, 5);
                x += 16;
            } else {
                dotDigit(dc, x, 104 + oy, ch.toNumber());
                x += 52;
            }
        }
    }

    private function dotDigit(dc as Dc, x as Number, y as Number, n as Number) as Void {
        var rows = [
            [14,17,19,21,25,17,14], [4,12,4,4,4,4,14], [14,17,1,6,8,16,31], [14,17,1,6,1,17,14], [2,6,10,18,31,2,2],
            [31,16,30,1,1,17,14], [6,8,16,30,17,17,14], [31,1,2,4,8,8,8], [14,17,17,14,17,17,14], [14,17,17,15,1,2,12]
        ][n];
        for (var r = 0; r < 7; r += 1) {
            for (var c = 0; c < 5; c += 1) {
                if (((rows[r] >> (4 - c)) & 1) == 1) { dc.fillRectangle(x + c * 9, y + r * 9, 5, 5); }
            }
        }
    }

    // ------------------------------------------------------------ text helpers
    private function timeText() as String {
        var c = System.getClockTime();
        var h = c.hour;
        if (!System.getDeviceSettings().is24Hour) {
            h = h % 12;
            if (h == 0) { h = 12; }
        }
        return h.format("%02d") + ":" + c.min.format("%02d");
    }

    private function thousands(n as Number) as String {
        if (n < 1000) { return n.format("%d"); }
        return (n / 1000).toNumber().format("%d") + "," + (n % 1000).format("%03d");
    }
}
