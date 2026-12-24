// BodyCat.mc - widget: Body Battery now, high / low, 12-hour chart, change per hour, and a cat that matches your energy.
// Every number comes from SensorHistory.getBodyBatteryHistory (see readHistory).
import Toybox.Application;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;
import Toybox.SensorHistory;
import Toybox.System;
import Toybox.Time;
import Toybox.Timer;
import Toybox.WatchUi;

class BodyCatApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        return [ new BodyCatView() ];
    }
}

class BodyCatView extends WatchUi.View {

    // cat by level: 75+ Highlow happy, 50+ Ferrero, 25+ Chiro (unimpressed), below Euro (asleep)
    const FULL = 75;
    const OK   = 50;
    const LOW  = 25;
    const BARS = 36;                // 36 bars x 20 minutes = 12 hours
    const BAR_SEC = 1200;

    private var _timer = null;
    private var _f     = 0;
    private var _big   = null;
    private var _small = null;
    private var _imgs  = [];
    private var _word  = null;
    private var _now   = null;      // newest value that is not empty
    private var _hi    = null;
    private var _lo    = null;
    private var _rate  = null;      // points per hour over the last 2 hours
    private var _bars  = [];

    function initialize() {
        View.initialize();
        _big   = WatchUi.loadResource(Rez.Fonts.Big);
        _small = WatchUi.loadResource(Rez.Fonts.Small);
    }

    function onShow() as Void {
        readHistory();
        pickCat();
        _timer = new Timer.Timer();
        _timer.start(method(:onTick), 400, true);
    }

    function onHide() as Void {
        if (_timer != null) {
            _timer.stop();
            _timer = null;
        }
    }

    function onTick() as Void {
        _f += 1;
        if (_f % 150 == 0) {                            // once a minute
            readHistory();
            pickCat();
        }
        WatchUi.requestUpdate();
    }

    private function readHistory() as Void {
        _now = null; _hi = null; _lo = null; _rate = null;
        _bars = [];
        for (var i = 0; i < BARS; i += 1) { _bars.add(null); }
        if (!(Toybox has :SensorHistory)) { return; }
        if (!(SensorHistory has :getBodyBatteryHistory)) { return; }
        var iter = SensorHistory.getBodyBatteryHistory({:period => new Time.Duration(43200), :order => SensorHistory.ORDER_NEWEST_FIRST});
        var t0 = Time.now().value();
        var oldV = null;
        var oldT = 0;
        var smp = iter.next();
        while (smp != null) {
            var v = smp.data;
            if (v != null && v <= 100 && smp.when != null) {
                var ago = t0 - smp.when.value();
                if (_now == null) { _now = v; }
                if (_hi == null || v > _hi) { _hi = v; }
                if (_lo == null || v < _lo) { _lo = v; }
                if (ago <= 7200) { oldV = v; oldT = ago; }
                var k = BARS - 1 - (ago / BAR_SEC).toNumber();
                if (k >= 0 && k < BARS && _bars[k] == null) { _bars[k] = v; }
            }
            smp = iter.next();
        }
        if (oldV != null && oldT >= 1800) {             // needs at least 30 minutes of data
            _rate = ((_now - oldV).toFloat() * 3600.0 / oldT.toFloat());
        }
    }

    private function pickCat() as Void {
        _imgs = [];
        var ids = [Rez.Drawables.euro_sleep0, Rez.Drawables.euro_sleep1];
        var w = Rez.Drawables.st_empty;
        if (_now == null)      { w = Rez.Drawables.st_none; }
        else if (_now >= FULL) { w = Rez.Drawables.st_full; ids = [Rez.Drawables.highlow_happy0, Rez.Drawables.highlow_happy1]; }
        else if (_now >= OK)   { w = Rez.Drawables.st_ok;   ids = [Rez.Drawables.ferrero_idle0, Rez.Drawables.ferrero_idle1]; }
        else if (_now >= LOW)  { w = Rez.Drawables.st_low;  ids = [Rez.Drawables.chiro_idle0, Rez.Drawables.chiro_idle1]; }
        _imgs.add(WatchUi.loadResource(ids[0]));
        _imgs.add(WatchUi.loadResource(ids[1]));
        _word = WatchUi.loadResource(w);
    }

    private function color(v) as Number {
        if (v >= FULL) { return 0x7ED957; }
        if (v >= OK)   { return 0xFFC93C; }
        if (v >= LOW)  { return 0xF0933A; }
        return 0xF0506E;
    }

    private function num(v) as String {
        return v == null ? "--" : v.toNumber().format("%d");
    }

    function onUpdate(dc as Dc) as Void {
        var MID = Graphics.TEXT_JUSTIFY_CENTER;
        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();

        // ring = level
        dc.setPenWidth(10);
        dc.setColor(0x2E2830, Graphics.COLOR_TRANSPARENT);
        dc.drawCircle(195, 195, 188);
        if (_now != null) {
            dc.setColor(color(_now), Graphics.COLOR_TRANSPARENT);
            if (_now >= 100) {
                dc.drawCircle(195, 195, 188);
            } else if (_now >= 1) {
                var end = 90 - (_now * 3.6).toNumber();
                if (end < 0) { end += 360; }
                dc.drawArc(195, 195, 188, Graphics.ARC_CLOCKWISE, 90, end);
            }
        }
        dc.setPenWidth(1);

        dc.drawBitmap(103, 104, _imgs[(_f / 2).toNumber() % 2]);

        dc.setColor(0xC9C2CC, Graphics.COLOR_TRANSPARENT);
        dc.drawText(195, 40, _small, "BODY BATT", MID);
        dc.drawText(82, 74, _small, "HI", MID);
        dc.drawText(308, 74, _small, "LO", MID);
        dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
        dc.drawText(82, 98, _small, num(_hi), MID);
        dc.drawText(308, 98, _small, num(_lo), MID);
        dc.setColor(_now == null ? 0xC9C2CC : color(_now), Graphics.COLOR_TRANSPARENT);
        if (_now == null) {
            dc.drawText(195, 82, _small, "--", MID);
        } else {
            dc.drawText(195, 68, _big, num(_now), MID);
        }
        dc.drawBitmap(195 - (_word.getWidth() / 2).toNumber(), 282, _word);

        // last 12 hours, oldest on the left
        for (var i = 0; i < BARS; i += 1) {
            var v = _bars[i];
            if (v != null) {
                var h = 2 + (v * 30 / 100).toNumber();
                dc.setColor(color(v), Graphics.COLOR_TRANSPARENT);
                dc.fillRectangle(105 + i * 5, 346 - h, 4, h);
            }
        }
        if (_rate != null) {
            var r = Math.round(_rate).toNumber();
            dc.setColor(0xC9C2CC, Graphics.COLOR_TRANSPARENT);
            dc.drawText(195, 351, _small, (r > 0 ? "+" : "") + r.format("%d") + "/H", MID);
        }
    }
}
