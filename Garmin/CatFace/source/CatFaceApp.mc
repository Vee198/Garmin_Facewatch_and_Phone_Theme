import Toybox.Application;
import Toybox.Application.Storage;
import Toybox.Background;
import Toybox.Lang;
import Toybox.System;
import Toybox.Time;
import Toybox.WatchUi;

(:background)
class CatFaceApp extends Application.AppBase {

    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        if (CLOUD_URL.length() > 0) {
            Background.registerForTemporalEvent(new Time.Duration(15 * 60));
        }
        return [ new CatFaceView() ];
    }

    // Opened from: hold the watch face -> Cat Face -> Customize (pencil).
    // This is the only place where a watch face on the Venu may receive taps.
    function getSettingsView() as [Views] or [Views, InputDelegates] or Null {
        var menu = new CareMenu();
        return [ menu, new CareMenuDelegate(menu) ];
    }

    function getServiceDelegate() as [System.ServiceDelegate] {
        return [ new CloudService() ];
    }

    // [[title, start epoch], ...] from CloudService; null = no answer, keep the old list
    function onBackgroundData(data as Application.PersistableType) as Void {
        if (data instanceof Array) {
            Storage.setValue("next", data);
            WatchUi.requestUpdate();
        }
    }
}
