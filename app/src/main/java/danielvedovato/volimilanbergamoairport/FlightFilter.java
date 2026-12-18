package danielvedovato.volimilanbergamoairport;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;

final class FlightFilter {
    private FlightFilter() {}

    static JSONArray visible(JSONArray flights, Calendar now) {
        JSONArray result = new JSONArray();
        int current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        for (int i = 0; i < flights.length(); i++) {
            JSONObject flight = flights.optJSONObject(i);
            if (flight != null && !expired(flight, current)) result.put(flight);
        }
        return result;
    }

    static boolean expired(JSONObject flight, int current) {
        String note = flight.optString("note");
        if (!"Decollato".equalsIgnoreCase(note) && !"Atterrato".equalsIgnoreCase(note)) return false;
        int scheduled = FlightTiming.minutes(flight.optString("sched"));
        int estimated = FlightTiming.minutes(flight.optString("stim"));
        if (scheduled < 0 || estimated < 0) return false;
        int latest = Math.max(scheduled, FlightTiming.relativeEstimate(scheduled, estimated));
        // The feed contains times without dates; resolve the nearest occurrence across midnight.
        int age = Math.floorMod(current - latest + 720, 1440) - 720;
        return age > 30;
    }
}
