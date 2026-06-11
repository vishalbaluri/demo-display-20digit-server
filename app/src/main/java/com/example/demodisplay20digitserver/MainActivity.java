package com.example.demodisplay20digitserver;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;

import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.RouteInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;

import android.view.View;

import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;


import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import org.jetbrains.annotations.NotNull;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;

import java.util.List;
import java.util.Date;
import java.util.ArrayList;

import java.util.concurrent.TimeUnit;
import java.util.TimeZone;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** @noinspection ALL*/
public class
MainActivity extends AppCompatActivity {

    private Spinner spinnerOptions;
    private String selectedOption = "";
    private final String prefsKey = "ESP32_DATA";

    private EditText editTextTimestamp;
    private List<EditText> editTexts;
    private TextView textViewStatus, textViewSelected;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build();

    private static final String PREFS_NAME = "ESP32Prefs";
    private static final String KEY_ESP32_IP = "esp32_ip";
    private String currentEsp32Ip = "192.168.4.1"; // default ESP32 IP

    private final BroadcastReceiver wifiReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateWifiStatus();
        }
    };

    private final Handler timestampHandler = new Handler(Looper.getMainLooper());
    private final int TIMESTAMP_INTERVAL = 1000; // 1 second
    private Runnable updateTimestampRunnable;

    // URL send feature
    private static final String ESP32_IP = "192.168.4.1";

    private Button buttonSettings;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> Log.e("CRASH", "Unhandled exception", e));
        setContentView(R.layout.activity_main);

        registerReceiver(wifiReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));

        // Buttons & UI
        Button buttonSend = findViewById(R.id.buttonSend);
        Button buttonClear = findViewById(R.id.buttonClear);
        textViewStatus = findViewById(R.id.textViewStatus);
        textViewSelected = findViewById(R.id.textViewSelected);

        // === Settings Button replaces 4 buttons ===
        buttonSettings = findViewById(R.id.buttonSettings);
        buttonSettings.setOnClickListener(v -> showSettingsMenu(v));

        buttonSend.setOnClickListener(v -> sendDataToServer());
        buttonClear.setOnClickListener(v -> clearData());

        // Spinner setup
        spinnerOptions = findViewById(R.id.spinnerOptions);
        String[] options = {"Select one","Bagalkot", "Ballari", "Belagavi", "Bidar", "Chamarajanagar", "Chikkaballapur",
                "Chikkamagaluru","Chitradurga","Dakshina Kannada","Davanagere","Dharwad","Gadag","Hassan","Kalaburagi",
                "Kolar","Kodagu","Koppal","Mandya","Mysuru","Ramanagara","Raichur","Shivamogga","Tumakuru","Udupi",
                "Uttara Kannada","Vijayanagara (carved out of Ballari in 2021)","Yadgir","Bengaluru Urban","Bengaluru Rural"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options);
        spinnerOptions.setAdapter(adapter);
        spinnerOptions.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedOption = parent.getItemAtPosition(position).toString();
                if (!selectedOption.equals("Select one")) {
                    textViewSelected.setText("device_id: " + selectedOption);
                } else {
                    selectedOption = "";
                    textViewSelected.setText("device_id:");
                }
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // EditTexts 1–10
        editTexts = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            @SuppressLint("DiscouragedApi")
            int resId = getResources().getIdentifier("editText" + i, "id", getPackageName());
            EditText e = findViewById(resId);
            if (e != null) editTexts.add(e);
        }

        // Timestamp
        editTextTimestamp = findViewById(R.id.editTextTimestamp);
        updateTimestamp();
        startUpdatingTimestamp();
        editTextTimestamp.setOnClickListener(v -> updateTimestamp());

        // Load saved data
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        currentEsp32Ip = prefs.getString(KEY_ESP32_IP, currentEsp32Ip);
        loadSavedData();
    }

    // === PopupMenu for Settings Button ===
    private void showSettingsMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenu().add("Find Device");
        popupMenu.getMenu().add("Connect WIFI");
        popupMenu.getMenu().add("URL");
        popupMenu.getMenu().add("ESP32 IP");

        popupMenu.setOnMenuItemClickListener(item -> {
            String selected = item.getTitle().toString();
            switch (selected) {
                case "Find Device":
                    startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
                    break;
                case "Connect WIFI":
                    showWifiDialog();
                    break;
                case "URL":
                    showUrlDialog();
                    break;
                case "ESP32 IP":
                    showIpInputDialog();
                    break;
            }
            return true;
        });

        popupMenu.show();
    }

    // === Timestamp ===
    private void startUpdatingTimestamp() {
        updateTimestampRunnable = new Runnable() {
            @Override
            public void run() {
                updateTimestamp();
                timestampHandler.postDelayed(this, TIMESTAMP_INTERVAL);
            }
        };
        timestampHandler.post(updateTimestampRunnable);
    }

    private void stopUpdatingTimestamp() {
        if (updateTimestampRunnable != null) {
            timestampHandler.removeCallbacks(updateTimestampRunnable);
        }
    }

    private void updateTimestamp() {
        @SuppressLint("SimpleDateFormat")
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
        sdf.setTimeZone(TimeZone.getTimeZone("GMT+05:30"));
        String timestamp = sdf.format(new Date());
        editTextTimestamp.setText(timestamp);
    }


    // === Wi-Fi status ===
    private void updateWifiStatus() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) return;
        Network network = cm.getActiveNetwork();
        LinkProperties props = cm.getLinkProperties(network);
        boolean connected = false;
        if (props != null) {
            for (RouteInfo route : props.getRoutes()) {
                if ("192.168.4.1".equals(route.getGateway() != null ? route.getGateway().getHostAddress() : null)) {
                    connected = true;
                    break;
                }
            }
        }
        final boolean status = connected;
        runOnUiThread(() -> textViewStatus.setText(status ? "Status: Connected to Device" : "Status:"));
    }

    // === IP Dialog ===
    private void showIpInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enter New ESP32 IP Address");

        final EditText input = new EditText(this);
        input.setHint("e.g. 192.168.1.60");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        builder.setView(input);

        builder.setPositiveButton("Send", (dialog, which) -> {
            String newIp = input.getText().toString().trim();
            if (!newIp.isEmpty()) {
                sendIpToEsp32(newIp);
            } else {
                Toast.makeText(this, "Please enter a valid IP", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void sendIpToEsp32(String newIp) {
        String url = "http://" + currentEsp32Ip + "/update_ip?new_ip=" + newIp;

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "Failed to connect ESP32", Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String resp = response.body().string().trim();

                runOnUiThread(() -> {
                    if (resp.equalsIgnoreCase("success")) {
                        Toast.makeText(MainActivity.this, "ESP32 IP updated successfully!", Toast.LENGTH_LONG).show();

                        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
                        editor.putString(KEY_ESP32_IP, newIp);
                        editor.apply();

                        currentEsp32Ip = newIp;
                    } else {
                        Toast.makeText(MainActivity.this, "Update failed: " + resp, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    // === Wi-Fi Dialogs ===
    private void showWifiDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Connect to Router");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText ssidInput = new EditText(this);
        ssidInput.setHint("Enter SSID");
        ssidInput.setPadding(20, 20, 20, 20);

        final EditText passInput = new EditText(this);
        passInput.setHint("Enter Password");
        passInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passInput.setPadding(20, 20, 20, 20);

        layout.addView(ssidInput);
        layout.addView(passInput);
        builder.setView(layout);

        builder.setPositiveButton("Next", null);
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String ssid = ssidInput.getText().toString().trim();
            String password = passInput.getText().toString().trim();
            if (ssid.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter both SSID and Password", Toast.LENGTH_SHORT).show();
            } else {
                showConfirmationDialog(ssid, password, dialog);
            }
        });
    }

    private void showConfirmationDialog(String ssid, String password, AlertDialog parentDialog) {
        String message = "Are you sure you want to connect to:\n\nSSID: " + ssid +
                "\nPassword: " + password + "\n\nContinue?";

        new AlertDialog.Builder(this)
                .setTitle("Confirm Connection")
                .setMessage(message)
                .setPositiveButton("Connect", (d, w) -> {
                    parentDialog.dismiss();
                    sendCredentialsToESP32(ssid, password);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendCredentialsToESP32(String ssid, String password) {
        String url = "http://" + ESP32_IP + "/connect?ssid=" + ssid + "&pass=" + password;

        Toast.makeText(this, "Sending credentials to ESP32...", Toast.LENGTH_SHORT).show();

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) {
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        Toast.makeText(MainActivity.this,
                                "✅ Wi-Fi credentials sent successfully!\nConnecting to " + ssid + "...",
                                Toast.LENGTH_LONG).show();
                        new Handler().postDelayed(() -> checkConnectionToNetwork(ssid), 4000);
                    } else {
                        Toast.makeText(MainActivity.this,
                                "ESP32 returned error: " + response.code(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    @SuppressLint("MissingPermission")
    private void checkConnectionToNetwork(String expectedSsid) {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager == null) {
            Toast.makeText(this, "Wi-Fi not supported", Toast.LENGTH_LONG).show();
            return;
        }
        WifiInfo wifiInfo = wifiManager.getConnectionInfo();
        if (wifiInfo != null) {
            String currentSsid = wifiInfo.getSSID();
            if (currentSsid != null && currentSsid.replace("\"", "").equals(expectedSsid)) {
                Toast.makeText(this, "✅ Connected to " + expectedSsid, Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "⚠️ Not connected to " + expectedSsid, Toast.LENGTH_LONG).show();
            }
        }
    }


    // === Send JSON to Firebase ===
    private void sendDataToServer() {
        updateTimestamp();
        String timestamp = editTextTimestamp.getText().toString().trim();
        String deviceId = (selectedOption != null && !selectedOption.isEmpty()) ? selectedOption : "Unknown";

        String[] schemeNames = {"Shakti", "Anna Bhagya", "Gruha Jyoti", "Gruha Luck", "Yuva Nidhi"};
        EditText[] grants = {
                findViewById(R.id.editText1),
                findViewById(R.id.editText3),
                findViewById(R.id.editText5),
                findViewById(R.id.editText7),
                findViewById(R.id.editText9)
        };
        EditText[] beneFields = {
                findViewById(R.id.editText2),
                findViewById(R.id.editText4),
                findViewById(R.id.editText6),
                findViewById(R.id.editText8),
                findViewById(R.id.editText10)
        };

        JSONArray modulesArray = new JSONArray();
        try {
            for (int i = 0; i < schemeNames.length; i++) {
                String grant = grants[i].getText().toString().trim();
                String bene = beneFields[i].getText().toString().trim();

                JSONObject schemeObj = new JSONObject();
                schemeObj.put("scheme", schemeNames[i]);
                schemeObj.put("total_grant", grant);
                schemeObj.put("beneficiaries", bene);
                modulesArray.put(schemeObj);
            }
        } catch (JSONException e) {
            Toast.makeText(this, "Error building JSON: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject mainJson = new JSONObject();
        try {
            mainJson.put("device_id", deviceId);
            mainJson.put("timestamp", timestamp);
            mainJson.put("modules", modulesArray);
        } catch (JSONException e) {
            Toast.makeText(this, "JSON Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        String url = "https://esp32-android-project-default-rtdb.asia-southeast1.firebasedatabase.app/data.json";
        RequestBody body = RequestBody.create(mainJson.toString(), MediaType.parse("application/json"));
        Request request = new Request.Builder().url(url).put(body).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "❌ Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        Toast.makeText(MainActivity.this, "✅ JSON sent successfully!", Toast.LENGTH_SHORT).show();
                        saveData();
                    } else {
                        Toast.makeText(MainActivity.this, "⚠️ Server Error: " + response.code(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // === URL sending ===
    private void showUrlDialog() {
        final EditText input = new EditText(this);
        input.setHint("Enter URL (e.g. https://example.com)");
        input.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        input.setPadding(32, 32, 32, 32);

        new AlertDialog.Builder(this)
                .setTitle("Enter ESP32 URL")
                .setView(input)
                .setPositiveButton("Send", (dialog, which) -> {
                    String enteredUrl = input.getText().toString().trim();
                    if (enteredUrl.isEmpty()) {
                        showMessage("Please enter a URL.");
                    } else {
                        sendUrlToEsp32(enteredUrl);
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void sendUrlToEsp32(String urlValue) {
        JSONObject json = new JSONObject();
        try {
            json.put("url", urlValue);
        } catch (JSONException e) {
            showMessage("JSON Error: " + e.getMessage());
            return;
        }

        RequestBody body = RequestBody.create(
                json.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        String fullUrl = "http://" + ESP32_IP + "/save_url";

        Request request = new Request.Builder()
                .url(fullUrl)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> showMessage("❌ Failed to send URL: " + e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        showMessage("✅ URL sent successfully!");
                    } else {
                        showMessage("❌ ESP32 Error: " + response.message());
                    }
                });
            }
        });
    }

    private void showMessage(String message) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // === Save & Load ===
    private void saveData() {
        SharedPreferences prefs = getSharedPreferences(prefsKey, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        for (int i = 1; i <= 10; i++) {
            @SuppressLint("DiscouragedApi")
            int resId = getResources().getIdentifier("editText" + i, "id", getPackageName());
            EditText editText = findViewById(resId);
            if (editText != null) editor.putString("editText" + i, editText.getText().toString().trim());
        }

        if (selectedOption != null) editor.putString("device_id", selectedOption);
        editor.apply();
        Toast.makeText(this, "Data saved locally!", Toast.LENGTH_SHORT).show();
    }

    private void loadSavedData() {
        SharedPreferences prefs = getSharedPreferences(prefsKey, MODE_PRIVATE);

        for (int i = 1; i <= 10; i++) {
            @SuppressLint("DiscouragedApi")
            int resId = getResources().getIdentifier("editText" + i, "id", getPackageName());
            EditText editText = findViewById(resId);
            if (editText != null) editText.setText(prefs.getString("editText" + i, ""));
        }

        String savedDeviceId = prefs.getString("device_id", "");
        if (!savedDeviceId.isEmpty() && spinnerOptions != null) {
            SpinnerAdapter adapter = spinnerOptions.getAdapter();
            if (adapter instanceof ArrayAdapter) {
                int position = ((ArrayAdapter<String>) adapter).getPosition(savedDeviceId);
                if (position >= 0) spinnerOptions.setSelection(position);
                selectedOption = savedDeviceId;
            }
        }
    }

    private void clearData() {
        for (EditText e : editTexts) e.setText("");
        SharedPreferences prefs = getSharedPreferences(prefsKey, MODE_PRIVATE);
        prefs.edit().clear().apply();
        Toast.makeText(this, "Cleared!", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopUpdatingTimestamp();
        unregisterReceiver(wifiReceiver);
    }
}
