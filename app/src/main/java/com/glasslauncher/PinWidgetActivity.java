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
        request = req;
        AppWidgetProviderInfo info = request.getAppWidgetProviderInfo(this);
        String name = info == null ? null : info.loadLabel(getPackageManager());
        if (name == null || name.isEmpty()) {
            name = Strings.tr(this, "this widget");
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Strings.tr(this, "Add widget"))
                .setMessage(Strings.tr(this, "Add to the home screen:") + " " + name)
                .setPositiveButton(Strings.tr(this, "Add"), (d, w) -> bind())
                .setNegativeButton(Strings.tr(this, "Cancel"), null)
                .setOnDismissListener(d -> {
                    if (pendingId < 0) {
                        finish();             // still waiting for Android's "allow" screen: stay until it answers
                    }
                })
                .show();
    }

    private static final int REQ_BIND = 1;
    private LauncherApps.PinItemRequest request;
    private AppWidgetHost host;
    private int pendingId = -1;

    /** The launcher binds the widget to its own host first, as Android's own launcher does; accept() only tells the app the id. */
    private void bind() {
        AppWidgetProviderInfo info = request.getAppWidgetProviderInfo(this);
        if (info == null || !request.isValid()) {
            fail("pin: the request had no widget in it", null);
            return;
        }
        host = new AppWidgetHost(this, HomeActivity.HOST_ID);
        int id = host.allocateAppWidgetId();
        boolean bound;
        try {
            bound = AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(id, info.getProfile(), info.provider, null);
        } catch (RuntimeException e) {
            host.deleteAppWidgetId(id);
            fail("pin: binding failed", e);
            return;
        }
        if (bound) {
            accept(id);
            return;
        }
        pendingId = id;                       // ask Android for permission to bind, then accept
        Intent i = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.getProfile());
        try {
            startActivityForResult(i, REQ_BIND);
        } catch (RuntimeException e) {
            pendingId = -1;
            host.deleteAppWidgetId(id);
            fail("pin: could not ask Android to allow the widget", e);
        }
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_BIND) {
            return;
        }
        int id = pendingId;
        pendingId = -1;
        if (id < 0) {
            finish();
            return;
        }
        if (result != RESULT_OK) {
            if (host != null) {
                host.deleteAppWidgetId(id);
            }
            DebugLog.add(this, "pin: binding was not allowed", null);
            finish();
            return;
        }
        accept(id);
        finish();
    }

    private void accept(int id) {
        Bundle extras = new Bundle();
        extras.putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        boolean ok;
        try {
            ok = request.isValid() && request.accept(extras);
        } catch (RuntimeException e) {
            ok = false;
        }
        if (!ok) {
            host.deleteAppWidgetId(id);
            fail("pin: Android refused the request", null);
            return;
        }
        DebugLog.add(this, "pin: bound and accepted, widget " + id, null);
        LPrefs.get(this).edit().putInt(K_PENDING, id).commit();
        startActivity(new Intent(this, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    private void fail(String what, Throwable t) {
        DebugLog.add(this, what, t);
        android.widget.Toast.makeText(this, Strings.tr(this, "Android would not allow that widget."),
                android.widget.Toast.LENGTH_SHORT).show();
    }
}
