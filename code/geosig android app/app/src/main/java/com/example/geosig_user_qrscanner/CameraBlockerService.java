package com.example.geosig_user_qrscanner;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;


public class CameraBlockerService extends AccessibilityService {

    private static final String TAG = "CameraBlockerService";

    private static final Set<String> BLOCKED_PACKAGES = new HashSet<>(Arrays.asList(
            "com.android.camera2",
            "com.gamma.scan"
            //was going to add a huge list but it's redundant, if it had users i'd maintain a firewall list!
    ));

    // camera blocking is enabled.
    private boolean isEnabled = false;
    // inside the geofence.
    private boolean isInsideGeofence = false;


    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

        if (!isEnabled) {
            Log.d(TAG, "CameraBlocker disabled; ignoring events.");
            return;
        }


        if (event == null || event.getPackageName() == null) {
            return;
        }

        String packageName = event.getPackageName().toString();
        // Only block camera packages when inside the geofence.
        if (isInsideGeofence && isBlockPkg(packageName)) {
            gotoApp(this);
            Log.d(TAG, "Camera disabled for: " + packageName);
        }
    }


    @Override
    public void onInterrupt() {
        Log.w(TAG, "Accessibility Service Interrupted");
    }


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (intent.hasExtra("isInsideGeofence")) {
                isInsideGeofence = intent.getBooleanExtra("isInsideGeofence", false);
            }
            if (intent.hasExtra("isEnabled")) {
                isEnabled = intent.getBooleanExtra("isEnabled", false);
            }
        }
        return START_STICKY;
    }


    private boolean isBlockPkg(String packageName) {
        return BLOCKED_PACKAGES.contains(packageName);
    }

    private void gotoApp(Context context) {
        Intent launchIntent = context.getPackageManager()
                .getLaunchIntentForPackage("com.example.geosig_user_qrscanner");
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launchIntent);
        }
    }
}
