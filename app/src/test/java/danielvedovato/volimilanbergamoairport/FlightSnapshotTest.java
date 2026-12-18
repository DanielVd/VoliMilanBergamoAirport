package danielvedovato.volimilanbergamoairport;

import org.json.JSONException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FlightSnapshotTest {
    private static final String RESPONSE = "{"
            + "\"partenze\":[{\"apt\":\"Catania\",\"volo\":\"V7 01703\",\"sched\":\"07:00\",\"stim\":\"06:55\",\"note\":\"Partito\"}],"
            + "\"arrivi\":[{\"apt\":\"Roma\",\"volo\":\"DX 01701\",\"sched\":\"09:15\",\"stim\":\"09:44\",\"note\":\"Atterrato\"}],"
            + "\"update_partenze\":\"2026-12-16 09:30:02\",\"update_arrivi\":\"09:30:01\"}";

    @Test
    public void preservesBothDirectionsAndOriginalFields() throws JSONException {
        FlightSnapshot snapshot = FlightSnapshot.parse(RESPONSE, 1000);
        assertEquals("V7 01703", snapshot.flights("partenze").getJSONObject(0).getString("volo"));
        assertEquals("DX 01701", snapshot.flights("arrivi").getJSONObject(0).getString("volo"));
        assertEquals("06:55", snapshot.flights("partenze").getJSONObject(0).getString("stim"));
        assertEquals("Atterrato", snapshot.flights("arrivi").getJSONObject(0).getString("note"));
    }

    @Test
    public void preservesDirectionSpecificTimestamps() throws JSONException {
        FlightSnapshot snapshot = FlightSnapshot.parse(RESPONSE, 1000);
        assertEquals("09:30:02", snapshot.updateTime("partenze"));
        assertEquals("09:30:01", snapshot.updateTime("arrivi"));
    }

    @Test
    public void expiresAfterFiveMinutes() throws JSONException {
        FlightSnapshot snapshot = FlightSnapshot.parse(RESPONSE, 1000);
        assertTrue(snapshot.isFresh(1000));
        assertTrue(snapshot.isFresh(300999));
        assertFalse(snapshot.isFresh(301000));
        assertFalse(snapshot.isFresh(999));
    }

    @Test
    public void acceptsEmptyFlightLists() throws JSONException {
        FlightSnapshot snapshot = FlightSnapshot.parse(
                "{\"partenze\":[],\"arrivi\":[],\"update_partenze\":\"12:00:00\",\"update_arrivi\":\"12:00:01\"}", 0);
        assertEquals(0, snapshot.flights("partenze").length());
        assertEquals(0, snapshot.flights("arrivi").length());
    }

    @Test(expected = JSONException.class)
    public void rejectsIncompleteResponse() throws JSONException {
        FlightSnapshot.parse("{\"partenze\":[]}", 0);
    }

    @Test(expected = JSONException.class)
    public void rejectsInvalidJson() throws JSONException {
        FlightSnapshot.parse("not json", 0);
    }
}
