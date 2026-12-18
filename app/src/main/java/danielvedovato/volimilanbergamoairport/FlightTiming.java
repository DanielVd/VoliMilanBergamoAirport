package danielvedovato.volimilanbergamoairport;

final class FlightTiming {
    enum Status { ON_TIME, DELAYED, OTHER }

    final String text;
    final Status status;

    private FlightTiming(String text, Status status) {
        this.text = text;
        this.status = status;
    }

    static FlightTiming from(String scheduled, String estimated, String note) {
        if ("Cancellato".equalsIgnoreCase(note)) {
            return new FlightTiming("", Status.OTHER);
        }
        return from(scheduled, estimated);
    }

    static FlightTiming from(String scheduled, String estimated) {
        if ("--:--".equals(estimated)) {
            estimated = scheduled;
        }
        int sched = minutes(scheduled);
        int stim = minutes(estimated);
        if (sched < 0 || stim < 0) {
            return new FlightTiming(estimated == null ? "" : estimated, Status.OTHER);
        }
        if (Math.abs(stim - sched) >= 720
                && !(sched >= 1320 && stim < 120)
                && !(stim >= 1320 && sched < 120)) {
            return new FlightTiming(estimated, Status.OTHER);
        }
        int delta = relativeEstimate(sched, stim) - sched;
        if (delta == 0) {
            return new FlightTiming("On time", Status.ON_TIME);
        }
        if (delta <= 0) {
            return new FlightTiming(estimated, Status.OTHER);
        }
        return delayed(delta);
    }

    static int relativeEstimate(int scheduled, int estimated) {
        int delta = estimated - scheduled;
        if (delta < -720) return estimated + 1440;
        if (delta > 720) return estimated - 1440;
        return estimated;
    }

    private static FlightTiming delayed(int minutes) {
        return new FlightTiming("+" + minutes + " minuti", Status.DELAYED);
    }

    static int minutes(String time) {
        if (time == null || !time.matches("[0-9]{2}:[0-9]{2}")) {
            return -1;
        }
        int hours = Integer.parseInt(time.substring(0, 2));
        int minutes = Integer.parseInt(time.substring(3));
        return hours < 24 && minutes < 60 ? hours * 60 + minutes : -1;
    }
}
