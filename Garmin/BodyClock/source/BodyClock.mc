// BodyClock.mc - widget: 24-hour body clock (when to drink coffee) + caffeine log. Tap the screen to log a drink.
import Toybox.Application;
import Toybox.Application.Storage;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;
import Toybox.System;
import Toybox.Time;
import Toybox.Timer;
import Toybox.WatchUi;

class BodyClockApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        var log = new CaffeineLog();
        return [ new BodyClockView(log), new BodyClockDelegate(log) ];
    }
}

// ---------------------------------------------------------------- plan + caffeine maths (no drawing)
class CaffeineLog {

    // ---------- edit here ----------
    const HALF_LIFE_H  = 5.0;       // hours; typical 4-6, varies a lot between people
    const CUTOFF_MIN   = 528;       // 8.8 h before bed: Gardiner et al. 2023, Sleep Medicine Reviews (107 mg coffee)
    const LIGHT_MIN    = 60;        // morning light: first hour after waking
    const COFFEE_FROM  = 240;       // owner's own plan: 10:00 when waking at 06:00
    const COFFEE_TO    = 420;       // owner's own plan: 13:00 when waking at 06:00
    const WIND_MIN     = 60;        // wind down: last hour before bed

    var wake  as Number = 360;      // minutes after midnight (06:00)
    var bed   as Number = 1380;     // 23:00
    var doses = [];                 // [[epoch seconds, mg], ...]

    function initialize() {
        load();
    }

    function load() as Void {
        var d = Storage.getValue("log");
        if (d instanceof Array && d.size() == 3) {
            wake = d[0]; bed = d[1]; doses = d[2];
        }
    }

    function save() as Void {
        Storage.setValue("log", [wake, bed, doses]);
    }

    function add(now as Number, mg as Number) as Void {
        var keep = [];
        for (var i = 0; i < doses.size(); i += 1) {     // forget anything older than 2 days
            if (now - doses[i][0] < 172800) { keep.add(doses[i]); }
        }
        keep.add([now, mg]);
        doses = keep;
    }

    function undo() as Void {
        var keep = [];
        for (var i = 0; i < doses.size() - 1; i += 1) { keep.add(doses[i]); }
        doses = keep;
    }

    // estimate: every dose halves each HALF_LIFE_H hours
    function mgAt(t as Number) as Number {
        var sum = 0.0;
        for (var i = 0; i < doses.size(); i += 1) {
            var h = (t - doses[i][0]).toFloat() / 3600.0;
            if (h >= 0.0) { sum += doses[i][1] * Math.pow(0.5, h / HALF_LIFE_H); }
        }
        return (sum + 0.5).toNumber();
    }

    function mgToday(dayStart as Number) as Number {
        var sum = 0;
        for (var i = 0; i < doses.size(); i += 1) {
            if (doses[i][0] >= dayStart) { sum += doses[i][1]; }
        }
        return sum;
    }

    // rows: [start, end, key]; minutes, may wrap past midnight
    function plan() as Array {
        var from = wake + COFFEE_FROM;
        var to   = wake + COFFEE_TO;
        var span = (bed - wake + 1440) % 1440;          // minutes awake
        var cut  = wake + span - CUTOFF_MIN;            // last sensible coffee
        if (from > cut) { from = wake + LIGHT_MIN; }    // short day: open the window earlier
        if (to > cut)   { to = cut; }
        return [
            [wake, wake + LIGHT_MIN, "light"],
            [wake + LIGHT_MIN, from, "wait"],
            [from, to, "coffee"],
            [to, cut, "last"],
            [cut, wake + span - WIND_MIN, "stop"],
            [wake + span - WIND_MIN, wake + span, "wind"],
            [wake + span, wake + 1440, "sleep"]
        ];
    }

    function phase(m as Number) as Array {
        var rows = plan();
        var x = m < wake ? m + 1440 : m;
        for (var i = 0; i < rows.size(); i += 1) {
            if (x >= rows[i][0] && x < rows[i][1]) { return rows[i]; }
        }
        return rows[6];
    }
}

// ---------------------------------------------------------------- screen
class BodyClockView extends WatchUi.View {

    private var _log as CaffeineLog;
    private var _timer = null;
    private var _big   = null;
    private var _small = null;
    private var _key   = "";
    private var _icon  = null;
    private var _word  = null;
    private var _lbNow = null;
    private var _lbBed = null;
    private var _lbTap = null;

