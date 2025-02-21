package com.example.geosig_user_qrscanner;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;


/**MainActivity*/
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";


    /**Requesting and managing permissions (accessibility, location, camera)*/
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    /**Toggling app block feature*/
    private ImageButton toggleServiceButton;

    /**launching the qr scanner*/
    private boolean isServiceEnabled = false;

    /**checking user bounds against register ec2 bounds (API)*/
    private boolean isInsideGeofence = false;


    /**illustrating the rectangle zones on the web view*/

    private WebView mapWebView;

    /**location monitoring*/
    private BroadcastReceiver locationUpdateReceiver;

    /**
     launch
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        locationDetectReg();

        initUI();
        loadserviceState();
        toggleColour();
        reqAccSet();
        reqPerm();

        // Start the LocationService as a foreground service to avoid it getting limited by the system
        ContextCompat.startForegroundService(this, new Intent(this, LocationService.class));
        startCBS();

    }

    //location monitoring, when locationservice updates, broadcastreciever refresheshes the users location on the map
    private void locationDetectReg() {
        locationUpdateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                double lat = intent.getDoubleExtra("latitude", 0);
                double lng = intent.getDoubleExtra("longitude", 0);
                mapMonitor(lat, lng);
            }
        };
        LocalBroadcastManager.getInstance(this)
                .registerReceiver(locationUpdateReceiver, new IntentFilter("LOCATION_UPDATE"));
    }

   //webview and buttons initialised!
    private void initUI() {
        // camera/ alt-scanner blocker
        toggleServiceButton = findViewById(R.id.toggleServiceButton);
        toggleServiceButton.setOnClickListener(v -> togBlock());

        // gold qr scan button
        ImageButton scanBtn = findViewById(R.id.scanner);
        scanBtn.setOnClickListener(v -> startScanner());

        // Map WebView
        mapWebView = findViewById(R.id.mapWebView);
        buildwebview();
    }

    //prevents user choice settings from being reverted when toggling camerablocker
    private void loadserviceState() {
        SharedPreferences prefs = getPreferences(Context.MODE_PRIVATE);
        isServiceEnabled = prefs.getBoolean("serviceEnabled", false);
    }

   //reflects accessibility preferences on the camerablocker button, ie: if off then red else green
    private void toggleColour() {
        toggleServiceButton.setImageResource(isServiceEnabled ? R.drawable.img3 : R.drawable.img4);
    }

    //redirect user to accessibility settings upon launch if they are off
    private void reqAccSet() {
        if (!accessibilityStatus(this, CameraBlockerService.class)) {
            new AlertDialog.Builder(this)
                    .setTitle("remove restrictions")
                    .setMessage("Geosig wants to keep you safe!, please enable the CameraBlocker! " +
                            "Service in Accessibility settings.")
                    .setPositiveButton("Enable", (dialog, which) ->
                            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }

    //makes sure that the user is being asked for location and internet permissions, cache error!
    private void reqPerm() {
        List<String> permissions = new ArrayList<>(Arrays.asList(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.INTERNET
        ));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
        }
        ActivityCompat.requestPermissions(
                this,
                permissions.toArray(new String[0]),
                LOCATION_PERMISSION_REQUEST_CODE
        );
    }

    //starts camerablocker service if given permission
    private void startCBS() {
        if (accessibilityStatus(this, CameraBlockerService.class)) {
            Intent serviceIntent = new Intent(this, CameraBlockerService.class);
            startService(serviceIntent);
        }
    }



    //map relative location in comparison to user location
    private void mapMonitor(double lat, double lng) {
        if (lat == 0 || lng == 0) return;
        String js = String.format(Locale.US,
                "if(window.updateMapView) { updateMapView(%f, %f); }",
                lat, lng
        );
        mapWebView.evaluateJavascript(js, null);
    }

    private void buildwebview() {
        WebSettings webSettings = mapWebView.getSettings();
        webSettings.setJavaScriptEnabled(true);

        mapWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                if (LocationService.prevLatitude != 0.0 && LocationService.prevLongitude != 0.0) {
                    mapMonitor(LocationService.prevLatitude, LocationService.prevLongitude);
                }
                getArea();
            }
        });
        mapWebView.loadUrl("file:///android_asset/map.html");
    }

//gets my registered zones to display on the mapview
    private void getArea() {
        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient();
                Request request = new Request.Builder()
                        .url("https://geosig.xyz/api/urls/get-areas")
                        .build();

                Response response = client.newCall(request).execute();
                if (response.isSuccessful() && response.body() != null) {
                    JSONObject json = new JSONObject(response.body().string());
                    JSONArray areas = json.getJSONArray("areas");
                    sendareadataToWebview(parseArea(areas));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error fetching areas", e);
            }
        }).start();
    }


    private List<Area> parseArea(JSONArray areasArray) throws JSONException {
        List<Area> areas = new ArrayList<>();
        for (int i = 0; i < areasArray.length(); i++) {
            JSONObject area = areasArray.getJSONObject(i);
            areas.add(new Area(
                    area.getString("title"),
                    area.getDouble("south"),
                    area.getDouble("west"),
                    area.getDouble("north"),
                    area.getDouble("east")
            ));
        }
        return areas;
    }


    private void sendareadataToWebview(List<Area> areas) {
        try {
            JSONArray jsonArray = new JSONArray();
            for (Area area : areas) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("title", area.title);
                jsonObject.put("south", area.south);
                jsonObject.put("west", area.west);
                jsonObject.put("north", area.north);
                jsonObject.put("east", area.east);
                jsonArray.put(jsonObject);
            }
            final String json = jsonArray.toString();
            mapWebView.post(() -> mapWebView.evaluateJavascript("loadData('" + json + "')", null));
        } catch (Exception e) {
            Log.e(TAG, "Error sending area data to WebView", e);
        }
    }


    private void togBlock() {
        isServiceEnabled = !isServiceEnabled;
        pstBlock(isServiceEnabled);
        toggleColour();
        updateBlock(isServiceEnabled);
    }


    private void updateBlock(boolean enabled) {
        Intent intent = new Intent(this, CameraBlockerService.class)
                .putExtra("isEnabled", enabled);
        startService(intent);
    }

    private void pstBlock(boolean enabled) {
        SharedPreferences prefs = getPreferences(Context.MODE_PRIVATE);
        prefs.edit().putBoolean("serviceEnabled", enabled).apply();
    }


    private boolean accessibilityStatus(Context context,
                              Class<? extends AccessibilityService> service) {
        String serviceId = context.getPackageName() + "/" + service.getName();
        String enabledServices = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        return (enabledServices != null
                && enabledServices.toLowerCase().contains(serviceId.toLowerCase()));
    }


    private void startScanner() {
        new IntentIntegrator(this)
                .setOrientationLocked(true)
                .setPrompt("Scan a QR Code")
                .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
                .initiateScan();
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            verUrl(result.getContents());
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }



    private void verUrl(String url) {
        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .connectTimeout(10, TimeUnit.SECONDS)
                        .readTimeout(10, TimeUnit.SECONDS)
                        .build();

                String apiUrl = "https://geosig.xyz/api/urls/check-url?url=" + Uri.encode(url)
                        + "&latitude=" + LocationService.prevLatitude
                        + "&longitude=" + LocationService.prevLongitude;

                Request request = new Request.Builder().url(apiUrl).build();
                Response response = client.newCall(request).execute();

                if (response.isSuccessful() && response.body() != null) {
                    JSONObject jsonResponse = new JSONObject(response.body().string());
                    boolean exists = jsonResponse.optBoolean("exists", false);
                    boolean withinBounds = jsonResponse.optBoolean("withinBounds", false);

                    runOnUiThread(() -> handleUrl(url, exists, withinBounds));
                }
            } catch (IOException | JSONException e) {
                Log.e(TAG, "Error database", e);
            }
        }).start();
    }

    private void handleUrl(String url, boolean exists, boolean withinBounds) {
        if (exists && withinBounds) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } else {
            String message = !exists ? "URL isn't exist" : "Outside zones";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }


    private final BroadcastReceiver geofenceReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("GEOFENCE_STATUS_UPDATE".equals(intent.getAction())) {
                isInsideGeofence = intent.getBooleanExtra("status", false);
                updateCBS();
            }
        }
    };


    private void updateCBS() {
        Intent serviceIntent = new Intent(this, CameraBlockerService.class)
                .putExtra("isInsideGeofence", isInsideGeofence);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(geofenceReceiver);
        LocalBroadcastManager.getInstance(this).unregisterReceiver(locationUpdateReceiver);
    }


    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startService(new Intent(this, LocationService.class));
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Permission Required")
                        .setMessage("enable Location permission ")
                        .setPositiveButton("Retry", (dialog, which) -> reqPerm())
                        .setNegativeButton("Exit", (dialog, which) -> finish())
                        .show();
            }
        }
    }

    static class Area {
        String title;
        double south, west, north, east;

        Area(String title, double south, double west, double north, double east) {
            this.title = title;
            this.south = south;
            this.west = west;
            this.north = north;
            this.east = east;
        }
    }
}
