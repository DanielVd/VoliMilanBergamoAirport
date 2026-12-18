package danielvedovato.volimilanbergamoairport;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONException;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final String API_URL = "https://www.danielvedovato.it/api/bgyAPI.php";
    private static final OkHttpClient CLIENT = new OkHttpClient();

    private RecyclerView recyclerView;
    private TextView txtLastUpdate;
    private Button btnPartenze;
    private Button btnArrivi;
    private View indicatorPartenze;
    private View indicatorArrivi;
    private ProgressBar progressBar;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String currentType = "partenze";
    private FlightSnapshot snapshot;
    private Call inFlight;
    private boolean active;
    private final Runnable periodicRefresh = new Runnable() {
        @Override
        public void run() {
            if (!active) return;
            refreshFlights();
            handler.postDelayed(this, FlightSnapshot.REFRESH_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        SystemBarInsets.apply(getWindow(), findViewById(android.R.id.content));

        if (savedInstanceState != null) {
            currentType = savedInstanceState.getString("direction", "partenze");
        }
        recyclerView = findViewById(R.id.recyclerView);
        txtLastUpdate = findViewById(R.id.txtLastUpdate);
        btnPartenze = findViewById(R.id.btnPartenze);
        btnArrivi = findViewById(R.id.btnArrivi);
        indicatorPartenze = findViewById(R.id.indicatorPartenze);
        indicatorArrivi = findViewById(R.id.indicatorArrivi);
        progressBar = findViewById(R.id.progressBar);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnPartenze.setOnClickListener(v -> selectDirection("partenze"));
        btnArrivi.setOnClickListener(v -> selectDirection("arrivi"));
        findViewById(R.id.refreshIcon).setOnClickListener(v -> refreshFlights());
        findViewById(R.id.infoIcon).setOnClickListener(v ->
                startActivity(new Intent(this, InfoActivity.class)));
        updateIndicators();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("direction", currentType);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        active = true;
        handler.removeCallbacks(periodicRefresh);
        if (snapshot == null || !snapshot.isFresh(SystemClock.elapsedRealtime())) {
            refreshFlights();
        } else {
            renderSnapshot();
        }
        handler.postDelayed(periodicRefresh, FlightSnapshot.REFRESH_INTERVAL_MS);
    }

    @Override
    protected void onPause() {
        active = false;
        handler.removeCallbacks(periodicRefresh);
        Call call = inFlight;
        inFlight = null;
        if (call != null) {
            call.cancel();
            progressBar.setVisibility(View.GONE);
            if (snapshot != null) showTimestamp();
        }
        super.onPause();
    }

    private void updateIndicators() {
        boolean departures = "partenze".equals(currentType);
        indicatorPartenze.setVisibility(departures ? View.VISIBLE : View.GONE);
        indicatorArrivi.setVisibility(departures ? View.GONE : View.VISIBLE);
    }

    private void selectDirection(String direction) {
        if (!direction.equals(currentType)) {
            currentType = direction;
            updateIndicators();
            if (snapshot != null) {
                renderSnapshot();
            }
            recyclerView.scrollToPosition(0);
        }
        if (snapshot == null || !snapshot.isFresh(SystemClock.elapsedRealtime())) {
            refreshFlights();
        }
    }

    private void refreshFlights() {
        if (!active || inFlight != null) return;

        txtLastUpdate.setText("Aggiornamento dati...");
        progressBar.setVisibility(snapshot == null ? View.VISIBLE : View.GONE);
        Request request = new Request.Builder()
                .url(API_URL)
                .header("User-Agent", "Voli Milan Bergamo Airport - " + getAppVersion())
                .build();

        Call call = CLIENT.newCall(request);
        inFlight = call;
        call.enqueue(new Callback() {
            @Override
            public void onFailure(Call failedCall, IOException exception) {
                if (!failedCall.isCanceled()) {
                    completeFailure(failedCall, "Errore di rete");
                }
            }

            @Override
            public void onResponse(Call responseCall, Response response) {
                try (Response closedResponse = response) {
                    if (!closedResponse.isSuccessful() || closedResponse.body() == null) {
                        completeFailure(responseCall, "Errore di rete");
                        return;
                    }
                    FlightSnapshot result = FlightSnapshot.parse(
                            closedResponse.body().string(), SystemClock.elapsedRealtime());
                    runOnUiThread(() -> {
                        if (!active || inFlight != responseCall) return;
                        inFlight = null;
                        snapshot = result;
                        progressBar.setVisibility(View.GONE);
                        renderSnapshot();
                    });
                } catch (JSONException exception) {
                    completeFailure(responseCall, "Errore di parsing dei dati");
                } catch (IOException exception) {
                    if (!responseCall.isCanceled()) {
                        completeFailure(responseCall, "Errore di rete");
                    }
                }
            }
        });
    }

    private void completeFailure(Call call, String message) {
        runOnUiThread(() -> {
            if (!active || inFlight != call) return;
            inFlight = null;
            progressBar.setVisibility(View.GONE);
            txtLastUpdate.setText(message);
            Log.w(TAG, message);
        });
    }

    private void renderSnapshot() {
        recyclerView.setAdapter(new FlightsAdapter(FlightFilter.visible(snapshot.flights(currentType), java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome")))));
        if (inFlight == null) {
            showTimestamp();
        }
    }

    private void showTimestamp() {
        txtLastUpdate.setText("Aggiornato: " + snapshot.updateTime(currentType));
    }

    private String getAppVersion() {
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            return packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException exception) {
            Log.e(TAG, "Failed to get app version", exception);
            return "Unknown";
        }
    }
}