    function initialize(log as CaffeineLog) {
        View.initialize();
        _log   = log;
        _big   = WatchUi.loadResource(Rez.Fonts.Big);
        _small = WatchUi.loadResource(Rez.Fonts.Small);
        _lbNow = WatchUi.loadResource(Rez.Drawables.lb_now);
        _lbBed = WatchUi.loadResource(Rez.Drawables.lb_bed);
        _lbTap = WatchUi.loadResource(Rez.Drawables.lb_tap);
    }

    function onShow() as Void {
        _timer = new Timer.Timer();
        _timer.start(method(:onTick), 10000, true);
    }

    function onHide() as Void {
        if (_timer != null) {
            _timer.stop();
            _timer = null;
        }
    }

    function onTick() as Void {
        WatchUi.requestUpdate();
    }

    private function color(key as String) as Number {
        if ("light".equals(key))  { return 0xFFC93C; }
        if ("coffee".equals(key)) { return 0x7ED957; }
        if ("last".equals(key))   { return 0xF0933A; }
        if ("stop".equals(key))   { return 0xB03A50; }
        if ("wind".equals(key))   { return 0xB79AE0; }
        if ("sleep".equals(key))  { return 0x3A66B0; }
        return 0x5A525E;
    }

    private function loadPhase(key as String) as Void {
        if (key.equals(_key)) { return; }
        _key = key;
        var i = Rez.Drawables.ic_nocup;
        var w = Rez.Drawables.ph_stop;
        if ("light".equals(key))       { i = Rez.Drawables.ic_sun;   w = Rez.Drawables.ph_light; }
        else if ("wait".equals(key))   { i = Rez.Drawables.ic_nocup; w = Rez.Drawables.ph_wait; }
        else if ("coffee".equals(key)) { i = Rez.Drawables.ic_cup;   w = Rez.Drawables.ph_coffee; }
        else if ("last".equals(key))   { i = Rez.Drawables.ic_cup;   w = Rez.Drawables.ph_last; }
        else if ("wind".equals(key))   { i = Rez.Drawables.ic_moon;  w = Rez.Drawables.ph_wind; }
        else if ("sleep".equals(key))  { i = Rez.Drawables.ic_moon;  w = Rez.Drawables.ph_sleep; }
        _icon = WatchUi.loadResource(i);
        _word = WatchUi.loadResource(w);
    }

    // noon at the top, midnight at the bottom, clockwise
    private function deg(m as Number) as Number {
        return ((270 - (m / 4).toNumber()) % 360 + 360) % 360;
    }

    private function hhmm(m as Number) as String {
        var x = m % 1440;
        return (x / 60).toNumber().format("%02d") + ":" + (x % 60).format("%02d");
    }

    function onUpdate(dc as Dc) as Void {
        var MID = Graphics.TEXT_JUSTIFY_CENTER;
        var c   = System.getClockTime();                                // System.getClockTime()
        var m   = c.hour * 60 + c.min;
        var now = Time.now().value();
        var ph  = _log.phase(m);
        loadPhase(ph[2]);

        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();

        // 24-hour ring
        var rows = _log.plan();
        dc.setPenWidth(14);
        for (var i = 0; i < rows.size(); i += 1) {
            var a = deg(rows[i][0]);
            var b = deg(rows[i][1]);
            if (rows[i][1] > rows[i][0] && a != b) {
                dc.setColor(color(rows[i][2]), Graphics.COLOR_TRANSPARENT);
                dc.drawArc(195, 195, 184, Graphics.ARC_CLOCKWISE, a, b);
            }
        }
        dc.setPenWidth(1);
        var rad = (270.0 - m.toFloat() / 4.0) * Math.PI / 180.0;
        var px = 195 + (Math.cos(rad) * 184).toNumber();
        var py = 195 - (Math.sin(rad) * 184).toNumber();
        dc.setColor(0x000000, Graphics.COLOR_TRANSPARENT);
        dc.fillCircle(px, py, 11);
        dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
        dc.fillCircle(px, py, 8);
        dc.setColor(0x8A8290, Graphics.COLOR_TRANSPARENT);
        dc.drawText(195, 26, _small, "12", MID);
        dc.drawText(352, 185, _small, "18", MID);
        dc.drawText(195, 346, _small, "0", MID);
        dc.drawText(32, 185, _small, "6", MID);

        // what to do now
        dc.drawBitmap(167, 58, _icon);
        dc.drawBitmap(195 - (_word.getWidth() / 2).toNumber(), 122, _word);
        dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
        dc.drawText(195, 168, _small, "TO " + hhmm(ph[1]), MID);

        // caffeine estimate
        dc.drawBitmap(195 - (_lbNow.getWidth() / 2).toNumber(), 202, _lbNow);
        dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
        dc.drawText(178, 232, _big, _log.mgAt(now).format("%d"), MID);  // CaffeineLog.mgAt(now)
        dc.setColor(0x8A8290, Graphics.COLOR_TRANSPARENT);
        dc.drawText(264, 260, _small, "MG", MID);
        var toBed = (_log.bed - m + 1440) % 1440;
        dc.drawBitmap(186 - _lbBed.getWidth(), 290, _lbBed);
        dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
        dc.drawText(240, 292, _small, _log.mgAt(now + toBed * 60).format("%d") + " MG", MID);   // CaffeineLog.mgAt(bedtime)
        dc.drawBitmap(195 - (_lbTap.getWidth() / 2).toNumber(), 320, _lbTap);
    }
}

