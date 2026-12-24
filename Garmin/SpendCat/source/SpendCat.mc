// SpendCat.mc - widget: log an expense in 3 taps (category -> amount -> save).
// Saved on the watch first; sent to the Worker (POST /spend) when the phone is near, and retried until it arrives.
import Toybox.Application;
import Toybox.Application.Storage;
import Toybox.Attention;
import Toybox.Communications;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.System;
import Toybox.Time;
import Toybox.Timer;
import Toybox.WatchUi;

class SpendCatApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        var book = new SpendBook();
        return [ new SpendView(book, 0), new SpendDelegate(book, 0) ];
    }
}

// ---------------------------------------------------------------- the notebook
class SpendBook {

    var log   as Array = [];        // this device's entries, newest last: [id, epoch, category, baht]; the last 60 are kept
    var queue as Array = [];        // entries not yet accepted by the Worker
    var cat   as String = "food";   // being entered now
    var amt   as Number = 0;
    var saved as Boolean = false;   // show "saved" on the first page
    private var _n as Number = 0;
    private var _busy as Boolean = false;

    function initialize() {
        var d = Storage.getValue("book");
        if (d instanceof Array && d.size() == 3) {
            log = d[0]; queue = d[1]; _n = d[2];
        }
    }

    function store() as Void {
        Storage.setValue("book", [log, queue, _n]);
    }

    private function push(baht as Number, category as String) as Void {
        var now = Time.now().value();
        _n += 1;
        var e = [now.toString() + "-" + _n.toString(), now, category, baht];
        log.add(e);
        if (log.size() > 60) { log = log.slice(1, null); }
        queue.add(e);                                   // waits here even before the cloud is set up
        if (queue.size() > 300) { queue = queue.slice(1, null); }
    }

    function save() as Void {
        if (amt <= 0) { return; }
        push(amt, cat);
        saved = true;
        store();
        sync();
    }

    // The Worker keeps a full trail: undo adds a negative line instead of deleting.
    function undo() as Void {
        if (log.size() == 0) { return; }
        var e = log[log.size() - 1];
        if (e[3] < 0) { return; }                       // already undone
        push(-e[3], e[2]);
        saved = false;
        store();
        sync();
    }

    function today() as Number {
        var from = Time.today().value();
        var sum = 0;
        for (var i = 0; i < log.size(); i += 1) {
            if (log[i][1] >= from) { sum += log[i][3]; }
        }
        return sum;
    }

    function sync() as Void {
        if (_busy || queue.size() == 0 || CLOUD_URL.length() == 0) { return; }
        if (!System.getDeviceSettings().phoneConnected) { return; }
        _busy = true;
        var e = queue[0];
        Communications.makeWebRequest(CLOUD_URL + "/spend", { "id" => e[0], "t" => e[1], "c" => e[2], "a" => e[3] }, {
            :method       => Communications.HTTP_REQUEST_METHOD_POST,
            :headers      => { "Authorization" => "Bearer " + CLOUD_TOKEN, "Content-Type" => Communications.REQUEST_CONTENT_TYPE_JSON },
            :responseType => Communications.HTTP_RESPONSE_CONTENT_TYPE_JSON
        }, method(:onSent));
    }

    function onSent(code as Number, data as Dictionary or String or Null) as Void {
        _busy = false;
        if (code == 200 && queue.size() > 0) {
            queue = queue.slice(1, null);
            store();
            sync();                                     // next one
        }
        WatchUi.requestUpdate();
    }
}

// ---------------------------------------------------------------- where the buttons are: [x, y, w, h]
module Pad {
    function cats() as Array    { return ["food", "coffee", "travel", "shop", "cat", "other"]; }
    function amounts() as Array { return [20, 40, 50, 60, 80, 100, 150, 200, 300, 500, 1000, 2000]; }
    function steps() as Array   { return [-10, -1, 1, 10]; }

    function rects(page as Number) as Array {
        var out = [];
        if (page == 0) {
            for (var i = 0; i < 6; i += 1) { out.add([44 + (i % 3) * 102, 118 + (i / 3).toNumber() * 92, 98, 88]); }
            out.add([110, 326, 170, 44]);               // undo
        } else if (page == 1) {
            for (var j = 0; j < 12; j += 1) { out.add([57 + (j % 3) * 94, 92 + (j / 3).toNumber() * 60, 90, 56]); }
        } else {
            for (var k = 0; k < 4; k += 1) { out.add([43 + k * 77, 200, 73, 56]); }
            out.add([85, 270, 220, 70]);                // save
        }
        return out;
    }

    function hit(page as Number, x as Number, y as Number) as Number {
        var r = rects(page);
        for (var i = 0; i < r.size(); i += 1) {
            if (x >= r[i][0] && x < r[i][0] + r[i][2] && y >= r[i][1] && y < r[i][1] + r[i][3]) { return i; }
        }
        return -1;
    }
}

// ---------------------------------------------------------------- screen. page 0 = category, 1 = amount, 2 = check and save
class SpendView extends WatchUi.View {

    private var _book as SpendBook;
    private var _page as Number;
    private var _big;
    private var _small;
    private var _pics as Array = [];
    private var _today = null;
    private var _undo  = null;
    private var _done  = null;
    private var _save  = null;

