package danielvedovato.volimilanbergamoairport;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class FlightFilterTest {
    private JSONObject flight(String sched, String stim, String note) throws Exception {
        return new JSONObject().put("sched", sched).put("stim", stim).put("note", note);
    }

    @Test public void completedThreshold() throws Exception {
        assertFalse(FlightFilter.expired(flight("10:00", "10:10", "Decollato"), 640));
        assertTrue(FlightFilter.expired(flight("10:00", "10:10", "Decollato"), 641));
    }

    @Test public void midnight() throws Exception {
        assertTrue(FlightFilter.expired(flight("23:40", "23:50", "Atterrato"), 25));
        assertFalse(FlightFilter.expired(flight("23:50", "00:10", "Atterrato"), 40));
        assertTrue(FlightFilter.expired(flight("23:50", "00:10", "Atterrato"), 41));
        assertFalse(FlightFilter.expired(flight("23:50", "00:10", "Atterrato"), 1435));
    }

    @Test public void otherStatesAndInvalidTimes() throws Exception {
        assertFalse(FlightFilter.expired(flight("10:00", "10:00", "Cancellato"), 700));
        assertFalse(FlightFilter.expired(flight("10:00", "--:--", "Decollato"), 700));
        assertFalse(FlightFilter.expired(flight("10:00", "10:00", "In ritardo"), 700));
    }
}
