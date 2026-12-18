package danielvedovato.volimilanbergamoairport;

import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public class FlightsAdapter extends RecyclerView.Adapter<FlightsAdapter.FlightViewHolder> {

    private static final String TAG = "FlightsAdapter";
    private JSONArray flights;

    public FlightsAdapter(JSONArray flights) {
        this.flights = flights;
    }

    @NonNull
    @Override
    public FlightViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.flight_item, parent, false);
        return new FlightViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FlightViewHolder holder, int position) {
        try {
            JSONObject flight = flights.getJSONObject(position);
            holder.bind(flight);
        } catch (JSONException e) {
            Log.e(TAG, "JSONException occurred", e);
        }
    }

    @Override
    public int getItemCount() {
        return flights.length();
    }

    static class FlightViewHolder extends RecyclerView.ViewHolder {
        private TextView txtApt;
        private TextView txtVolo;
        private TextView txtSched;
        private TextView txtStim;
        private TextView txtNote;
        private final int DARK_GREEN = Color.parseColor("#006400");

        FlightViewHolder(View itemView) {
            super(itemView);
            txtApt = itemView.findViewById(R.id.txtApt);
            txtVolo = itemView.findViewById(R.id.txtVolo);
            txtSched = itemView.findViewById(R.id.txtSched);
            txtStim = itemView.findViewById(R.id.txtStim);
            txtNote = itemView.findViewById(R.id.txtNote);
        }

        void bind(JSONObject flight) throws JSONException {
            String apt = beautify(flight.getString("apt"));
            txtApt.setText(apt);

            txtVolo.setText(flight.getString("volo"));
            txtSched.setText(flight.getString("sched"));

            String sched = flight.getString("sched");
            String stim = flight.optString("stim", "");
            String note = flight.getString("note");
            txtNote.setText(note);

            FlightTiming timing = FlightTiming.from(sched, stim, note);
            txtStim.setText(timing.text);
            txtStim.setTextColor(timing.status == FlightTiming.Status.ON_TIME ? DARK_GREEN
                    : timing.status == FlightTiming.Status.DELAYED ? Color.RED : Color.BLACK);
        }

        private String beautify(String apt) {
            if (apt == null || apt.isEmpty()) {
                return apt;
            }
            String[] words = apt.toLowerCase(Locale.ROOT).split("\\s+|-|\\\\");
            StringBuilder beautified = new StringBuilder();

            for (String word : words) {
                if (word.length() > 0) {
                    beautified.append(Character.toUpperCase(word.charAt(0)))
                            .append(word.substring(1))
                            .append(" ");
                }
            }

            return beautified.toString().trim().replaceAll("\\s+", " ").replace(" \\ ", "\\");
        }
    }
}
