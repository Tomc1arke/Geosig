package com.example.geosig_user_qrscanner;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;


public class LinkScannerService extends AccessibilityService {

    private static final String TAG = "LinkScannerService";
    private static final String ALLOWED_APP_PACKAGE = "com.example.geosig_user_qrscanner";


    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        Log.d(TAG, "LinkScannerService Connected");

        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.notificationTimeout = 200;
        info.flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        setServiceInfo(info);
    }


    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

        if (event == null || event.getPackageName() == null) {
            return;
        }

        String packageName = event.getPackageName().toString();

        if (!packageName.equals(ALLOWED_APP_PACKAGE)) {
            Log.d(TAG, "Blocking external QR scanning from: " + packageName);
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
    }


    @Override
    public void onInterrupt() {
        Log.w(TAG, "LinkScannerService Interrupted");
    }
}
