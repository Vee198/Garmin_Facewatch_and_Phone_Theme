// CatEngine.mc - the Tamagotchi rules. No drawing here. All numbers you may want to tune are the constants below.
import Toybox.Application.Storage;
import Toybox.Lang;

class CatEngine {

    // ---------- game balance (edit here) ----------
    const FOOD_PER_HOUR  = 3.0;     // food lost per hour
    const LOVE_PER_HOUR  = 2.0;     // love lost per hour
    const STEPS_PER_FOOD = 100.0;   // this many steps = +1 food
    const LOVE_PER_LOOK  = 2.0;     // each wrist raise (max once a minute)
    const TREAT_FOOD     = 25.0;    // one treat from the Customize menu
    const TREATS_PER_DAY = 3;
    const PET_LOVE       = 10.0;    // "Pet" in the Customize menu
    const PLAY_LOVE      = 15.0;    // "Play" in the Customize menu
    const STEPS_PER_LEVEL = 10000;  // total steps since adoption per level

    // ---------- state (saved in Application.Storage under "cat") ----------
    var food as Float = 70.0;            // 0..100
    var love as Float = 60.0;            // 0..100
    var total as Number = 0;               // steps walked together since adoption
    var treats as Number = 3;               // treats left today
    var pick as Number = 0;               // 0 = auto (a different cat every day), 1..4 = fixed cat
    var action as String = "";              // "treat" / "pet" / "play" waiting to be shown on the face
    var levelSeen as Number = 1;
    var gained as Number = 0;               // steps since the last look (not saved)
    private var _ts as Number = 0;         // last tick, epoch seconds
    private var _day as Number = 0;         // last tick, start of day
    private var _steps as Number = 0;         // step counter at last tick
    private var _look as Number = 0;         // last wrist raise that counted

    function initialize() {
        load();
    }

    function load() as Void {
        var d = Storage.getValue("cat");
        if (d instanceof Array && d.size() == 11) {
            food = d[0]; love = d[1]; total = d[2]; treats = d[3]; pick = d[4]; action = d[5];
            levelSeen = d[6]; _ts = d[7]; _day = d[8]; _steps = d[9]; _look = d[10];
        }
    }

    function save() as Void {
        Storage.setValue("cat", [food, love, total, treats, pick, action, levelSeen, _ts, _day, _steps, _look]);
    }

    // Time passes: hunger and loneliness grow, walked steps become food and experience.
    function tick(now as Number, today as Number, steps as Number) as Void {
        if (_ts == 0) {                                 // first run = adoption day; earlier steps do not count
            _ts = now; _day = today; _steps = steps;
            return;
        }
        var hours = (now - _ts).toFloat() / 3600.0;
        if (hours < 0.0) { hours = 0.0; }
        if (hours > 72.0) { hours = 72.0; }
        var walked = steps - _steps;
        if (today != _day) {
            walked = steps;                             // the step counter restarted at midnight
            treats = TREATS_PER_DAY;
        }
        if (walked < 0) { walked = 0; }
        food = clamp(food - hours * FOOD_PER_HOUR + walked.toFloat() / STEPS_PER_FOOD);
        love = clamp(love - hours * LOVE_PER_HOUR);
        total += walked;
        gained += walked;
        _ts = now; _day = today; _steps = steps;
    }

    function look(now as Number) as Void {              // the owner raised the wrist
        if (now - _look >= 60) {
            love = clamp(love + LOVE_PER_LOOK);
            _look = now;
        }
    }

    function giveTreat() as Boolean {
        if (treats <= 0) { return false; }
        treats -= 1;
        food = clamp(food + TREAT_FOOD);
        action = "treat";
        return true;
    }

    function pet() as Void {
        love = clamp(love + PET_LOVE);
        action = "pet";
    }

    function play() as Void {
        love = clamp(love + PLAY_LOVE);
        action = "play";
    }

    function level() as Number {
        return 1 + (total / STEPS_PER_LEVEL).toNumber();
    }

    // 0 highlow, 1 chiro, 2 euro, 3 ferrero
    function catIndex(today as Number) as Number {
        if (pick > 0) { return pick - 1; }
        return ((today + 43200) / 86400).toNumber() % 4;
    }

    private function clamp(v as Float) as Float {
        if (v < 0.0) { return 0.0; }
        if (v > 100.0) { return 100.0; }
        return v;
    }
}
