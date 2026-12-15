package com.glasslauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.os.Build;
import android.os.Bundle;

/**
 * Answers an app that asks the home screen to add one of its widgets (AppWidgetManager.requestPinAppWidget), as the
 * Claude app and many others do after their own "choose a widget" screen. Android sends that request only to the
 * default home app, so without this activity nothing is ever added. It asks once, binds the widget to the launcher's
 * own widget host and hands the new id to HomeActivity, which puts it on the current page.
 */
public class PinWidgetActivity extends Activity {
    /** The widget id that HomeActivity places the next time it comes to the front. */
    static final String K_PENDING = "pin_pending_widget";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT < 26) {
            finish();
            return;
        }
        LauncherApps.PinItemRequest req;
        try {
            LauncherApps la = getSystemService(LauncherApps.class);
            req = la == null ? null : la.getPinItemRequest(getIntent());
        } catch (RuntimeException e) {
            req = null;
        }
        if (req == null || !req.isValid() || req.getRequestType() != LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET) {
            finish();
            return;
        }
        final LauncherApps.PinItemRequest request = req;
        AppWidgetProviderInfo info = request.getAppWidgetProviderInfo(this);
        String name = info == null ? null : info.loadLabel(getPackageManager());
        if (name == null || name.isEmpty()) {
            name = Strings.tr(this, "this widget");
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Strings.tr(this, "Add widget"))
                .setMessage(Strings.tr(this, "Add to the home screen:") + " " + name)
                .setPositiveButton(Strings.tr(this, "Add"), (d, w) -> accept(request))
                .setNegativeButton(Strings.tr(this, "Cancel"), null)
                .setOnDismissListener(d -> finish())
                .show();
    }

    private void accept(LauncherApps.PinItemRequest request) {
        AppWidgetHost host = new AppWidgetHost(this, HomeActivity.HOST_ID);
        int id = host.allocateAppWidgetId();
        Bundle extras = new Bundle();
        extras.putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        boolean ok;
        try {
            ok = request.isValid() && request.accept(extras);
        } catch (RuntimeException e) {
            ok = false;
        }
        if (!ok) {
            DebugLog.add(this, "pin: Android refused the request", null);
            host.deleteAppWidgetId(id);
            android.widget.Toast.makeText(this, Strings.tr(this, "Android would not allow that widget."),
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        DebugLog.add(this, "pin: accepted, widget " + id, null);
        LPrefs.get(this).edit().putInt(K_PENDING, id).commit();
        startActivity(new Intent(this, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
}
