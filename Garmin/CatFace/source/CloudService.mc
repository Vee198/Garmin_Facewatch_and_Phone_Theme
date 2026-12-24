// CloudService.mc - runs every 15 minutes in the background: asks the Worker for the next appointments (through the phone).
import Toybox.Background;
import Toybox.Communications;
import Toybox.Lang;
import Toybox.System;

(:background)
class CloudService extends System.ServiceDelegate {

    function initialize() {
        ServiceDelegate.initialize();
    }

    function onTemporalEvent() as Void {
        if (CLOUD_URL.length() == 0) {
            Background.exit(null);
            return;
        }
        Communications.makeWebRequest(CLOUD_URL + "/next", null, {
            :method       => Communications.HTTP_REQUEST_METHOD_GET,
            :headers      => { "Authorization" => "Bearer " + CLOUD_TOKEN },
            :responseType => Communications.HTTP_RESPONSE_CONTENT_TYPE_JSON
        }, method(:onReceive));
    }

    function onReceive(code as Number, data as Dictionary or String or Null) as Void {
        Background.exit((code == 200 && data instanceof Dictionary) ? data["n"] : null);
    }
}
