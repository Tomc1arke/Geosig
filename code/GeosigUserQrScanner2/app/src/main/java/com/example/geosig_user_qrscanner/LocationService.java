package com.example.geosig_user_qrscanner;

import android.Manifest;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class LocationService extends Service {

    public static double prevLatitude = 0.0;
    public static double prevLongitude = 0.0;

    private static final String TAG = "LocationService";

    private LocationManager locationManager;

    private boolean lastGeofenceStatus = false;

    @Override
    public void onCreate() {
        super.onCreate();
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        // Check for fine location permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return;
        }

        //updates every 15 seconds or 50m.
        locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                15000,
                50,
                locationListener
        );
    }


    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            prevLatitude = location.getLatitude();
            prevLongitude = location.getLongitude();

            brdLoc(location);
            Log.d(TAG, String.format("Location updated: %.4f, %.4f", prevLatitude, prevLongitude));
            doToast("Location Updated: " + prevLatitude + ", " + prevLongitude);

            chkFence(prevLatitude, prevLongitude);
        }

    };


    private void brdLoc(Location location) {
        Intent intent = new Intent("LOCATION_UPDATE");
        intent.putExtra("latitude", location.getLatitude());
        intent.putExtra("longitude", location.getLongitude());
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }


    private void chkFence(double latitude, double longitude) {
        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient();
                String url = "https://geosig.xyz/api/urls/check-location?lat="
                        + String.format("%.4f", latitude)
                        + "&lng=" + String.format("%.4f", longitude);

                Log.d(TAG, "Checking location: " + url);

                Request request = new Request.Builder().url(url).build();
                Response response = client.newCall(request).execute();

                if (response.isSuccessful() && response.body() != null) {
                    String responseString = response.body().string();
                    JSONObject jsonResponse = new JSONObject(responseString);
                    boolean isInside = jsonResponse.optBoolean("valid", false);

                    // If status changed from outside->inside or inside->outside, update.
                    if (isInside != lastGeofenceStatus) {
                        lastGeofenceStatus = isInside;
                        callBlock(isInside);
                    }

                    String debugMessage = isInside
                            ? "Inside zone"
                            : "Outside zone";
                    Log.d(TAG, debugMessage);
                    doToast(debugMessage);
                }
            } catch (IOException | JSONException e) {
                Log.e(TAG, " user coords check error ", e);
            }
        }).start();
    }


    private void callBlock(boolean isInsideGeofence) {
        Intent intent = new Intent(this, CameraBlockerService.class);
        intent.putExtra("inside", isInsideGeofence);
        startService(intent);
    }


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }


    @Override
    public void onDestroy() {
        super.onDestroy();
        if (locationManager != null
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            locationManager.removeUpdates(locationListener);
        }
    }


    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }


    private void doToast(final String message) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(getApplicationContext(), message, Toast.LENGTH_LONG).show()
        );
    }
}
