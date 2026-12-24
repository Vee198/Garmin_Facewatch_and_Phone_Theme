// CareMenu.mc - touch menu (Customize): feed, pet, play, choose the cat.
import Toybox.ActivityMonitor;
import Toybox.Lang;
import Toybox.Time;
import Toybox.WatchUi;

class CareMenu extends WatchUi.Menu2 {

    var engine as CatEngine;

    function initialize() {
        Menu2.initialize({:title => "Cat care"});
        engine = new CatEngine();
        var steps = ActivityMonitor.getInfo().steps;                    // ActivityMonitor.getInfo().steps
        engine.tick(Time.now().value(), Time.today().value(), steps == null ? 0 : steps);
        addItem(new WatchUi.MenuItem("Give treat", treatText(), "treat", null));
        addItem(new WatchUi.MenuItem("Pet", loveText(), "pet", null));
        addItem(new WatchUi.MenuItem("Play", loveText(), "play", null));
        addItem(new WatchUi.MenuItem("Trick", "its own move", "trick", null));
        addItem(new WatchUi.MenuItem("Cat", catText(), "cat", null));
    }

    function treatText() as String {
        return engine.treats.toString() + " left, food " + engine.food.toNumber().toString() + "%";
    }

    function loveText() as String {
        return "love " + engine.love.toNumber().toString() + "%";
    }

    function catText() as String {
        return ["Auto (daily)", "Highlow", "Chiro", "Euro", "Ferrero"][engine.pick];
    }

    function refresh() as Void {
        getItem(0).setSubLabel(treatText());
        getItem(1).setSubLabel(loveText());
        getItem(2).setSubLabel(loveText());
        getItem(4).setSubLabel(catText());
        engine.save();
        WatchUi.requestUpdate();
    }
}

class CareMenuDelegate extends WatchUi.Menu2InputDelegate {

    private var _menu as CareMenu;

    function initialize(menu as CareMenu) {
        Menu2InputDelegate.initialize();
        _menu = menu;
    }

    function onSelect(item as MenuItem) as Void {
        var id = item.getId();
        var e = _menu.engine;
        if ("treat".equals(id)) {
            e.giveTreat();
        } else if ("pet".equals(id)) {
            e.pet();
        } else if ("play".equals(id)) {
            e.play();
        } else if ("trick".equals(id)) {
            e.action = "trick";
        } else {
            e.pick = (e.pick + 1) % 5;
        }
        _menu.refresh();
    }
}
