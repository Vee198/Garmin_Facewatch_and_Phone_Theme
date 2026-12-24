// BreatheCat.mc - app: breathe with Euro's belly. 4 s in, 6 s out = 6 breaths a minute, 2 minutes. The watch taps your wrist at each change.
import Toybox.Application;
import Toybox.Attention;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Sensor;
import Toybox.System;
import Toybox.Timer;
import Toybox.WatchUi;

class BreatheCatApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        var v = new BreatheView();
        return [ v, new BreatheDelegate(v) ];
    }
}

class BreatheView extends WatchUi.View {

    // ---------- edit here ----------
    const IN_MS  = 4000;            // breathe in
    const OUT_MS = 6000;            // breathe out
    const CYCLES = 12;              // 12 x 10 s = 2 minutes
    const TICK   = 100;

    private var _timer = null;
    private var _state = 0;         // 0 ready, 1 running, 2 finished
    private var _ms    = 0;         // running time, from the system clock so it never drifts
    private var _t0    = 0;
    private var _phase = -1;
    private var _hr0   = null;      // heart rate at the start (Sensor.getInfo().heartRate)
    private var _hr1   = null;      // heart rate now / at the end
    private var _zen   as Array = [];
    private var _small;
    private var _txIn;
    private var _txOut;
    private var _txStart;
    private var _txDone;
    private var _txHint;

    function initialize() {
        View.initialize();
        _small = WatchUi.loadResource(Rez.Fonts.Small);
        var ids = [Rez.Drawables.zen0, Rez.Drawables.zen1, Rez.Drawables.zen2, Rez.Drawables.zen3, Rez.Drawables.zen4, Rez.Drawables.zen5, Rez.Drawables.zen6];
        for (var i = 0; i < 7; i += 1) { _zen.add(WatchUi.loadResource(ids[i])); }
        _txIn    = WatchUi.loadResource(Rez.Drawables.tx_in);
        _txOut   = WatchUi.loadResource(Rez.Drawables.tx_out);
        _txStart = WatchUi.loadResource(Rez.Drawables.tx_start);
        _txDone  = WatchUi.loadResource(Rez.Drawables.tx_done);
        _txHint  = WatchUi.loadResource(Rez.Drawables.tx_hint);
    }

    function onShow() as Void {
        Sensor.setEnabledSensors([Sensor.SENSOR_HEARTRATE]);
    }

    function onHide() as Void {
        stop(0);
        Sensor.setEnabledSensors([]);
    }

    function toggle() as Void {
        if (_state == 1) {
            stop(0);
        } else {
            _state = 1;
            _ms    = 0;
            _phase = -1;
            _hr0   = heart();
            _hr1   = _hr0;
            _t0    = System.getTimer();
            _timer = new Timer.Timer();
            _timer.start(method(:onTick), TICK, true);
        }
        WatchUi.requestUpdate();
    }

    private function stop(state as Number) as Void {
        if (_timer != null) {
            _timer.stop();
            _timer = null;
        }
        if (_state == 1 || state == 2) { _state = state; }
    }

    private function heart() {
        return Sensor.getInfo().heartRate;
    }

    private function buzz(strength as Number, ms as Number) as Void {
        if (Attention has :vibrate) { Attention.vibrate([new Attention.VibeProfile(strength, ms)]); }
    }

    function onTick() as Void {
        _ms = System.getTimer() - _t0;
        var h = heart();
        if (h != null) {
            _hr1 = h;
            if (_hr0 == null) { _hr0 = h; }             // the sensor needs a few seconds to wake up
        }
        if (_ms >= CYCLES * (IN_MS + OUT_MS)) {
            stop(2);
            buzz(80, 700);
        } else {
            var p = (_ms % (IN_MS + OUT_MS)) < IN_MS ? 0 : 1;
            if (p != _phase) {
                _phase = p;
                buzz(p == 0 ? 60 : 30, p == 0 ? 250 : 120);     // strong = in, light = out
            }
        }
        WatchUi.requestUpdate();
    }

    private function pic(dc as Dc, y as Number, p) as Void {
        dc.drawBitmap(195 - (p.getWidth() / 2).toNumber(), y, p);
    }

    function onUpdate(dc as Dc) as Void {
        var MID = Graphics.TEXT_JUSTIFY_CENTER;
        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();

        var air = 0.0;                                  // 0 = empty, 1 = full
        var left = 0;
        if (_state == 1) {
            var t = _ms % (IN_MS + OUT_MS);
            if (t < IN_MS) {
                air  = t.toFloat() / IN_MS.toFloat();
                left = ((IN_MS - t + 999) / 1000).toNumber();
            } else {
                air  = 1.0 - (t - IN_MS).toFloat() / OUT_MS.toFloat();
                left = ((IN_MS + OUT_MS - t + 999) / 1000).toNumber();
            }
            air = air * air * (3.0 - 2.0 * air);        // soft start and stop
            var c = _phase == 1 ? 0xB79AE0 : 0x7CCBF5;
            dc.setPenWidth(12);
            dc.setColor(0x231F28, Graphics.COLOR_TRANSPARENT);
            dc.drawCircle(195, 195, 186);
            dc.setColor(c, Graphics.COLOR_TRANSPARENT);
            var deg = (air * 360.0).toNumber();         // the ring fills as you breathe in and empties as you breathe out
            if (deg >= 359) {
                dc.drawCircle(195, 195, 186);
            } else if (deg >= 2) {
                dc.drawArc(195, 195, 186, Graphics.ARC_CLOCKWISE, 90, (90 - deg + 360) % 360);
            }
            dc.setPenWidth(1);
        }
        pic(dc, 106, _zen[(air * 6.0 + 0.5).toNumber()]);

        dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
        if (_state == 0) {
            pic(dc, 56, _txStart);
            pic(dc, 312, _txHint);
        } else if (_state == 1) {
            pic(dc, 44, _phase == 1 ? _txOut : _txIn);
            dc.drawText(195, 84, _small, left.format("%d"), MID);
            dc.setColor(0x8A8290, Graphics.COLOR_TRANSPARENT);
            var sec = ((CYCLES * (IN_MS + OUT_MS) - _ms) / 1000).toNumber();
            dc.drawText(195, 312, _small, (sec / 60).toNumber().format("%d") + ":" + (sec % 60).format("%02d"), MID);
        } else {
            pic(dc, 56, _txDone);
        }
        if (_state != 0 && _hr1 != null) {
            dc.setColor(0xF0506E, Graphics.COLOR_TRANSPARENT);
            dc.drawText(195, 338, _small, _state == 2 ? "HR " + _hr0.format("%d") + "-" + _hr1.format("%d") : "HR " + _hr1.format("%d"), MID);
        }
    }
}

class BreatheDelegate extends WatchUi.BehaviorDelegate {

    private var _view as BreatheView;

    function initialize(view as BreatheView) {
        BehaviorDelegate.initialize();
        _view = view;
    }

    function onSelect() as Boolean {
        _view.toggle();
        return true;
    }
}