    function initialize(book as SpendBook, page as Number) {
        View.initialize();
        _book  = book;
        _page  = page;
        _big   = WatchUi.loadResource(Rez.Fonts.Big);
        _small = WatchUi.loadResource(Rez.Fonts.Small);
        var ic = [Rez.Drawables.ic_food, Rez.Drawables.ic_coffee, Rez.Drawables.ic_travel, Rez.Drawables.ic_shop, Rez.Drawables.ic_cat, Rez.Drawables.ic_other];
        var tx = [Rez.Drawables.tx_food, Rez.Drawables.tx_coffee, Rez.Drawables.tx_travel, Rez.Drawables.tx_shop, Rez.Drawables.tx_cat, Rez.Drawables.tx_other];
        for (var i = 0; i < 6; i += 1) {
            _pics.add([WatchUi.loadResource(ic[i]), WatchUi.loadResource(tx[i])]);
        }
        if (page == 0) {
            _today = WatchUi.loadResource(Rez.Drawables.tx_today);
            _undo  = WatchUi.loadResource(Rez.Drawables.tx_undo);
            _done  = WatchUi.loadResource(Rez.Drawables.tx_saved);
        } else if (page == 2) {
            _save  = WatchUi.loadResource(Rez.Drawables.tx_save);
        }
    }

    function onShow() as Void {
        if (_page == 0) { _book.sync(); }
    }

    private function button(dc as Dc, r as Array, color as Number) as Void {
        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        dc.fillRoundedRectangle(r[0], r[1], r[2], r[3], 14);
    }

    private function pic(dc as Dc, cx as Number, y as Number, p) as Void {
        dc.drawBitmap(cx - (p.getWidth() / 2).toNumber(), y, p);
    }

    function onUpdate(dc as Dc) as Void {
        var MID = Graphics.TEXT_JUSTIFY_CENTER;
        var r = Pad.rects(_page);
        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();

        if (_page == 0) {
            pic(dc, 195, 22, _book.saved ? _done : _today);
            dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
            dc.drawText(195, 58, _big, _book.today().format("%d"), MID);        // SpendBook.today()
            for (var i = 0; i < 6; i += 1) {
                button(dc, r[i], 0x231F28);
                pic(dc, r[i][0] + 49, r[i][1] + 8, _pics[i][0]);
                pic(dc, r[i][0] + 49, r[i][1] + 57, _pics[i][1]);
            }
            var n = _book.queue.size();
            dc.setColor(0x8A8290, Graphics.COLOR_TRANSPARENT);
            if (n > 0 && CLOUD_URL.length() > 0) { dc.drawText(195, 306, _small, "WAIT " + n.format("%d"), MID); }    // not yet on the Worker
            if (_book.log.size() > 0) { pic(dc, 195, 336, _undo); }
        } else if (_page == 1) {
            var a = Pad.amounts();
            var k = catIndex();
            dc.drawBitmap(136, 40, _pics[k][0]);
            dc.drawBitmap(188, 50, _pics[k][1]);
            for (var j = 0; j < 12; j += 1) {
                button(dc, r[j], 0x231F28);
                dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
                dc.drawText(r[j][0] + 45, r[j][1] + 18, _small, a[j].format("%d"), MID);
            }
        } else {
            var c = catIndex();
            var s = Pad.steps();
            pic(dc, 195, 34, _pics[c][0]);
            pic(dc, 195, 84, _pics[c][1]);
            dc.setColor(0xFFFFFF, Graphics.COLOR_TRANSPARENT);
            dc.drawText(195, 130, _big, _book.amt.format("%d"), MID);
            for (var m = 0; m < 4; m += 1) {
                button(dc, r[m], 0x231F28);
                dc.setColor(0xC9C2CC, Graphics.COLOR_TRANSPARENT);
                dc.drawText(r[m][0] + 36, r[m][1] + 18, _small, (s[m] > 0 ? "+" : "") + s[m].format("%d"), MID);
            }
            button(dc, r[4], 0x2E8B4A);
            dc.setColor(0x000000, Graphics.COLOR_TRANSPARENT);
            dc.fillRoundedRectangle(r[4][0] + 5, r[4][1] + 5, r[4][2] - 10, r[4][3] - 10, 10);
            pic(dc, 195, r[4][1] + 18, _save);
        }
    }

    private function catIndex() as Number {
        var c = Pad.cats();
        for (var i = 0; i < 6; i += 1) {
            if (c[i].equals(_book.cat)) { return i; }
        }
        return 5;
    }
}

// ---------------------------------------------------------------- touch
class SpendDelegate extends WatchUi.BehaviorDelegate {

    private var _book as SpendBook;
    private var _page as Number;

    function initialize(book as SpendBook, page as Number) {
        BehaviorDelegate.initialize();
        _book = book;
        _page = page;
    }

    function onTap(evt as ClickEvent) as Boolean {
        var p = evt.getCoordinates();
        var i = Pad.hit(_page, p[0], p[1]);
        if (i < 0) { return true; }
        if (_page == 0) {
            if (i == 6) {
                _book.undo();
                WatchUi.requestUpdate();
            } else {
                _book.cat = Pad.cats()[i];
                _book.saved = false;
                WatchUi.pushView(new SpendView(_book, 1), new SpendDelegate(_book, 1), WatchUi.SLIDE_LEFT);
            }
        } else if (_page == 1) {
            _book.amt = Pad.amounts()[i];
            WatchUi.switchToView(new SpendView(_book, 2), new SpendDelegate(_book, 2), WatchUi.SLIDE_LEFT);
        } else if (i < 4) {
            _book.amt += Pad.steps()[i];
            if (_book.amt < 1) { _book.amt = 1; }
            WatchUi.requestUpdate();
        } else {
            _book.save();
            if (Attention has :vibrate) { Attention.vibrate([new Attention.VibeProfile(60, 120)]); }
            WatchUi.popView(WatchUi.SLIDE_RIGHT);
        }
        return true;
    }
}
