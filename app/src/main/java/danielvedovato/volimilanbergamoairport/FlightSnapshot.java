package danielvedovato.volimilanbergamoairport;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class FlightSnapshot {
    static final long REFRESH_INTERVAL_MS = 5 * 60 * 1000L;
    private final JSONArray departures;
    private final JSONArray arrivals;
    private final String departuresUpdatedAt;
    private final String arrivalsUpdatedAt;
    private final long loadedAt;

    private FlightSnapshot(JSONObject json, long loadedAt) throws JSONException {
        departures = json.getJSONArray("partenze");
        arrivals = json.getJSONArray("arrivi");
        departuresUpdatedAt = json.getString("update_partenze");
        arrivalsUpdatedAt = json.getString("update_arrivi");
        this.loadedAt = loadedAt;
    }

    static FlightSnapshot parse(String body, long loadedAt) throws JSONException {
        return new FlightSnapshot(new JSONObject(body), loadedAt);
    }

    JSONArray flights(String direction) {
        return "partenze".equals(direction) ? departures : arrivals;
    }

    String updateTime(String direction) {
        String timestamp = "partenze".equals(direction) ? departuresUpdatedAt : arrivalsUpdatedAt;
        return timestamp.replaceAll("\\d{4}-\\d{2}-\\d{2}\\s*", "");
    }

    boolean isFresh(long now) {
        return now >= loadedAt && now - loadedAt < REFRESH_INTERVAL_MS;
    }
}