// ---------------------------------------------------------------- touch
class BodyClockDelegate extends WatchUi.BehaviorDelegate {

    private var _log as CaffeineLog;

    function initialize(log as CaffeineLog) {
        BehaviorDelegate.initialize();
        _log = log;
    }

    function onSelect() as Boolean {
        var menu = new DrinkMenu(_log);
        WatchUi.pushView(menu, new DrinkDelegate(_log, menu), WatchUi.SLIDE_UP);
        return true;
    }
}

class DrinkMenu extends WatchUi.Menu2 {

    private var _log as CaffeineLog;

    function initialize(log as CaffeineLog) {
        Menu2.initialize({:title => "Caffeine"});
        _log = log;
        addItem(new WatchUi.MenuItem("Coffee", "95 mg", "coffee", null));
        addItem(new WatchUi.MenuItem("Espresso", "65 mg", "espresso", null));
        addItem(new WatchUi.MenuItem("Tea", "40 mg", "tea", null));
        addItem(new WatchUi.MenuItem("Undo last", todayText(), "undo", null));
        addItem(new WatchUi.MenuItem("Wake up", clock(_log.wake), "wake", null));
        addItem(new WatchUi.MenuItem("Bedtime", clock(_log.bed), "bed", null));
    }

    function todayText() as String {
        return "today " + _log.mgToday(Time.today().value()).toString() + " of 400 mg";
    }

    function clock(m as Number) as String {
        return (m / 60).toNumber().format("%02d") + ":" + (m % 60).format("%02d");
    }

    function refresh() as Void {
        getItem(3).setSubLabel(todayText());
        getItem(4).setSubLabel(clock(_log.wake));
        getItem(5).setSubLabel(clock(_log.bed));
        WatchUi.requestUpdate();
    }
}

class DrinkDelegate extends WatchUi.Menu2InputDelegate {

    private var _log as CaffeineLog;
    private var _menu as DrinkMenu;

    function initialize(log as CaffeineLog, menu as DrinkMenu) {
        Menu2InputDelegate.initialize();
        _log = log;
        _menu = menu;
    }

    function onSelect(item as MenuItem) as Void {
        var id  = item.getId();
        var now = Time.now().value();
        var mg  = 0;
        if ("coffee".equals(id))        { mg = 95; }
        else if ("espresso".equals(id)) { mg = 65; }
        else if ("tea".equals(id))      { mg = 40; }
        else if ("undo".equals(id))     { _log.undo(); }
        else if ("wake".equals(id))     { _log.wake = _log.wake >= 600 ? 240 : _log.wake + 30; }        // 04:00-10:00, 30-minute steps
        else if ("bed".equals(id))      { _log.bed = nextBed(_log.bed); }                               // 20:00-02:00
        if (mg > 0) { _log.add(now, mg); }
        _log.save();
        if (mg > 0) {
            WatchUi.popView(WatchUi.SLIDE_DOWN);        // back to the dial, showing the new estimate
        } else {
            _menu.refresh();
        }
    }

    private function nextBed(b as Number) as Number {
        if (b == 120) { return 1200; }
        return (b + 30) % 1440;
    }
}
