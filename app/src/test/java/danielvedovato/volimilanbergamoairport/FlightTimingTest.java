package danielvedovato.volimilanbergamoairport;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FlightTimingTest {
    @Test
    public void preservesOnTimeAndMissingEstimateConvention() {
        assertTiming("17:00", "17:00", "On time", FlightTiming.Status.ON_TIME);
        assertTiming("17:00", "--:--", "On time", FlightTiming.Status.ON_TIME);
    }

    @Test
    public void preservesDelayedAndEarlyFlights() {
        assertTiming("18:30", "18:40", "+10 minuti", FlightTiming.Status.DELAYED);
        assertTiming("18:30", "18:20", "18:20", FlightTiming.Status.OTHER);
    }

    @Test
    public void handlesMidnightWithoutNegativeDelay() {
        assertTiming("23:55", "00:05", "+10 minuti", FlightTiming.Status.DELAYED);
        assertTiming("00:05", "23:55", "23:55", FlightTiming.Status.OTHER);
        assertTiming("23:55", "23:50", "23:50", FlightTiming.Status.OTHER);
        assertTiming("22:55", "00:15", "+80 minuti", FlightTiming.Status.DELAYED);
        assertTiming("08:00", "22:00", "22:00", FlightTiming.Status.OTHER);
    }

    @Test
    public void malformedTimesDoNotCrashOrInventDelay() {
        assertTiming("17:00", "", "", FlightTiming.Status.OTHER);
        assertTiming("17:00", "25:00", "25:00", FlightTiming.Status.OTHER);
        assertTiming("--:--", "17:00", "17:00", FlightTiming.Status.OTHER);
    }

    @Test
    public void canceledFlightsHaveNoTimingIndicator() {
        for (String estimated : new String[]{"06:05", "06:20", "--:--"}) {
            FlightTiming timing = FlightTiming.from("06:05", estimated, "Cancellato");
            assertEquals("", timing.text);
            assertEquals(FlightTiming.Status.OTHER, timing.status);
        }
        assertEquals(FlightTiming.Status.DELAYED,
                FlightTiming.from("06:05", "06:20", "Partito").status);
    }

    private void assertTiming(String scheduled, String estimated, String text, FlightTiming.Status status) {
        FlightTiming timing = FlightTiming.from(scheduled, estimated);
        assertEquals(text, timing.text);
        assertEquals(status, timing.status);
    }
}
