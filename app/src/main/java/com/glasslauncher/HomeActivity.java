package com.glasslauncher;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** The home screen: swipeable pages of icons and widgets, a dock, and an app drawer. */
public class HomeActivity extends Activity {
    private static final int REQ_BIND = 41;
    private static final int REQ_CONFIGURE = 42;
    private static final int REQ_RECONFIGURE = 43;
    private static final int REQ_FIRST_IMPORT = 51;
    private static final int REQ_FIRST_NOVA = 52;
    private static final int REQ_ICON_PIC = 61;
    private AppInfo pendingIconApp;
    private android.app.Dialog firstRun;
    private ResizeOverlay resizer;
    private Item resizing;
    static final int HOST_ID = 2026;

    /** What is being dragged right now. */
    private static final class Drag {
        Item item;
        boolean isNew;
        ImageView ghost;
        boolean cancelSent;
        boolean fromDrawer;
        boolean drawerClosed;
        float startX;
        float startY;
        int hoverDir;
        long hoverSince;
    }

    private LPrefs.Look look;
    private List<Item> items = new ArrayList<>();
    private List<AppInfo> apps = new ArrayList<>();

    private FrameLayout root;
    private Workspace ws;
    private DotsView dots;
    private FavHandle favHandle;
    private FavTray favTray;
    private FavArc favArc;
    private FavPanel favPanel;
    private BatteryRing ring;
    private android.view.DisplayCutout cutout;
    private FrameLayout dockPanel;
    private Workspace dockWs;
    private DotsView dockDots;
    private int dockPage;
    private Drawer drawer;
    private LinearLayout editBar;
    private TextView minusBtn;
    private TextView plusBtn;
    private TextView editLabel;
    private boolean editMode;
    private boolean twoFingerDone;
    private float pinchStart;
    private float twoStartY;
    private LauncherWidgetHostView holdView;
    private float holdX;
    private float holdY;
    private boolean holdFired;
    private boolean holdCancelSent;
    private final Runnable holdFire = () -> {
        LauncherWidgetHostView v = holdView;
        holdView = null;
        if (v != null && v.isAttachedToWindow() && this.drag == null && !this.drawerOpen && !this.editMode && this.resizing == null) {
            holdFired = true;
            holdCancelSent = false;
            pickUpWidget(v);
        }
    };
    private float twoStartAngle;
    private boolean stopped;
    private boolean dockOff;
    private boolean barHidden;
    private LinearLayout dropBar;
    private TextView dropRemove;
    private TextView dropInfo;
    private TextView dropUninstall;

    private AppWidgetHost host;
    private AppWidgetManager widgetMgr;
    private int pendingWidgetId = -1;
    /** The marker a chosen widget is about to take the place of. */
    private Item replacing;

    private int topInset;
    private int bottomInset;
    private float density;
    private boolean drawerOpen;
    private float rawX;
    private float rawY;
    private Drag drag;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int lastRev = -1;
    private final java.util.Map<Integer, AppWidgetHostView> widgetViews = new java.util.HashMap<>();
    private int widgetRev = -1;
    private View dimView;
    private PageWall pageWall;                 // a different picture behind each page (Settings > Wallpaper Settings)
    private int parallaxPct;
    private boolean offsetsTouched;
    private boolean lastDark;
    private int lastProfile = -1;
    private View nightView;                    // Night Mode: a dim layer over everything
    private TextView profileNote;              // "Work mode is on"
    private android.app.WallpaperManager.OnColorsChangedListener wallListener;

    /** Switches between light and dark glass at the scheduled times. */
    private final Runnable darkTick = new Runnable() {
        @Override
        public void run() {
            if (look != null && (Skin.dark(HomeActivity.this) != lastDark || Profiles.active(HomeActivity.this) != lastProfile)) {
                LPrefs.bump(HomeActivity.this);
                rebuild();
            }
            scheduleDarkTick();
        }
    };

    private void scheduleDarkTick() {
        handler.removeCallbacks(darkTick);
        long ms = Skin.millisToSwitch(this);
        long pm = Profiles.millisToSwitch(this);            // the profile schedules can switch things too
        if (pm > 0 && (ms == 0 || pm < ms)) {
            ms = pm;
        }
        if (ms > 0 && !stopped) {
            handler.postDelayed(darkTick, ms);
        }
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (look != null && Skin.dark(this) != lastDark) {      // "follow the system" dark mode
            LPrefs.bump(this);
            rebuild();
        }
    }
    private int restorePage = 0;

    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            // updates arrive in bursts (one per app); wait for the burst to end, then reload once
            handler.removeCallbacks(packagesChanged);
            handler.postDelayed(packagesChanged, 600);
        }
    };

    /** Reads the app list on a background thread, then redraws once on the main thread. */
    private final Runnable packagesChanged = () -> {
        final Context app = getApplicationContext();
        Catalog.invalidate();
        Icons.forgetStamps();
        new Thread(() -> {
            final List<AppInfo> fresh = Catalog.load(app);
            handler.post(() -> {
                if (isDestroyed() || isFinishing()) {
                    return;
                }
                applyApps(fresh);
                purgeMissing();
                rebuild();
            });
        }, "apps-load").start();
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        density = getResources().getDisplayMetrics().density;
        widgetMgr = AppWidgetManager.getInstance(this);
        host = new AppWidgetHost(this, HOST_ID) {
            @Override
            protected AppWidgetHostView onCreateView(Context c, int appWidgetId, AppWidgetProviderInfo info) {
                return new LauncherWidgetHostView(c);
            }
        };

        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }

        root = new FrameLayout(this);
        setContentView(root);
        pageWall = new PageWall(this);
        root.addView(pageWall, new FrameLayout.LayoutParams(-1, -1));
        dimView = new View(this);                  // darkens the wallpaper behind the icons (Settings > Home screen)
        dimView.setVisibility(View.GONE);
        root.addView(dimView, new FrameLayout.LayoutParams(-1, -1));

        ws = new Workspace(this);
        ws.setListener(new Workspace.Listener() {
            @Override
            public void onSwipeUp() {
                perform(GestureMap.get(HomeActivity.this, "swipe_up"));
            }

            @Override
            public void onSwipeDown() {
                perform(GestureMap.get(HomeActivity.this, "swipe_down"));
            }

            @Override
            public void onDoubleTap() {
                perform(GestureMap.get(HomeActivity.this, "double_tap"));
            }

            @Override
            public void onLongPressEmpty() {
                enterEditMode();
            }

            @Override
            public void onEditTap() {
                exitEditMode();
            }

            @Override
            public void onSwipeLeft() {
                perform(GestureMap.get(HomeActivity.this, "swipe_left"));
            }

            @Override
            public void onSwipeRight() {
                perform(GestureMap.get(HomeActivity.this, "swipe_right"));
            }

            @Override
            public void onDoubleTapSwipeUp() {
                perform(GestureMap.get(HomeActivity.this, "dt_up"));
            }

            @Override
            public void onDoubleTapSwipeDown() {
                perform(GestureMap.get(HomeActivity.this, "dt_down"));
            }

            @Override
            public void onIconSwipeUp(View icon) {
                Object tag = icon.getTag();
                if (!(tag instanceof Item)) {
                    return;
                }
                Item it = (Item) tag;
                icon.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                if (it.isFolder()) {
                    showFolder(it);
                } else if (it.pkg != null && it.cls != null) {
                    showAppMenu(new AppInfo(Catalog.labelOf(HomeActivity.this, it.pkg, it.cls),
                            new ComponentName(it.pkg, it.cls)));
                }
            }

            @Override
            public void onScrolled() {
                updateDots();
                pageWall.invalidate();
                updateWallpaperOffset();
                if (editMode) {
                    updateEditLabel();
                }
            }
        });
        root.addView(ws, new FrameLayout.LayoutParams(-1, -1));
        pageWall.attach(ws);

        dots = new DotsView(this);
        root.addView(dots, new FrameLayout.LayoutParams(-1, Math.round(16 * density), Gravity.BOTTOM));

        dockPanel = new FrameLayout(this);
        root.addView(dockPanel, new FrameLayout.LayoutParams(-1, Math.round(100 * density), Gravity.BOTTOM));

        // the chevron above the dock: hold it to open the favourites tray
        favHandle = new FavHandle(this);
        favHandle.setListener(this::openFavs);
        favHandle.setSwipeUpListener(() -> perform(GestureMap.get(HomeActivity.this, "swipe_up")));
        root.addView(favHandle, new FrameLayout.LayoutParams(Math.round(52 * density), Math.round(36 * density),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));

        dropBar = new LinearLayout(this);
        dropBar.setOrientation(LinearLayout.HORIZONTAL);
        dropBar.setVisibility(View.GONE);
        dropRemove = dropTarget("Remove");
        dropInfo = dropTarget("App info");
        dropUninstall = dropTarget("Uninstall");
        root.addView(dropBar, new FrameLayout.LayoutParams(-1, Math.round(64 * density), Gravity.TOP));

        // the page tray: slides up from the bottom when you hold an empty spot on the home screen
        editBar = new LinearLayout(this);
        editBar.setOrientation(LinearLayout.VERTICAL);
        editBar.setVisibility(View.GONE);
        editBar.setClickable(true);        // touches on the tray stay on the tray
        editBar.setClipChildren(false);
        editBar.setClipToPadding(false);
        editBar.setBackground(new GlassDrawable(0xFF0A0C11, 94, 30 * density, true, density));
        View grab = new View(this);
        android.graphics.drawable.GradientDrawable grabBg = new android.graphics.drawable.GradientDrawable();
        grabBg.setCornerRadius(4 * density);
        grabBg.setColor(0x66FFFFFF);
        grab.setBackground(grabBg);
        LinearLayout.LayoutParams grabLp = new LinearLayout.LayoutParams(Math.round(40 * density), Math.round(4 * density));
        grabLp.gravity = Gravity.CENTER_HORIZONTAL;
        grabLp.bottomMargin = Math.round(14 * density);
        editBar.addView(grab, grabLp);
        LinearLayout pm = new LinearLayout(this);
        pm.setGravity(Gravity.CENTER_VERTICAL);
        pm.setClipChildren(false);
        pm.setClipToPadding(false);
        pm.setPadding(0, 0, 0, Math.round(14 * density));
        minusBtn = raisedButton("\u2212", v -> confirmRemovePage());
        pm.addView(minusBtn, new LinearLayout.LayoutParams(Math.round(72 * density), Math.round(56 * density)));
        editLabel = new TextView(this);
        editLabel.setTextColor(0xFFFFFFFF);
        editLabel.setTextSize(16);
        editLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        editLabel.setGravity(Gravity.CENTER);
        pm.addView(editLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        plusBtn = raisedButton("+", v -> addPage());
        pm.addView(plusBtn, new LinearLayout.LayoutParams(Math.round(72 * density), Math.round(56 * density)));
        editBar.addView(pm, new LinearLayout.LayoutParams(-1, -2));
        editBar.addView(trayRow("\u25A6", "Widgets", "Add a widget to the home screen", v -> {
            exitEditMode();
            WidgetPicker.show(this, info -> {
                replacing = null;
                addWidget(info);
            });
        }));
        editBar.addView(trayRow("\uD83D\uDDBC", "Wallpaper", "Change the wallpaper", v -> {
            exitEditMode();
            WallpaperPicker.show(this);
        }));
        editBar.addView(trayRow("\u2699", "Settings", "Pinnacle Launcher settings", v -> {
            exitEditMode();
            startActivity(new Intent(this, SettingsActivity.class));
        }));
        root.addView(editBar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        drawer = new Drawer(this, new Drawer.Listener() {
            @Override
            public void onLaunch(AppInfo app, View v) {
                launch(app.cn, v);
            }

            @Override
            public void onPickUp(AppInfo app, Bitmap icon) {
                Item it = new Item();
                it.pkg = app.cn.getPackageName();
                it.cls = app.cn.getClassName();
                try {
                    startDrag(it, true, icon, true);
                } catch (RuntimeException e) {
                    drag = null;
                    Toast.makeText(HomeActivity.this, "Could not pick that app up: " + e.getClass().getSimpleName()
                            + (e.getMessage() == null ? "" : " - " + e.getMessage()), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onMenu(AppInfo app) {
                showAppMenu(app);
            }

            @Override
            public void onPlay() {
                Intent i = getPackageManager().getLaunchIntentForPackage("com.android.vending");
                if (i == null) {
                    Toast.makeText(HomeActivity.this, "Play Store is not installed.", Toast.LENGTH_SHORT).show();
                } else {
                    startActivity(i);
                }
            }

            @Override
            public void onClose() {
                closeDrawer(false);
            }
        });
        drawer.setVisibility(View.GONE);
        root.addView(drawer, new FrameLayout.LayoutParams(-1, -1));

        favTray = new FavTray(this, new FavTray.Listener() {
            @Override
            public void onRun(String key, View from) {
                runFavourite(key, from);
            }

            @Override
            public void onPick(int slot) {
                pickFavourite(slot);
            }

            @Override
            public void onOpenChanged(boolean open) {
                updateHandle();
            }
        });
        root.addView(favTray, new FrameLayout.LayoutParams(-1, -1));

        FavEvents favEvents = new FavEvents() {
            @Override
            public void onRun(String key, View from) {
                runFavourite(key, from);
            }

            @Override
            public void onOpenChanged(boolean open) {
                updateHandle();
            }

            @Override
            public void onUserOpen() {
                Haptics.play(HomeActivity.this, Haptics.FAV);
            }
        };
        favArc = new FavArc(this, favEvents);
        root.addView(favArc, new FrameLayout.LayoutParams(-1, -1));
        favPanel = new FavPanel(this, favEvents);
        root.addView(favPanel, new FrameLayout.LayoutParams(-1, -1));

        ring = new BatteryRing(this);
        ring.setVisibility(View.GONE);
        root.addView(ring, new FrameLayout.LayoutParams(1, 1, Gravity.TOP | Gravity.LEFT));

        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = ins.getSystemWindowInsetTop();
            if (Build.VERSION.SDK_INT >= 30 && !barHidden) {
                // the pages must sit below the status bar even while Android reports no inset for it (a bar that is only
                // shown for a moment, or one that came back after being hidden): use the bar's real height
                top = Math.max(top, ins.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars()).top);
            }
            topInset = top;
            bottomInset = ins.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= 28) {
                cutout = ins.getDisplayCutout();
            }
            applyInsets();
            return ins;
        });
        // the favourites panel needs the real screen size, which is only known after the first layout
        root.addOnLayoutChangeListener((lv, nl, nt, nr, nb, pl0, pt0, pr0, pb0) -> {
            if (look != null && (nr - nl != pr0 - pl0 || nb - nt != pb0 - pt0)) {
                handler.post(this::applyInsets);
            }
        });

        if (Build.VERSION.SDK_INT >= 27) {
            wallListener = (colors, which) -> {
                Skin.wallpaperChanged();
                android.util.Log.i("GlassWall", "system reported the wallpaper colours changed");
                handler.post(this::reconfigureWall);
                if (LPrefs.get(this).getBoolean(LPrefs.K_ACCENT_WALL, false)) {
                    handler.post(() -> {
                        Icons.clear();
                        LPrefs.bump(this);
                        rebuild();
                    });
                }
            };
            try {
                android.app.WallpaperManager.getInstance(this).addOnColorsChangedListener(wallListener, handler);
            } catch (RuntimeException ignored) {
                wallListener = null;
            }
        }
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packages, f);

        reloadApps();
        items = Store.load(this);
        if (!LPrefs.get(this).getBoolean(LPrefs.K_SEEDED, false)) {
            if (LPrefs.get(this).getBoolean(LPrefs.K_FIRST_ASKED, false)) {
                seedDefaults();
            } else {
                showFirstRun();
            }
        }
        purgeMissing();
        rebuild();
        // names come from what was remembered last time; check them against the packages in the background
        Catalog.verify(this, () -> handler.post(() -> {
            if (!isDestroyed() && !isFinishing()) {
                refreshApps();
            }
        }));
    }

    /** A raised, shadowed button (it presses down when touched). */
    private TextView raisedButton(String text, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(30);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setShadowLayer(2 * density, 0, density, 0x99000000);
        GlassButton.apply(t);
        t.setElevation(8 * density);
        if (Build.VERSION.SDK_INT >= 28) {
            t.setOutlineAmbientShadowColor(0xFF000000);
            t.setOutlineSpotShadowColor(0xFF000000);
        }
        t.setOnClickListener(l);
        t.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                v.animate().translationZ(-6 * density).translationY(3 * density).setDuration(70).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                v.animate().translationZ(0).translationY(0).setDuration(110).start();
            }
            return false;
        });
        return t;
    }

    /** One line of the tray: a round symbol, a bold name and a short description. */
    private View trayRow(String glyph, String title, String subtitle, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Math.round(6 * density), Math.round(8 * density), Math.round(6 * density), Math.round(8 * density));
        android.graphics.drawable.GradientDrawable mask = new android.graphics.drawable.GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(18 * density);
        row.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, mask));
        TextView g = new TextView(this);
        g.setText(glyph);
        g.setTextSize(19);
        g.setTextColor(0xFFFFFFFF);
        g.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(0x26FFFFFF);
        g.setBackground(circle);
        row.addView(g, new LinearLayout.LayoutParams(Math.round(46 * density), Math.round(46 * density)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(Math.round(16 * density), 0, 0, 0);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(17);
        t.setTextColor(0xFFFFFFFF);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        texts.addView(t);
        TextView st = new TextView(this);
        st.setText(subtitle);
        st.setTextSize(13);
        st.setTextColor(0xAAFFFFFF);
        texts.addView(st);
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(l);
        return row;
    }

    private TextView dropTarget(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(14);
        t.setBackground(new GlassDrawable(0xFF202020, 60, 16 * density, false, density));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        int m = Math.round(6 * density);
        lp.setMargins(m, m, m, m);
        dropBar.addView(t, lp);
        return t;
    }

    @Override
    protected void onDestroy() {
        try {
            handler.removeCallbacks(packagesChanged);
            handler.removeCallbacks(darkTick);
            Notifs.setListener(null);
            if (wallListener != null) {
                android.app.WallpaperManager.getInstance(this).removeOnColorsChangedListener(wallListener);
            }
            unregisterReceiver(packages);
        } catch (RuntimeException ignored) {
            // already gone
        }
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        stopped = false;
        try {
            host.startListening();
        } catch (RuntimeException ignored) {
            // widgets simply will not update until the next start
        }
    }

    /** A system Mode (Bedtime, Driving, Do Not Disturb) turned on or off while the launcher is showing. */
    private final android.content.BroadcastReceiver modeReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            handler.post(darkTick);
        }
    };
    private boolean modeReceiverOn;

    @Override
    protected void onPause() {
        capturePreview();
        if (modeReceiverOn) {
            try {
                unregisterReceiver(modeReceiver);
            } catch (RuntimeException ignored) {
                // not registered
            }
            modeReceiverOn = false;
        }
        super.onPause();
    }

    /**
     * Keeps a picture of the desktop (without the wallpaper) for the phone's wallpaper app, which asks the home app for one to
     * show on top of the wallpaper being chosen (see PreviewProvider).
     */
    private void capturePreview() {
        try {
            if (root == null || drawerOpen || root.getWidth() <= 0 || root.getHeight() <= 0) {
                return;
            }
            int w = root.getWidth() / 2;
            int h = root.getHeight() / 2;
            int pw = pageWall.getVisibility();
            int dv = dimView.getVisibility();
            pageWall.setVisibility(View.INVISIBLE);
            dimView.setVisibility(View.INVISIBLE);
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(b);
            cv.scale(0.5f, 0.5f);
            root.draw(cv);
            pageWall.setVisibility(pw);
            dimView.setVisibility(dv);
            PreviewProvider.store(this, b);
        } catch (RuntimeException | OutOfMemoryError e) {
            android.util.Log.w("GlassPreview", "could not take the preview snapshot", e);
        }
    }

    @Override
    protected void onStop() {
        stopped = true;
        closeFavs();
        handler.removeCallbacks(darkTick);
        if (drag != null) {
            cancelDrag();
        }
        try {
            host.stopListening();
        } catch (RuntimeException ignored) {
            // nothing to stop
        }
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (look != null && (Skin.dark(this) != lastDark || Profiles.active(this) != lastProfile)) {
            LPrefs.bump(this);                      // the schedule, a profile or the system theme changed while we were away
        }
        Profiles.scheduleAlarm(this);
        scheduleDarkTick();
        if (!modeReceiverOn) {
            try {
                registerReceiver(modeReceiver, new android.content.IntentFilter(android.app.NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED));
                modeReceiverOn = true;
            } catch (RuntimeException ignored) {
                // the Mode is still checked whenever the launcher is opened
            }
        }
        reconfigureWall();                 // a wallpaper chosen in Android's own chooser while we were away
        takePinnedWidget();                // a widget another app asked us to add (PinWidgetActivity)
        placeRing();                       // the accessibility switch may have been turned on or off while away
        LPrefs.Look now = LPrefs.Look.load(this);
        if (now.rev != lastRev) {
            reloadApps();
            items = Store.load(this);
            if (!LPrefs.get(this).getBoolean(LPrefs.K_SEEDED, false) && firstRun == null) {
                seedDefaults();
            }
            purgeMissing();
            rebuild();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (takePinnedWidget()) {
            return;
        }
        if (favsOpen()) {
            favTray.close();
            favArc.dismiss();
            favPanel.close();
        } else if (editMode) {
            exitEditMode();
        } else if (drawerOpen) {
            closeDrawer(true);
        } else if (ws != null) {
            int home = defaultPage();
            if (!stopped && ws.nearestPage() == home) {
                // Home pressed while already looking at the default page
                perform(GestureMap.get(this, "home"));
            } else {
                ws.snapTo(home);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen && drawer.closeFolder(true)) {
            return;
        }
        if (favsOpen()) {
            favTray.close();
            favArc.dismiss();
            favPanel.close();
            return;
        }
        if (resizer != null) {
            int[] c = resizer.current();
            finishResize(c[0], c[1], c[2], c[3]);
        } else if (drag != null) {
            cancelDrag();
        } else if (editMode) {
            exitEditMode();
        } else if (drawerOpen) {
            closeDrawer(false);
        }
        // a home screen has nowhere to go back to
    }

    // ---------------------------------------------------------------- layout

    private void applyInsets() {
        if (look == null) {
            return;
        }
        int dockH = Math.max(Math.round(100 * density),
                iconPx(true) + Math.round((look.labels ? look.labelSp * 1.4f + 4 : 0) * density) + Math.round(34 * density));
        boolean showDock = look.dockShow && !dockOff;
        boolean sheet = look.dockStyle == 2;
        int dotsH = Math.round(16 * density);

        // "Dock position" setting: positive lifts the dock, negative lowers it (never so far that icons leave the screen)
        int off = Math.round(LPrefs.clamp(LPrefs.get(this).getInt(LPrefs.K_DOCK_OFFSET, 0), -60, 60) * density);
        int sheetPad = Math.max(0, bottomInset + off);
        int gap = Math.max(-Math.round(dockH * 0.2f), bottomInset + Math.round(6 * density) + off);
        FrameLayout.LayoutParams pl = (FrameLayout.LayoutParams) dockPanel.getLayoutParams();
        pl.height = sheet ? dockH + sheetPad : dockH;
        if (sheet) {
            pl.bottomMargin = 0;
            pl.leftMargin = 0;
            pl.rightMargin = 0;
        } else {
            pl.bottomMargin = gap;
            pl.leftMargin = Math.round(12 * density);
            pl.rightMargin = Math.round(12 * density);
        }
        dockPanel.setPadding(0, 0, 0, sheet ? sheetPad : 0);
        dockPanel.setLayoutParams(pl);
        dockPanel.setVisibility(showDock ? View.VISIBLE : View.GONE);

        int stackTop = showDock ? (sheet ? dockH + sheetPad : Math.max(0, gap) + dockH)
                : bottomInset + Math.round(8 * density);

        FrameLayout.LayoutParams dl = (FrameLayout.LayoutParams) dots.getLayoutParams();
        dl.bottomMargin = stackTop + Math.round(4 * density);
        dots.setLayoutParams(dl);

        FrameLayout.LayoutParams wl = (FrameLayout.LayoutParams) ws.getLayoutParams();
        wl.topMargin = topInset + Math.round(8 * density);
        wl.bottomMargin = stackTop + dotsH + Math.round(8 * density);
        ws.setLayoutParams(wl);

        FrameLayout.LayoutParams bl = (FrameLayout.LayoutParams) dropBar.getLayoutParams();
        bl.topMargin = topInset;
        dropBar.setLayoutParams(bl);

        editBar.setPadding(Math.round(16 * density), Math.round(10 * density), Math.round(16 * density),
                bottomInset + Math.round(12 * density));

        drawer.setInsets(topInset, bottomInset);

        // the favourites handle sits just above the page dots, in the middle
        android.content.SharedPreferences pr = LPrefs.get(this);
        FrameLayout.LayoutParams hl = (FrameLayout.LayoutParams) favHandle.getLayoutParams();
        boolean showDots = pr.getBoolean(LPrefs.K_DESK_DOTS, false);
        dots.setVisibility(showDots ? View.VISIBLE : View.GONE);
        // with the page dots hidden, the handle takes the place they had
        int handleBase = showDots ? stackTop + dotsH : stackTop - Math.round(6 * density);
        hl.bottomMargin = handleBase + Math.round(LPrefs.clamp(pr.getInt(LPrefs.K_FAV_OFF, 0), -20, 60) * density);
        favHandle.setLayoutParams(hl);
        favHandle.setHoldMs(LPrefs.clamp(pr.getInt(LPrefs.K_FAV_HOLD, 600), 300, 1500));
        updateHandle();
        favTray.setInsets(hl.bottomMargin + Math.round(30 * density));   // clear of the handle, which stays in view below it
        if (look != null) {
            favPanel.configure(look, root.getWidth() > 0 ? root.getWidth() : getResources().getDisplayMetrics().widthPixels,
                root.getHeight() > 0 ? root.getHeight() : getResources().getDisplayMetrics().heightPixels,
                topInset, bottomInset, pr.getBoolean(LPrefs.K_FAV_ON, true) && FavStyle.current(this) == FavStyle.PANEL);
        }
        placeRing();
    }

    /** Puts the battery ring round the camera hole (or hides it when the all-apps ring is doing the job). */
    private void placeRing() {
        if (ring == null) {
            return;
        }
        android.content.SharedPreferences p = LPrefs.get(this);
        boolean on = p.getBoolean(LPrefs.K_RING_ON, true)
                && !(p.getBoolean(LPrefs.K_RING_ALL, false) && Gestures.enabled());
        ring.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) {
            return;
        }
        int w = root.getWidth() > 0 ? root.getWidth() : getResources().getDisplayMetrics().widthPixels;
        float[] s = BatteryRing.locate(this, cutout, w, topInset);
        int size = BatteryRing.sizeFor(this, s[2]);
        ring.configure(s[2]);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.LEFT);
        lp.leftMargin = Math.round(s[0] - size / 2f);
        lp.topMargin = Math.round(s[1] - size / 2f);
        ring.setLayoutParams(lp);
    }

    // ---------------------------------------------------------------- favourites

    private boolean favsOpen() {
        return (favTray != null && favTray.isOpen()) || (favArc != null && favArc.isOpen())
                || (favPanel != null && favPanel.isOpen());
    }

    /** Puts every kind of favourites view away at once. */
    private void closeFavs() {
        favTray.closeNow();
        favArc.closeNow();
        favPanel.closeNow();
    }

    /** The handle shows when the favourites are turned on and closed; it steps out of the way while the tray is open. */
    private void updateHandle() {
        if (favHandle == null) {
            return;
        }
        boolean on = LPrefs.get(this).getBoolean(LPrefs.K_FAV_ON, true);
        int style = FavStyle.current(this);
        boolean open = favTray != null && favTray.isOpen();
        // the panel brings its own handle at the side of the screen
        favHandle.setVisibility(!on || style == FavStyle.PANEL ? View.GONE : (open ? View.INVISIBLE : View.VISIBLE));
    }

    private void openFavs() {
        if (favTray == null || look == null || drawerOpen || editMode || drag != null || favsOpen()) {
            return;
        }
        Haptics.play(this, Haptics.FAV);
        int style = FavStyle.current(this);
        if (style == FavStyle.ARC) {
            FrameLayout.LayoutParams hl = (FrameLayout.LayoutParams) favHandle.getLayoutParams();
            float x = root.getWidth() / 2f;
            float y = root.getHeight() - hl.bottomMargin - 18 * density;     // the middle of the handle's arrow
            favArc.open(look, x, y);
        } else if (style == FavStyle.PANEL) {
            favPanel.open();
        } else {
            favTray.open(look);
        }
    }

    private void runFavourite(String key, View from) {
        favTray.close();
        favArc.closeNow();        // the arc just disappears: the app that opens takes its place
        favPanel.close();
        if (Favourites.isApp(key)) {
            ComponentName cn = Favourites.component(key);
            if (cn != null) {
                launch(cn, from);
            }
        } else if (key.startsWith("sys:")) {
            try {
                startActivity(new Intent(key.substring(4)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (RuntimeException e) {
                Toast.makeText(this, "Could not open that.", Toast.LENGTH_SHORT).show();
            }
        } else if (key.startsWith("nova:")) {
            perform(key);
        }
    }

    private void pickFavourite(final int slot) {
        // the picker is an overlay of its own: the tray tucks away while it is up and comes back with the new shortcut
        final boolean wasOpen = favTray.isOpen();
        if (wasOpen) {
            favTray.closeNow();
        }
        FavPicker.show(this, visibleApps(), look, key -> {
            Favourites.set(this, slot, key);
            if (wasOpen) {
                favTray.open(look);
            }
        }, () -> {
            if (wasOpen) {
                favTray.open(look);
            }
        });
    }

    private int iconPx() {
        return iconPx(false);
    }

    private int iconPx(boolean dock) {
        int base = Math.round(52 * density * (dock ? look.iconPctDock : look.iconPct) / 100f);
        float cell = (getResources().getDisplayMetrics().widthPixels - 8 * density) / (dock ? look.dock : look.cols);
        return Math.min(base, Math.round(cell * 0.92f));
    }

    private final java.util.Map<String, String> labels = new java.util.HashMap<>();

    private void reloadApps() {
        applyApps(Catalog.load(this));
    }

    private void applyApps(List<AppInfo> fresh) {
        apps = fresh;
        labels.clear();
        for (AppInfo a : apps) {
            labels.put(a.cn.flattenToString(), a.label);
        }
    }

    private String labelOf(String pkg, String cls) {
        String l = labels.get(pkg + "/" + cls);
        return l != null ? l : Catalog.labelOf(this, pkg, cls);
    }

    private void purgeMissing() {
        boolean changed = false;
        // the app list already says what is installed; only ask Android about the few it does not list
        final java.util.Set<String> known = new java.util.HashSet<>();
        for (AppInfo a : apps) {
            known.add(a.cn.flattenToString());
        }
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i);
            if (it.isApp() && !known.contains(it.pkg + "/" + it.cls) && !Catalog.exists(this, it.pkg, it.cls)) {
                items.remove(i);
                changed = true;
            } else if (it.isFolder()) {
                for (int k = it.apps.size() - 1; k >= 0; k--) {
                    String[] pc = splitApp(it.apps.get(k));
                    if (pc == null || (!known.contains(it.apps.get(k)) && !Catalog.exists(this, pc[0], pc[1]))) {
                        it.apps.remove(k);
                        changed = true;
                    }
                }
                if (it.apps.isEmpty()) {
                    items.remove(i);
                } else if (it.apps.size() == 1) {
                    unfold(it);
                }
            }
        }
        if (changed) {
            Store.save(this, items);
        }
    }

    /** Slides the wallpaper a little as the pages are swiped (the parallax setting); 0 leaves the wallpaper where it is. */
    private void updateWallpaperOffset() {
        if (ws == null || ws.getWidth() == 0 || (parallaxPct == 0 && !offsetsTouched)) {
            return;
        }
        try {
            int n = Math.max(1, ws.getPageCount());
            float p = ws.getScrollX() / (float) ws.getWidth();
            float f = n > 1 ? Math.max(0f, Math.min(1f, p / (n - 1))) : 0.5f;
            float off = 0.5f + (f - 0.5f) * parallaxPct / 100f;
            android.app.WallpaperManager wm = android.app.WallpaperManager.getInstance(this);
            wm.setWallpaperOffsetSteps(1f / Math.max(1, n - 1), 1f);
            wm.setWallpaperOffsets(ws.getWindowToken(), off, 0.5f);
            offsetsTouched = parallaxPct != 0;
        } catch (RuntimeException e) {
            // the wallpaper cannot be moved right now: leave it
        }
    }

    /** Shows the profile that is on: the note at the top and, for Night Mode, the dim layer. */
    private void applyProfile() {
        if (root == null) {
            return;
        }
        lastProfile = Profiles.active(this);
        float d = getResources().getDisplayMetrics().density;
        if (profileNote == null) {
            profileNote = new TextView(this);
            profileNote.setTextColor(0xFFFFFFFF);
            profileNote.setTextSize(12);
            profileNote.setTypeface(null, android.graphics.Typeface.BOLD);
            profileNote.setPadding(Math.round(14 * d), Math.round(6 * d), Math.round(14 * d), Math.round(6 * d));
            profileNote.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)
                    .putExtra(SettingsActivity.EXTRA_PAGE, "profiles")));
            int sb = 0;
            int rid = getResources().getIdentifier("status_bar_height", "dimen", "android");
            if (rid > 0) {
                sb = getResources().getDimensionPixelSize(rid);
            }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            lp.topMargin = sb + Math.round(4 * d);
            root.addView(profileNote, lp);
        }
        String note = LPrefs.get(this).getBoolean(LPrefs.K_PROF_NOTE, true) ? Profiles.note(this) : null;
        profileNote.setVisibility(note == null ? View.GONE : View.VISIBLE);
        if (note != null) {
            profileNote.setText(note);
            profileNote.setBackground(Skin.panel(this, d, 16 * d));
        }
        if (nightView == null) {
            nightView = new View(this);          // not clickable, so touches go straight through to what is underneath
            root.addView(nightView, new FrameLayout.LayoutParams(-1, -1));
        }
        int col = Profiles.nightOverlay(this);
        nightView.setBackgroundColor(col);
        nightView.setVisibility(col == 0 ? View.GONE : View.VISIBLE);
        root.bringChildToFront(profileNote);
        root.bringChildToFront(nightView);
    }

    /** Hands the wallpaper settings (and any new wallpaper) to the layer that draws the pictures. */
    void reconfigureWall() {
        if (pageWall == null) {
            return;
        }
        parallaxPct = LPrefs.clamp(LPrefs.get(this).getInt(LPrefs.K_PARALLAX, 0), 0, 100);
        pageWall.configure(LPrefs.get(this).getBoolean(LPrefs.K_PW_ON, false), parallaxPct, Store.pages(this));
    }

    /** Draws everything again from the saved layout and the current settings. */
    private void rebuild() {
        look = LPrefs.Look.load(this);
        lastRev = look.rev;
        lastDark = Skin.dark(this);
        applyProfile();
        int dim = LPrefs.clamp(LPrefs.get(this).getInt(LPrefs.K_DIM, 0), 0, 70);
        dimView.setBackgroundColor(android.graphics.Color.argb(Math.round(dim * 2.55f), 0, 0, 0));
        dimView.setVisibility(dim == 0 ? View.GONE : View.VISIBLE);
        parallaxPct = LPrefs.clamp(LPrefs.get(this).getInt(LPrefs.K_PARALLAX, 0), 0, 100);
        reconfigureWall();
        updateWallpaperOffset();
        if (look.rev != widgetRev) {
            widgetViews.clear();       // settings changed (e.g. the corner radius): widgets are made again
            widgetRev = look.rev;
        }
        int keepPage = ws.getChildCount() > 0 ? ws.getCurrentPage() : restorePage;
        ws.setEffect(look.pageFx);
        ws.setIconSwipe(look.iconSwipe);
        Notifs.setListener(look.notifDots ? this::refreshBadges : null);
        normalise();

        if (look.dockStyle == 0) {
            dockPanel.setBackground(null);
        } else if (look.dockStyle == 1) {
            dockPanel.setBackground(new GlassDrawable(Skin.tint(this, look.dockTint), Skin.alpha(this, look.dockAlpha), 30 * density, false, density));
        } else {
            dockPanel.setBackground(new GlassDrawable(Skin.tint(this, look.dockTint), Skin.alpha(this, look.dockAlpha), 30 * density, true, density));
        }
        drawer.setBackground(new GlassDrawable(Skin.tint(this, look.drawerTint), Skin.alpha(this, look.drawerAlpha), 0, false, density));
        if (editBar != null) {
            editBar.setBackground(new GlassDrawable(Skin.tint(this, look.trayTint), Skin.alpha(this, look.trayAlpha), 30 * density, true, density));
        }
        if (minusBtn != null) {
            GlassButton.apply(minusBtn);
            GlassButton.apply(plusBtn);
        }
        drawer.setApps(visibleApps(), look);
        applyInsets();

        ws.removeAllViews();
        int pages = Math.max(Store.pages(this), maxPage() + 1);
        Store.setPages(this, pages);
        CellLayout[] cells = new CellLayout[pages];
        for (int p = 0; p < pages; p++) {
            cells[p] = new CellLayout(this, look.cols, look.rows);
            ws.addView(cells[p], new ViewGroup.LayoutParams(-1, -1));
        }
        dockPanel.removeAllViews();
        final int dockPages = look.dockPages;
        dockWs = new Workspace(this);
        dockWs.setWrap(look.dockLoop);
        dockWs.setListener(new Workspace.Listener() {
            @Override
            public void onSwipeUp() {
                perform(GestureMap.get(HomeActivity.this, "swipe_up"));
            }

            @Override
            public void onSwipeDown() {
                perform(GestureMap.get(HomeActivity.this, "swipe_down"));
            }

            @Override
            public void onDoubleTap() {
                perform(GestureMap.get(HomeActivity.this, "double_tap"));
            }

            @Override
            public void onLongPressEmpty() {
                enterEditMode();
            }

            @Override
            public void onScrolled() {
                updateDockDots();
            }
        });
        CellLayout[] dcells = new CellLayout[dockPages];
        for (int p = 0; p < dockPages; p++) {
            dcells[p] = new CellLayout(this, look.dock, 1);
            dockWs.addView(dcells[p], new ViewGroup.LayoutParams(-1, -1));
        }
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(-1, -1);
        int pad = Math.round(8 * density);
        dlp.setMargins(pad, pad, pad, pad);
        dockPanel.addView(dockWs, dlp);
        dockDots = null;
        if (look.dockDots && dockPages > 1) {
            dockDots = new DotsView(this);
            FrameLayout.LayoutParams dd = new FrameLayout.LayoutParams(-1, Math.round(10 * density), Gravity.TOP);
            dd.topMargin = Math.round(2 * density);
            dockPanel.addView(dockDots, dd);
        }

        for (Item it : items) {
            if (drag != null && drag.item == it) {
                continue;
            }
            View v = viewFor(it);
            if (v == null) {
                continue;
            }
            CellLayout.LP lp = new CellLayout.LP(it.x, it.y, it.spanX, it.spanY);
            if (it.container == Item.DOCK) {
                if (it.page < dockPages) {
                    dcells[it.page].addView(v, lp);
                }
            } else if (it.page < pages) {
                cells[it.page].addView(v, lp);
            }
        }
        ws.setPageNow(Math.min(keepPage, pages - 1));
        updateDots();
        dockWs.setPageNow(Math.min(dockPage, dockPages - 1));
        updateDockDots();
        java.util.Set<Integer> live = new java.util.HashSet<>();
        for (Item it : items) {
            if (it.isWidget()) {
                live.add(it.widgetId);
            }
        }
        widgetViews.keySet().retainAll(live);     // forget the views of widgets that were removed
    }

    private void updateDockDots() {
        if (dockWs == null) {
            return;
        }
        int n = Math.max(1, dockWs.getPageCount());
        if (dockWs.getWidth() > 0) {
            float pos = dockWs.getScrollX() / (float) dockWs.getWidth();
            if (pos < 0 || pos > n - 1) {
                pos = ((pos % n) + n) % n;        // past an end of an endless dock: the dots go round too
            }
            dockPage = Math.max(0, Math.min(n - 1, Math.round(pos)));
            if (dockDots != null) {
                dockDots.set(n, pos);
            }
        } else if (dockDots != null) {
            dockDots.set(n, 0);
        }
    }

    private CellLayout dockLayout(int p) {
        return (CellLayout) dockWs.pageView(p);
    }

    private void clearDockHighlights() {
        for (int i = 0; i < dockWs.getPageCount(); i++) {
            dockLayout(i).clearHighlight();
        }
    }

    private int maxPage() {
        int m = 0;
        for (Item it : items) {
            if (it.container == Item.HOME) {
                m = Math.max(m, it.page);
            }
        }
        return m;
    }

    /** Makes sure every item sits on a free spot inside the current grid. */
    /** The launcher activity to use for a saved app: itself if launchable, else its package's, else null. */
    private ComponentName launchable(String pkg, String cls) {
        String key = pkg + "/" + cls;
        if (okApps.contains(key)) {
            return new ComponentName(pkg, cls);
        }
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
        ComponentName first = null;
        for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
            if (r.activityInfo.name.equals(cls)) {
                okApps.add(key);
                return new ComponentName(pkg, cls);
            }
            if (first == null) {
                first = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            }
        }
        return first;
    }

    private final java.util.HashSet<String> okApps = new java.util.HashSet<>();

    private void normalise() {
        List<Item> placed = new ArrayList<>();
        boolean changed = false;
        for (Item it : new ArrayList<>(items)) {
            if (it.isApp()) {
                ComponentName cn = launchable(it.pkg, it.cls);
                if (cn == null) {
                    items.remove(it);           // not a launchable app any more: it would be an invisible blank
                    changed = true;
                    continue;
                }
                if (!cn.getClassName().equals(it.cls)) {
                    it.cls = cn.getClassName();
                    changed = true;
                }
            }
            if (it.container == Item.DOCK && it.page >= look.dockPages) {
                it.page = look.dockPages - 1;     // the dock lost pages: its icons move to the last one
                changed = true;
            }
            int cols = it.container == Item.DOCK ? look.dock : look.cols;
            int rows = it.container == Item.DOCK ? 1 : look.rows;
            if (it.spanX > cols) {
                it.spanX = cols;
                changed = true;
            }
            if (it.spanY > rows) {
                it.spanY = rows;
                changed = true;
            }
            if (Store.fits(placed, it.container, it.page, it.x, it.y, it.spanX, it.spanY, cols, rows, null)) {
                placed.add(it);
                continue;
            }
            changed = true;
            boolean done = false;
            if (it.container == Item.DOCK) {
                for (int p = 0; p < look.dockPages && !done; p++) {
                    int from = Math.min(it.page, look.dockPages - 1);
                    int pg = (from + p) % look.dockPages;
                    int[] f = Store.nearestFree(placed, Item.DOCK, pg, it.x, 0, 1, 1, cols, 1, null);
                    if (f != null) {
                        it.page = pg;
                        it.x = f[0];
                        placed.add(it);
                        done = true;
                    }
                }
                if (!done) {
                    it.container = Item.HOME;   // the dock shrank: the icon moves to the home screen
                    it.page = 0;
                }
            }
            if (!done) {
                for (int p = 0; p < 20 && !done; p++) {
                    int[] f = Store.nearestFree(placed, Item.HOME, p, 0, 0, it.spanX, it.spanY, look.cols, look.rows, null);
                    if (f != null) {
                        it.page = p;
                        it.x = f[0];
                        it.y = f[1];
                        placed.add(it);
                        done = true;
                    }
                }
            }
            if (!done) {
                items.remove(it);
            }
        }
        if (changed) {
            Store.save(this, items);
        }
    }

    private View viewFor(Item it) {
        if (it.isWidget()) {
            AppWidgetProviderInfo info = widgetMgr.getAppWidgetInfo(it.widgetId);
            if (info == null) {
                // its app was uninstalled or reinstalled: show the spot, so it can be seen and removed (before, it
                // was drawn as nothing and still took up its cells, so other things could not be put there)
                return missingWidgetView(it);
            }
            // a widget keeps its view between redraws, so it does not flash blank and rebuild itself each time
            AppWidgetHostView hv = widgetViews.get(it.widgetId);
            if (hv == null) {
                hv = host.createView(this, it.widgetId, info);
                widgetViews.put(it.widgetId, hv);
            } else if (hv.getParent() instanceof ViewGroup) {
                ((ViewGroup) hv.getParent()).removeView(hv);
            }
            hv.setTag(it);
            float cw = getResources().getDisplayMetrics().widthPixels / (float) look.cols / density;
            float ch = (ws.getHeight() > 0 ? ws.getHeight() : getResources().getDisplayMetrics().heightPixels * 0.7f)
                    / (float) look.rows / density;
            int wdp = Math.round(cw * it.spanX);
            int hdp = Math.round(ch * it.spanY);
            hv.updateAppWidgetSize(null, wdp, hdp, wdp, hdp);
            return hv;
        }
        if (it.isPlaceholder()) {
            return placeholderView(it);
        }
        if (it.isFolder()) {
            int fpx = iconPx();
            final IconView fv = new IconView(this, look.labels, look.labelSp, look.bold, look.labelCol,
                    it.name.isEmpty() ? "Folder" : it.name,
                    FolderUi.icon(this, it.apps, fpx, look.shape, look.packHome), fpx);
            fv.setTag(it);
            fv.badgeFor(packagesOf(it), look.notifDots);
            fv.setOnClickListener(c -> showFolder(it));
            fv.setOnLongClickListener(c -> {
                startDrag(it, false, fv.icon, false);
                return true;
            });
            return fv;
        }
        ComponentName cn = new ComponentName(it.pkg, it.cls);
        int px = iconPx(it.container == Item.DOCK);
        final IconView v = new IconView(this, look.labels, look.labelSp, look.bold, look.labelCol,
                labelOf(it.pkg, it.cls), Icons.get(this, cn, px, look.shape, look.packHome), px);
        v.setTag(it);
        v.badgeFor(java.util.Collections.singletonList(it.pkg), look.notifDots);
        v.setOnClickListener(c -> launch(cn, v));
        v.setOnLongClickListener(c -> {
            startDrag(it, false, v.icon, false);
            return true;
        });
        return v;
    }

    /** Updates the notification dots on the desktop, the dock and the drawer. */
    private void refreshBadges() {
        if (look == null) {
            return;
        }
        IconView.refreshAll(ws, look.notifDots);
        if (dockWs != null) {
            IconView.refreshAll(dockWs, look.notifDots);
        }
        IconView.refreshAll(drawer, look.notifDots);
    }

    private static List<String> packagesOf(Item folder) {
        List<String> out = new ArrayList<>();
        for (String key : folder.apps) {
            String[] pc = splitApp(key);
            if (pc != null) {
                out.add(pc[0]);
            }
        }
        return out;
    }

    private void updateDots() {
        if (ws.getWidth() == 0) {
            dots.set(ws.getPageCount(), 0);
            return;
        }
        dots.set(ws.getPageCount(), ws.getScrollX() / (float) ws.getWidth());
    }

    /** The first time the launcher runs with nothing set up: offer a backup, or a clean start. */
    private void showFirstRun() {
        final int pad = Math.round(20 * density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad / 2);
        TextView title = new TextView(this);
        title.setText("Welcome to Pinnacle Launcher");
        title.setTextSize(20);
        title.setTextColor(0xFFFFFFFF);
        box.addView(title);
        TextView msg = new TextView(this);
        msg.setText("Start from a backup you made before, or set everything up from scratch.");
        msg.setTextColor(0xFFC8C8C8);
        msg.setPadding(0, pad / 2, 0, pad / 2);
        box.addView(msg);
        LinearLayout row = new LinearLayout(this);
        android.widget.Button imp = new android.widget.Button(this);
        imp.setText("Import Previous Backup");
        imp.setAllCaps(false);
        android.widget.Button fresh = new android.widget.Button(this);
        fresh.setText("New setup");
        fresh.setAllCaps(false);
        row.addView(imp, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(fresh, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(row);
        android.widget.Button nova = new android.widget.Button(this);
        nova.setText("Import from Nova Launcher backup");
        nova.setAllCaps(false);
        box.addView(nova, new LinearLayout.LayoutParams(-1, -2));

        firstRun = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setView(box).setCancelable(false).create();
        imp.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQ_FIRST_IMPORT));
        nova.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQ_FIRST_NOVA));
        fresh.setOnClickListener(v -> {
            LPrefs.get(this).edit().putBoolean(LPrefs.K_FIRST_ASKED, true).commit();
            firstRun.dismiss();
            firstRun = null;
            seedDefaults();
            purgeMissing();
            rebuild();
            startActivity(new Intent(this, SettingsActivity.class));
        });
        firstRun.show();
    }

    private void showWidgetMenu(final Item it) {
        final List<String> labels = new ArrayList<>();
        labels.add("Resize");
        AppWidgetProviderInfo info = it.isWidget() ? widgetMgr.getAppWidgetInfo(it.widgetId) : null;
        final boolean canEdit = info != null && info.configure != null;
        if (canEdit) {
            labels.add("Edit widget");
        }
        labels.add("Remove");
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(it.isWidget() ? "Widget" : it.name)
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    String choice = labels.get(which);
                    if (choice.equals("Resize")) {
                        startResize(it);
                    } else if (choice.equals("Edit widget")) {
                        try {
                            host.startAppWidgetConfigureActivityForResult(this, it.widgetId, 0, REQ_RECONFIGURE, null);
                        } catch (RuntimeException e) {
                            Toast.makeText(this, "That widget has no settings to open.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        removeItem(it);
                    }
                }).show();
    }

    private void startResize(final Item it) {
        if (it.page < 0 || it.page >= ws.getPageCount() || resizer != null) {
            return;
        }
        final CellLayout layout = (CellLayout) ws.pageView(it.page);
        resizing = it;
        resizer = new ResizeOverlay(this, layout, it, new ResizeOverlay.Host() {
            @Override
            public boolean fits(int x, int y, int sx, int sy) {
                return Store.fits(items, Item.HOME, it.page, x, y, sx, sy, layout.cols, layout.rows, it);
            }

            @Override
            public void done(int x, int y, int sx, int sy) {
                finishResize(x, y, sx, sy);
            }

            @Override
            public void preview(int x, int y, int sx, int sy) {
                // the widget itself follows each step, so the result can be judged before finishing
                for (int i = 0; i < layout.getChildCount(); i++) {
                    View v = layout.getChildAt(i);
                    if (v.getTag() == it) {
                        CellLayout.LP lp = (CellLayout.LP) v.getLayoutParams();
                        lp.x = x;
                        lp.y = y;
                        lp.spanX = sx;
                        lp.spanY = sy;
                        v.setLayoutParams(lp);
                        if (v instanceof AppWidgetHostView) {
                            float wdp = layout.cellW() * sx / density;
                            float hdp = layout.cellH() * sy / density;
                            ((AppWidgetHostView) v).updateAppWidgetSize(null, Math.round(wdp), Math.round(hdp),
                                    Math.round(wdp), Math.round(hdp));
                        }
                    }
                }
            }
        });
        root.addView(resizer, new FrameLayout.LayoutParams(-1, -1));
        Toast.makeText(this, "Drag the dots to resize. Tap outside the frame to save.", Toast.LENGTH_SHORT).show();
    }

    private void finishResize(int x, int y, int sx, int sy) {
        if (resizer == null) {
            return;
        }
        root.removeView(resizer);
        resizer = null;
        Item it = resizing;
        resizing = null;
        if (it != null && items.contains(it)) {
            it.x = x;
            it.y = y;
            it.spanX = sx;
            it.spanY = sy;
            Store.save(this, items);
            restorePage = it.page;
            rebuild();
        }
    }

    private View placeholderView(final Item it) {
        final TextView t = new TextView(this);
        t.setText("\uFF0B\n" + (it.name.isEmpty() ? "Widget" : it.name) + "\nTap to choose");
        t.setGravity(Gravity.CENTER);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(12);
        t.setShadowLayer(3 * density, 0, density, 0xAA000000);
        t.setPadding(Math.round(6 * density), Math.round(6 * density), Math.round(6 * density), Math.round(6 * density));
        t.setBackground(new GlassDrawable(0xFF8E939C, 28, 16 * density, false, density));
        t.setTag(it);
        t.setClickable(true);
        t.setOnClickListener(v -> chooseWidgetFor(it));
        t.setOnLongClickListener(v -> {
            Bitmap snap = Bitmap.createBitmap(Math.max(1, t.getWidth()), Math.max(1, t.getHeight()), Bitmap.Config.ARGB_8888);
            t.draw(new Canvas(snap));
            startDrag(it, false, snap, false);
            return true;
        });
        return t;
    }

    private View missingWidgetView(final Item it) {
        final TextView t = new TextView(this);
        t.setText("Widget no longer available\nTap to remove");
        t.setGravity(Gravity.CENTER);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(12);
        t.setShadowLayer(3 * density, 0, density, 0xAA000000);
        t.setPadding(Math.round(6 * density), Math.round(6 * density), Math.round(6 * density), Math.round(6 * density));
        t.setBackground(new GlassDrawable(0xFF8E939C, 28, 16 * density, false, density));
        t.setTag(it);
        t.setClickable(true);
        t.setOnClickListener(v -> new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Widget no longer available")
                .setMessage("The app this widget came from was uninstalled or reinstalled, so Android removed the widget. "
                        + "Remove its empty spot from the home screen?")
                .setPositiveButton("Remove", (d, w) -> removeItem(it))
                .setNegativeButton("Cancel", null).show());
        t.setOnLongClickListener(v -> {
            Bitmap snap = Bitmap.createBitmap(Math.max(1, t.getWidth()), Math.max(1, t.getHeight()), Bitmap.Config.ARGB_8888);
            t.draw(new Canvas(snap));
            startDrag(it, false, snap, false);
            return true;
        });
        return t;
    }

    private void chooseWidgetFor(final Item marker) {
        final android.appwidget.AppWidgetProviderInfo suggested = WidgetPicker.find(this, marker.pkg, marker.cls);
        final WidgetPicker.Listener pick = info -> {
            replacing = marker;
            addWidget(info);
        };
        if (suggested != null) {
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle(marker.name.isEmpty() ? "Widget" : marker.name)
                    .setMessage("This widget is installed. Put it here?")
                    .setPositiveButton("Put it here", (d, w) -> pick.picked(suggested))
                    .setNeutralButton("Choose another", (d, w) -> WidgetPicker.show(this, "Choose a widget", pick))
                    .setNegativeButton("Cancel", null).show();
        } else {
            WidgetPicker.show(this, "Choose a widget for " + (marker.name.isEmpty() ? "this spot" : marker.name), pick);
        }
    }

    private static String[] splitApp(String key) {
        return FolderUi.split(key);
    }

    /** A folder left with one app becomes that app again. */
    private void unfold(Item f) {
        String[] pc = splitApp(f.apps.get(0));
        f.type = Item.APP;
        f.pkg = pc[0];
        f.cls = pc[1];
        f.apps.clear();
        f.name = "";
    }

    /** Drops app `it` onto `target`: makes a folder of the two, or adds it to the folder already there. */
    private void mergeInto(Item target, Item it, boolean isNew) {
        String key = it.pkg + "/" + it.cls;
        if (target.isFolder()) {
            if (!target.apps.contains(key)) {
                target.apps.add(key);
            }
        } else {
            target.apps = new ArrayList<>(java.util.Arrays.asList(target.pkg + "/" + target.cls, key));
            target.type = Item.FOLDER;
            target.name = "Folder";
            target.pkg = "";
            target.cls = "";
        }
        if (!isNew) {
            items.remove(it);
        }
        Store.save(this, items);
        trimEmptyTrailingPages();
        rebuild();
    }

    private void showFolder(final Item folder) {
        final android.app.Dialog dlg = new android.app.Dialog(this);
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(14 * density);
        box.setPadding(pad, pad, pad, pad);
        box.setBackground(Skin.folderPanel(this, density, 30 * density));
        final android.widget.EditText name = new android.widget.EditText(this);
        name.setText(folder.name);
        name.setHint("Folder");
        name.setTextColor(0xFFFFFFFF);
        name.setHintTextColor(0x88FFFFFF);
        name.setTextSize(20);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setGravity(android.view.Gravity.CENTER);
        name.setSingleLine(true);
        name.setBackground(null);
        box.addView(name, new LinearLayout.LayoutParams(-1, -2));
        int cols = 4;
        int px = Math.round(48 * density);
        LinearLayout row = null;
        for (int i = 0; i < folder.apps.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                box.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            final String key = folder.apps.get(i);
            final String[] pc = splitApp(key);
            if (pc == null) {
                continue;
            }
            final ComponentName cn = new ComponentName(pc[0], pc[1]);
            final IconView v = new IconView(this, true, 11, false, 0xFFFFFFFF, labelOf(pc[0], pc[1]),
                    Icons.get(this, cn, px, look.shape, look.packHome), px);
            v.setOnClickListener(c -> {
                dlg.dismiss();
                launch(cn, v);
            });
            v.setOnLongClickListener(c -> {
                new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                        .setTitle(labelOf(pc[0], pc[1]))
                        .setItems(new String[]{"Take out of the folder", "App info"}, (d2, which) -> {
                            if (which == 0) {
                                dlg.dismiss();
                                takeOut(folder, key);
                            } else {
                                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:" + pc[0])));
                            }
                        }).show();
                return true;
            });
            row.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        dlg.setContentView(box);
        dlg.setOnDismissListener(d -> {
            String n = name.getText().toString().trim();
            if (items.contains(folder) && folder.isFolder() && !n.equals(folder.name)) {
                folder.name = n;
                Store.save(this, items);
                rebuild();
            }
        });
        android.view.Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
        }
        dlg.show();
    }

    private void takeOut(Item folder, String key) {
        int cols = folder.container == Item.DOCK ? look.dock : look.cols;
        int rows = folder.container == Item.DOCK ? 1 : look.rows;
        folder.apps.remove(key);
        int[] f = Store.nearestFree(items, folder.container, folder.page, folder.x, folder.y, 1, 1, cols, rows, null);
        if (f == null) {
            folder.apps.add(key);
            Toast.makeText(this, "No room next to the folder.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] pc = splitApp(key);
        Item it = new Item();
        it.id = Store.nextId(this);
        it.container = folder.container;
        it.page = folder.page;
        it.x = f[0];
        it.y = f[1];
        it.pkg = pc[0];
        it.cls = pc[1];
        items.add(it);
        if (folder.apps.size() == 1) {
            unfold(folder);
        }
        Store.save(this, items);
        rebuild();
    }

    private void seedDefaults() {
        look = LPrefs.Look.load(this);
        Intent[] wanted = {
                new Intent(Intent.ACTION_DIAL),
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
                new Intent(MediaStore.ACTION_IMAGE_CAPTURE),
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS),
        };
        int slot = 0;
        for (Intent in : wanted) {
            ResolveInfo r = getPackageManager().resolveActivity(in, PackageManager.MATCH_DEFAULT_ONLY);
            if (r == null || r.activityInfo == null || "android".equals(r.activityInfo.packageName)
                    || slot >= look.dock) {
                continue;
            }
            Item it = new Item();
            it.id = Store.nextId(this);
            it.container = Item.DOCK;
            it.x = slot;
            ComponentName cn = launchable(r.activityInfo.packageName, r.activityInfo.name);
            if (cn == null) {
                continue;
            }
            it.pkg = cn.getPackageName();
            it.cls = cn.getClassName();
            items.add(it);
            slot++;
        }
        LPrefs.get(this).edit().putBoolean(LPrefs.K_SEEDED, true).apply();
        Store.save(this, items);
    }

    // ---------------------------------------------------------------- opening things

    private void launch(ComponentName cn, View v) {
        Usage.bump(this, cn);
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            Bundle opts = ActivityOptions.makeScaleUpAnimation(v, 0, 0, Math.max(1, v.getWidth()),
                    Math.max(1, v.getHeight())).toBundle();
            startActivity(i, opts);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open that app.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAppMenu(final AppInfo app) {
        final List<String> labels = new ArrayList<>();
        final List<Runnable> acts = new ArrayList<>();
        addShortcutRows(app, labels, acts);
        labels.add("Pin to desktop");
        acts.add(() -> putOnHome(app));
        labels.add("Pin to dock");
        acts.add(() -> putOnDock(app));
        if (isPlaced(app, Item.HOME)) {
            labels.add("Unpin from desktop");
            acts.add(() -> unpin(app, Item.HOME));
        }
        if (isPlaced(app, Item.DOCK)) {
            labels.add("Unpin from dock");
            acts.add(() -> unpin(app, Item.DOCK));
        }
        labels.add("Add to folder or tab");
        acts.add(() -> drawer.quickCategory(app));
        labels.add("Rename");
        acts.add(() -> renameApp(app));
        labels.add("Change icon");
        acts.add(() -> changeIcon(app));
        labels.add(Tweaks.tint(this, app.cn) == null ? "Tint icon" : "Change icon tint");
        acts.add(() -> tintIcon(app));
        if (Tweaks.tint(this, app.cn) != null) {
            labels.add("Remove icon tint");
            acts.add(() -> {
                Tweaks.clearTint(this, app.cn);
                refreshApps();
            });
        }
        if (Tweaks.isHidden(Tweaks.hidden(this), app.cn)) {
            labels.add("Show in drawer");
            acts.add(() -> {
                Tweaks.setHidden(this, app.cn, false);
                drawer.setApps(visibleApps(), look);
                Toast.makeText(this, app.label + " is back in the drawer.", Toast.LENGTH_SHORT).show();
            });
        } else if (LPrefs.get(this).getBoolean(LPrefs.K_HIDDEN_ON, true)) {
            labels.add("Hide from drawer");
            acts.add(() -> hideApp(app));
        }
        labels.add("Share app");
        acts.add(() -> shareApp(app));
        labels.add("App info");
        acts.add(() -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + app.cn.getPackageName()))));
        labels.add("Uninstall");
        acts.add(() -> {
            try {
                startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + app.cn.getPackageName())));
            } catch (RuntimeException e) {
                Toast.makeText(this, "That app cannot be uninstalled here.", Toast.LENGTH_SHORT).show();
            }
        });
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(app.label)
                .setItems(labels.toArray(new String[0]), (dd, which) -> acts.get(which).run()).show();
    }

    /** The app's own quick actions (like Camera > Selfie), shown at the top of the menu. */
    private void addShortcutRows(final AppInfo app, List<String> labels, List<Runnable> acts) {
        if (Build.VERSION.SDK_INT < 25) {
            return;
        }
        try {
            final android.content.pm.LauncherApps la = getSystemService(android.content.pm.LauncherApps.class);
            if (la == null || !la.hasShortcutHostPermission()) {
                return;
            }
            android.content.pm.LauncherApps.ShortcutQuery q = new android.content.pm.LauncherApps.ShortcutQuery()
                    .setPackage(app.cn.getPackageName())
                    .setQueryFlags(android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC
                            | android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST);
            List<android.content.pm.ShortcutInfo> found = la.getShortcuts(q, android.os.Process.myUserHandle());
            if (found == null) {
                return;
            }
            java.util.Collections.sort(found, (x, y) -> x.getRank() - y.getRank());
            int n = 0;
            for (final android.content.pm.ShortcutInfo sc : found) {
                if (!sc.isEnabled() || sc.getShortLabel() == null || n >= 4) {
                    continue;
                }
                n++;
                CharSequence l = sc.getLongLabel() != null ? sc.getLongLabel() : sc.getShortLabel();
                labels.add("\u25B8 " + l);
                acts.add(() -> {
                    try {
                        la.startShortcut(sc, null, null);
                    } catch (RuntimeException e) {
                        Toast.makeText(this, "That shortcut would not open.", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } catch (RuntimeException ignored) {
            // no shortcut access: the menu simply has none
        }
    }

    private boolean isPlaced(AppInfo app, int container) {
        for (Item it : items) {
            if (it.isApp() && it.container == container && app.cn.getPackageName().equals(it.pkg)
                    && app.cn.getClassName().equals(it.cls)) {
                return true;
            }
        }
        return false;
    }

    private void unpin(AppInfo app, int container) {
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i);
            if (it.isApp() && it.container == container && app.cn.getPackageName().equals(it.pkg)
                    && app.cn.getClassName().equals(it.cls)) {
                items.remove(i);
            }
        }
        Store.save(this, items);
        trimEmptyTrailingPages();
        rebuild();
        Toast.makeText(this, app.label + (container == Item.DOCK ? " removed from the dock" : " removed from the desktop"),
                Toast.LENGTH_SHORT).show();
    }

    private List<AppInfo> visibleApps() {
        java.util.Set<String> hid = Tweaks.hidden(this);
        if (hid.isEmpty()) {
            return apps;
        }
        List<AppInfo> out = new ArrayList<>();
        for (AppInfo a : apps) {
            if (!Tweaks.isHidden(hid, a.cn)) {
                out.add(a);
            }
        }
        return out;
    }

    private void refreshApps() {
        reloadApps();
        rebuild();
    }

    private void hideApp(AppInfo app) {
        Tweaks.setHidden(this, app.cn, true);
        drawer.setApps(visibleApps(), look);
        Toast.makeText(this, app.label + " is hidden. Tap the eye icon in the drawer (it asks for your fingerprint or screen lock) to see it.",
                Toast.LENGTH_LONG).show();
    }

    private void shareApp(AppInfo app) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, app.label)
                .putExtra(Intent.EXTRA_TEXT, app.label + "\nhttps://play.google.com/store/apps/details?id="
                        + app.cn.getPackageName());
        startActivity(Intent.createChooser(send, "Share " + app.label));
    }

    private void renameApp(final AppInfo app) {
        final android.widget.EditText in = new android.widget.EditText(this);
        in.setSingleLine(true);
        in.setText(app.label);
        in.setSelection(in.getText().length());
        LinearLayout box = new LinearLayout(this);
        int pad = Math.round(20 * density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(in, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Rename")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    Tweaks.setName(this, app.cn, in.getText().toString());
                    refreshApps();
                })
                .setNeutralButton("Original name", (d, w) -> {
                    Tweaks.setName(this, app.cn, null);
                    refreshApps();
                })
                .setNegativeButton("Cancel", null).show();
    }

    /** Blends a colour over one app's icon; the opacity in the chooser is how strong the tint is. */
    private void tintIcon(final AppInfo app) {
        String cur = Tweaks.tint(this, app.cn);
        int col = cur == null ? 0xFF2F6BFF : Tweaks.tintColour(cur);
        int pct = cur == null ? 50 : Tweaks.tintStrength(cur);
        ColourDialog.showWithOpacity(this, "Tint for " + app.label + " (opacity = strength)", col, pct, (c, o) -> {
            Tweaks.setTint(this, app.cn, c, Math.max(1, o));
            refreshApps();
        });
    }

    private void changeIcon(final AppInfo app) {
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Icon for " + app.label)
                .setItems(new String[]{"Normal icon (icon pack, or the app's own)", "The app's own icon",
                        "Pick from an icon pack", "Pick a picture"}, (d, which) -> {
                    if (which == 0) {
                        Tweaks.setIcon(this, app.cn, null);
                        refreshApps();
                    } else if (which == 1) {
                        Tweaks.setIcon(this, app.cn, "app");
                        refreshApps();
                    } else if (which == 2) {
                        choosePack(app);
                    } else {
                        pendingIconApp = app;
                        try {
                            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), REQ_ICON_PIC);
                        } catch (RuntimeException e) {
                            pendingIconApp = null;
                            Toast.makeText(this, "No picture picker found.", Toast.LENGTH_SHORT).show();
                        }
                    }
                }).show();
    }

    private void choosePack(final AppInfo app) {
        final List<String> pkgs = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        for (java.util.Map.Entry<String, String> e : IconPack.list(this).entrySet()) {
            pkgs.add(e.getKey());
            names.add(e.getValue());
        }
        if (pkgs.isEmpty()) {
            Toast.makeText(this, "No icon packs are installed.", Toast.LENGTH_SHORT).show();
        } else if (pkgs.size() == 1) {
            pickPackIcon(app, pkgs.get(0));
        } else {
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle("Which icon pack?")
                    .setItems(names.toArray(new String[0]), (d, which) -> pickPackIcon(app, pkgs.get(which)))
                    .show();
        }
    }

    /** A searchable grid of every icon in a pack. */
    private void pickPackIcon(final AppInfo app, final String packPkg) {
        final IconPack ip = IconPack.get(this, packPkg);
        if (ip == null) {
            Toast.makeText(this, "That icon pack could not be read.", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<String> all = ip.names();
        final List<String> shown = new ArrayList<>(all);
        final int px = Math.round(48 * density);
        final android.util.LruCache<String, Bitmap> cache = new android.util.LruCache<>(300);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(12 * density);
        box.setPadding(pad, pad, pad, 0);
        final android.widget.EditText search = new android.widget.EditText(this);
        search.setHint("Search icons (e.g. mail)");
        search.setSingleLine(true);
        box.addView(search);
        final android.widget.GridView grid = new android.widget.GridView(this);
        grid.setNumColumns(4);
        final android.widget.BaseAdapter ad = new android.widget.BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View convert, ViewGroup parent) {
                ImageView iv = convert instanceof ImageView ? (ImageView) convert : new ImageView(HomeActivity.this);
                iv.setPadding(pad / 2, pad / 2, pad / 2, pad / 2);
                iv.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1, px + pad * 2));
                String n = shown.get(i);
                Bitmap b = cache.get(n);
                if (b == null) {
                    b = ip.named(n, px);
                    if (b != null) {
                        cache.put(n, b);
                    }
                }
                iv.setImageBitmap(b);
                return iv;
            }
        };
        grid.setAdapter(ad);
        box.addView(grid, new LinearLayout.LayoutParams(-1, Math.round(380 * density)));
        final AlertDialog dlg = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Icon for " + app.label).setView(box).setNegativeButton("Cancel", null).create();
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                String q = e.toString().trim().toLowerCase();
                shown.clear();
                for (String n : all) {
                    if (q.isEmpty() || n.toLowerCase().contains(q)) {
                        shown.add(n);
                    }
                }
                ad.notifyDataSetChanged();
            }
        });
        grid.setOnItemClickListener((p, v, pos, id) -> {
            Tweaks.setIcon(this, app.cn, "pack:" + packPkg + "|" + shown.get(pos));
            dlg.dismiss();
            refreshApps();
        });
        dlg.show();
    }

    /** Puts the app in the first free dock slot (looking through every dock page), or says the dock is full. */
    private void putOnDock(AppInfo app) {
        if (!look.dockShow) {
            Toast.makeText(this, "Unable to pin, the dock is turned off", Toast.LENGTH_SHORT).show();
            return;
        }
        for (int p = 0; p < look.dockPages; p++) {
            int[] f = Store.nearestFree(items, Item.DOCK, p, 0, 0, 1, 1, look.dock, 1, null);
            if (f != null) {
                Item it = new Item();
                it.pkg = app.cn.getPackageName();
                it.cls = app.cn.getClassName();
                it.id = Store.nextId(this);
                it.container = Item.DOCK;
                it.page = p;
                it.x = f[0];
                it.y = 0;
                items.add(it);
                Store.save(this, items);
                dockPage = p;
                closeDrawer(true);
                rebuild();
                Toast.makeText(this, app.label + " pinned to the dock", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        Toast.makeText(this, "Unable to pin, dock is full", Toast.LENGTH_SHORT).show();
    }

    private void putOnHome(AppInfo app) {
        Item it = new Item();
        it.pkg = app.cn.getPackageName();
        it.cls = app.cn.getClassName();
        int start = ws.nearestPage();
        for (int k = 0; k < ws.getPageCount(); k++) {
            int p = (start + k) % ws.getPageCount();
            int[] f = Store.nearestFree(items, Item.HOME, p, 0, 0, 1, 1, look.cols, look.rows, null);
            if (f != null) {
                it.id = Store.nextId(this);
                it.page = p;
                it.x = f[0];
                it.y = f[1];
                items.add(it);
                Store.save(this, items);
                closeDrawer(true);
                rebuild();
                ws.snapTo(p);
                return;
            }
        }
        Toast.makeText(this, "No room on the home screen pages.", Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- page previews (edit mode)

    private void enterEditMode() {
        if (editMode || drag != null) {
            return;
        }
        editMode = true;
        closeFavs();
        favHandle.animate().alpha(0f).setDuration(150).start();
        favPanel.animate().alpha(0f).setDuration(150).start();
        ws.setEditMode(true);
        ws.setPivotX(ws.getWidth() / 2f);
        ws.setPivotY(ws.getHeight() / 2f);
        showTray();
        dockPanel.animate().alpha(0.25f).setDuration(200).start();
        updateEditLabel();
        Haptics.play(this, Haptics.MENU);
    }

    private void exitEditMode() {
        if (!editMode) {
            return;
        }
        editMode = false;
        favHandle.animate().alpha(1f).setDuration(200).start();
        favPanel.animate().alpha(1f).setDuration(200).start();
        ws.setEditMode(false);
        ws.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(200).start();
        dockPanel.animate().alpha(1f).setDuration(200).start();
        hideTray();
    }

    /** Slides the tray up and tucks the shrunken pages above it. */
    private void showTray() {
        editBar.setVisibility(View.VISIBLE);
        editBar.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1, root.getWidth()), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = editBar.getMeasuredHeight();
        editBar.animate().cancel();
        editBar.setTranslationY(h);
        editBar.animate().translationY(0f).setDuration(240)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        float scale = 0.7f;
        float scaledBottom = ws.getTop() + ws.getHeight() / 2f + scale * ws.getHeight() / 2f;
        float trayTop = root.getHeight() - h;
        float shift = Math.min(0f, trayTop - 10 * density - scaledBottom);
        ws.animate().scaleX(scale).scaleY(scale).translationY(shift).setDuration(240).start();
    }

    private void hideTray() {
        editBar.animate().cancel();
        editBar.animate().translationY(editBar.getHeight()).setDuration(200).withEndAction(() -> {
            if (!editMode) {
                editBar.setVisibility(View.GONE);
            }
        }).start();
    }

    private void updateEditLabel() {
        editLabel.setText("Page " + (ws.nearestPage() + 1) + " of " + ws.getPageCount());
    }

    private void addPage() {
        int keep = ws.nearestPage();
        Store.setPages(this, ws.getPageCount() + 1);
        rebuild();
        ws.setPageNow(keep);
        ws.snapTo(ws.getPageCount() - 1);
        updateEditLabel();
    }

    private void confirmRemovePage() {
        final int page = ws.nearestPage();
        if (ws.getPageCount() <= 1) {
            Toast.makeText(this, "A home screen needs at least one page.", Toast.LENGTH_SHORT).show();
            return;
        }
        int n = 0;
        for (Item it : items) {
            if (it.container == Item.HOME && it.page == page) {
                n++;
            }
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Remove page " + (page + 1) + "?")
                .setMessage(n == 0 ? "This page is empty."
                        : "The " + n + " icon" + (n == 1 ? "" : "s") + " and widget(s) on this page will be removed too.")
                .setPositiveButton("Remove", (dd, w) -> removePage(page))
                .setNegativeButton("Cancel", null).show();
    }

    private boolean pageIsEmpty(int page) {
        for (Item it : items) {
            if (it.container == Item.HOME && it.page == page) {
                return false;
            }
        }
        return true;
    }

    private void removePage(int page) {
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i);
            if (it.container == Item.HOME && it.page == page) {
                if (it.isWidget()) {
                    try {
                        host.deleteAppWidgetId(it.widgetId);
                    } catch (RuntimeException ignored) {
                        // already gone
                    }
                }
                items.remove(i);
            }
        }
        for (Item it : items) {
            if (it.container == Item.HOME && it.page > page) {
                it.page--;
            }
        }
        Store.setPages(this, Math.max(1, ws.getPageCount() - 1));
        Store.save(this, items);
        restorePage = Math.max(0, page - 1);
        ws.removeAllViews();
        rebuild();
        updateEditLabel();
    }

    // ---------------------------------------------------------------- drawer

    private void openDrawer() {
        if (drawerOpen || drag != null) {
            return;
        }
        closeFavs();
        drawerOpen = true;
        Haptics.play(this, Haptics.DRAWER);
        drawer.setVisibility(View.VISIBLE);
        drawer.setTranslationY(root.getHeight());
        drawer.animate().translationY(0).setDuration(240).withLayer().start();
        homeVisible(false, true);
        setBlur(true);
    }

    private void closeDrawer(boolean instant) {
        if (!drawerOpen) {
            return;
        }
        drawerOpen = false;
        drawer.closeFolder(false);
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(drawer.getWindowToken(), 0);
        }
        drawer.resetView();
        setBlur(false);
        homeVisible(true, !instant);
        if (instant) {
            drawer.animate().cancel();
            drawer.setVisibility(View.GONE);
            return;
        }
        drawer.animate().translationY(root.getHeight()).setDuration(220).withLayer()
                .withEndAction(() -> {
                    if (!drawerOpen) {
                        drawer.setVisibility(View.GONE);
                    }
                }).start();
    }

    /** The desktop fades out under the drawer, so only the wallpaper shows behind it. */
    private void homeVisible(boolean show, boolean animate) {
        float a = show ? 1f : 0f;
        View[] parts = {ws, dots, dockPanel, favHandle, favPanel};
        for (View v : parts) {
            v.animate().cancel();
            if (animate) {
                v.animate().alpha(a).setDuration(200).withLayer().start();
            } else {
                v.setAlpha(a);
            }
        }
    }

    private void setBlur(boolean on) {
        if (Build.VERSION.SDK_INT < 31 || look == null || !look.blur) {
            return;
        }
        try {
            int dp = LPrefs.clamp(LPrefs.get(this).getInt(LPrefs.K_BLUR_DP, 32), 0, 100);
            getWindow().setBackgroundBlurRadius(on ? Math.round(dp * density) : 0);
        } catch (RuntimeException ignored) {
            // blur is a bonus; some devices do not support it
        }
    }

    // ---------------------------------------------------------------- widgets

    private void addWidget(AppWidgetProviderInfo info) {
        int id = host.allocateAppWidgetId();
        if (widgetMgr.bindAppWidgetIdIfAllowed(id, info.provider)) {
            configureOrAdd(id, info);
        } else {
            pendingWidgetId = id;
            Intent i = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND);
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider);
            try {
                startActivityForResult(i, REQ_BIND);
            } catch (RuntimeException e) {
                host.deleteAppWidgetId(id);
                replacing = null;
                Toast.makeText(this, "Android would not allow that widget.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /** A widget that another app asked us to add (see PinWidgetActivity): it is bound already, so only place it. */
    private boolean takePinnedWidget() {
        android.content.SharedPreferences p = LPrefs.get(this);
        int id = p.getInt(PinWidgetActivity.K_PENDING, -1);
        if (id < 0 || ws == null || look == null) {
            return false;
        }
        p.edit().remove(PinWidgetActivity.K_PENDING).commit();
        DebugLog.add(this, "pin: placing widget " + id, null);
        if (drawerOpen) {
            closeDrawer(false);
        }
        replacing = null;
        ws.post(() -> {
            try {
                placeWidget(id);
            } catch (RuntimeException e) {
                DebugLog.add(this, "pin: placing widget " + id + " failed", e);
                Toast.makeText(this, "That widget could not be placed.", Toast.LENGTH_LONG).show();
            }
        });
        return true;
    }

    private void configureOrAdd(int id, AppWidgetProviderInfo info) {
        if (info.configure != null) {
            pendingWidgetId = id;
            try {
                host.startAppWidgetConfigureActivityForResult(this, id, 0, REQ_CONFIGURE, null);
                return;
            } catch (RuntimeException e) {
                // fall through: add it without configuring
            }
        }
        placeWidget(id);
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (Lock.onResult(req, result)) {
            return;
        }
        if (req == REQ_ICON_PIC) {
            AppInfo app = pendingIconApp;
            pendingIconApp = null;
            if (result == RESULT_OK && data != null && data.getData() != null && app != null) {
                String name = Tweaks.savePicture(this, data.getData());
                if (name == null) {
                    Toast.makeText(this, "That picture could not be read.", Toast.LENGTH_LONG).show();
                } else {
                    Tweaks.setIcon(this, app.cn, "file:" + name);
                    refreshApps();
                }
            }
            return;
        }
        if (req == REQ_RECONFIGURE) {
            rebuild();
            return;
        }
        if (req == REQ_FIRST_IMPORT || req == REQ_FIRST_NOVA) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                String msg = null;
                try {
                    if (req == REQ_FIRST_IMPORT) {
                        try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) {
                            Backup.restore(this, in);
                        }
                    } else {
                        msg = NovaImport.run(this, data.getData());
                        LPrefs.get(this).edit().putBoolean(LPrefs.K_FIRST_ASKED, true).commit();
                    }
                    if (firstRun != null) {
                        firstRun.dismiss();
                        firstRun = null;
                    }
                    reloadApps();
                    items = Store.load(this);
                    purgeMissing();
                    rebuild();
                    if (msg != null) {
                        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                                .setTitle("Nova import").setMessage(msg).setPositiveButton("OK", null).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "That did not work: " + (e.getMessage() == null
                            ? e.getClass().getSimpleName() : e.getMessage()), Toast.LENGTH_LONG).show();
                }
            }
            return;
        }
        if (req == REQ_BIND || req == REQ_CONFIGURE) {
            int id = pendingWidgetId;
            pendingWidgetId = -1;
            if (data != null) {
                id = data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            }
            if (id < 0) {
                replacing = null;
                return;
            }
            if (result != RESULT_OK) {
                replacing = null;
                host.deleteAppWidgetId(id);
                return;
            }
            AppWidgetProviderInfo info = widgetMgr.getAppWidgetInfo(id);
            if (info == null) {
                host.deleteAppWidgetId(id);
            } else if (req == REQ_BIND) {
                configureOrAdd(id, info);
            } else {
                placeWidget(id);
            }
        }
    }

    private void placeWidget(int id) {
        AppWidgetProviderInfo info = widgetMgr.getAppWidgetInfo(id);
        if (info == null) {
            DebugLog.add(this, "widget " + id + ": Android has no widget bound to it", null);
            Toast.makeText(this, "Android did not give the launcher that widget.", Toast.LENGTH_LONG).show();
            host.deleteAppWidgetId(id);
            return;
        }
        float cw = (getResources().getDisplayMetrics().widthPixels) / (float) look.cols;
        float ch = (ws.getHeight() > 0 ? ws.getHeight() : getResources().getDisplayMetrics().heightPixels * 0.7f)
                / (float) look.rows;
        // Android's own rule for a widget's size in cells: n cells are 70n - 30 dp. Pinnacle's cells are larger
        // than most launchers', so dividing the minimum size by the cell size here made widgets too small.
        float dens = getResources().getDisplayMetrics().density;
        int sx = Math.max(1, (int) Math.ceil((info.minWidth / dens + 30) / 70f));
        int sy = Math.max(1, (int) Math.ceil((info.minHeight / dens + 30) / 70f));
        if (Build.VERSION.SDK_INT >= 31 && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            // A widget's cells are meant for a typical grid: 5 columns, rows about 100 dp tall. Pinnacle's grid can be much
            // finer (9 columns or more), so the wanted cells are turned into the same share of the screen here.
            sx = Math.max(1, Math.round(info.targetCellWidth * look.cols / 5f));
            sy = Math.max(1, Math.round(info.targetCellHeight * 100 * dens / ch));
        }
        // never narrower or shorter than the widget's own minimum size
        sx = Math.max(sx, (int) Math.ceil(info.minWidth / cw - 0.05f));
        sy = Math.max(sy, (int) Math.ceil(info.minHeight / ch - 0.05f));
        sx = Math.min(sx, look.cols);
        sy = Math.min(sy, look.rows);
        Item it = new Item();
        it.id = Store.nextId(this);
        it.type = Item.WIDGET;
        it.widgetId = id;
        it.spanX = sx;
        it.spanY = sy;
        it.container = Item.HOME;
        if (replacing != null && items.contains(replacing)) {
            Item m = replacing;
            replacing = null;
            items.remove(m);
            it.spanX = m.spanX;
            it.spanY = m.spanY;
            it.page = m.page;
            it.x = m.x;
            it.y = m.y;
            items.add(it);
            Store.save(this, items);
            restorePage = it.page;
            rebuild();
            return;
        }
        replacing = null;
        DebugLog.add(this, "widget " + id + ": wants " + sx + " x " + sy + " cells (min " + info.minWidth + " x "
                + info.minHeight + " px, target " + (Build.VERSION.SDK_INT >= 31 ? info.targetCellWidth + " x "
                + info.targetCellHeight : "-") + ", cell " + Math.round(cw) + " x " + Math.round(ch) + " px)", null);
        // narrower is allowed on the page you are looking at, down to the widget's own smallest width
        int minSx = Math.max(1, Math.min(sx, (int) Math.ceil(Math.max(info.minResizeWidth, 1) / cw)));
        int start = ws.nearestPage();
        int total = Math.max(ws.getPageCount(), 1);
        for (int k = 0; k <= total + 2; k++) {
            int p = (start + k) % Math.max(1, total + 3);
            int[] f = null;
            for (int w = sx; f == null && w >= (k == 0 ? minSx : sx); w--) {
                f = firstFreeBelow(p, w, sy);
                if (f != null) {
                    it.spanX = w;
                }
            }
            if (f != null) {
                it.page = p;
                it.x = f[0];
                it.y = f[1];
                items.add(it);
                Store.save(this, items);
                restorePage = p;
                rebuild();
                ws.snapTo(p);
                DebugLog.add(this, "widget " + id + ": placed on page " + (p + 1) + " at " + f[0] + "," + f[1] + ", " + sx + " x " + sy, null);
                return;
            }
        }
        DebugLog.add(this, "widget " + id + ": no free space of " + sx + " x " + sy, null);
        host.deleteAppWidgetId(id);
        Toast.makeText(this, "No room for that widget.", Toast.LENGTH_SHORT).show();
    }

    /**
     * Where a new widget goes on a page: the first free spot under everything already there, left to right; if the
     * space under them is full, the free spot nearest the top-left. Null if the page has no room.
     */
    private int[] firstFreeBelow(int page, int sx, int sy) {
        int below = 0;
        for (Item i : items) {
            if (i.container == Item.HOME && i.page == page) {
                below = Math.max(below, i.y + i.spanY);
            }
        }
        for (int y = below; y + sy <= look.rows; y++) {
            for (int x = 0; x + sx <= look.cols; x++) {
                if (Store.fits(items, Item.HOME, page, x, y, sx, sy, look.cols, look.rows, null)) {
                    return new int[]{x, y};
                }
            }
        }
        return Store.nearestFree(items, Item.HOME, page, 0, 0, sx, sy, look.cols, look.rows, null);
    }

    private void pickUpWidget(LauncherWidgetHostView v) {
        Object tag = v.getTag();
        if (!(tag instanceof Item)) {
            return;
        }
        if (LPrefs.get(this).getBoolean(LPrefs.K_WIDGETS_LOCK, false)) {
            ws.cancelGestures();
            showWidgetMenu((Item) tag);       // locked: a hold never drags, it only offers the menu
            return;
        }
        Bitmap snap = Bitmap.createBitmap(Math.max(1, v.getWidth()), Math.max(1, v.getHeight()), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(snap));
        v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        startDrag((Item) tag, false, snap, false);
    }

    // ---------------------------------------------------------------- dragging

    private void startDrag(Item it, boolean isNew, Bitmap picture, boolean fromDrawer) {
        ws.cancelGestures();
        Drag d = new Drag();
        d.item = it;
        d.isNew = isNew;
        d.fromDrawer = fromDrawer;
        d.startX = rawX;
        d.startY = rawY;
        d.ghost = new ImageView(this);
        d.ghost.setImageBitmap(picture);
        d.ghost.setAlpha(0.9f);
        d.ghost.setTag("ghost");
        d.ghost.setScaleType(ImageView.ScaleType.FIT_CENTER);
        boolean big = it.isWidget() || it.isPlaceholder();
        int w = big ? picture.getWidth() : Math.round(picture.getWidth() * 1.15f);
        int h = big ? picture.getHeight() : Math.round(picture.getHeight() * 1.15f);
        root.addView(d.ghost, new FrameLayout.LayoutParams(w, h));
        int sw0 = getResources().getDisplayMetrics().widthPixels;
        if (big && w > sw0 * 0.5f) {
            float sc = sw0 * 0.5f / w;     // a big widget is shown smaller so the page underneath stays visible
            d.ghost.setScaleX(sc);
            d.ghost.setScaleY(sc);
        }
        drag = d;
        performHaptic();
        moveGhost();
        // the picked-up item leaves its old spot
        if (!isNew) {
            handler.post(this::rebuild);
        }
        if (!fromDrawer) {
            showDropBar();
        }
    }

    private void showDropBar() {
        Item it = drag.item;
        dropBar.setVisibility(View.VISIBLE);
        dropRemove.setVisibility(drag.isNew ? View.GONE : View.VISIBLE);
        dropInfo.setVisibility(it.isApp() ? View.VISIBLE : View.GONE);
        dropUninstall.setVisibility(it.isApp() ? View.VISIBLE : View.GONE);
    }

    private void performHaptic() {
        root.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
    }

    private void moveGhost() {
        if (drag == null) {
            return;
        }
        View g = drag.ghost;
        int w = g.getLayoutParams().width;
        int h = g.getLayoutParams().height;
        g.setTranslationX(rawX - w / 2f);
        g.setTranslationY(rawY - h / 2f - 24 * density);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        rawX = ev.getRawX();
        rawY = ev.getRawY();
        if (drag != null && ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            cancelDrag();     // a drag that never got its finger-up must not trap the screen
        }
        if (drag == null) {
            widgetHold(ev);
            if (holdFired) {
                // a hold was recognised (and opened the widget menu instead of a drag): the rest of this touch is spent
                if (!holdCancelSent) {
                    holdCancelSent = true;
                    MotionEvent c = MotionEvent.obtain(ev);
                    c.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(c);
                    c.recycle();
                }
                return true;
            }
            if (!drawerOpen && !editMode && twoFingers(ev)) {
                return true;
            }
            return super.dispatchTouchEvent(ev);
        }
        if (!drag.cancelSent) {
            drag.cancelSent = true;
            MotionEvent c = MotionEvent.obtain(ev);
            c.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(c);
            c.recycle();
        }
        try {
            handleDragEvent(ev);
        } catch (RuntimeException e) {
            Toast.makeText(this, "Drag problem: " + e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : " - " + e.getMessage()), Toast.LENGTH_LONG).show();
            try {
                cancelDrag();
            } catch (RuntimeException ignored) {
                drag = null;
            }
        }
        return true;
    }

    private void handleDragEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (drag.fromDrawer && !drag.drawerClosed
                        && Math.hypot(rawX - drag.startX, rawY - drag.startY) > 12 * density) {
                    // the finger has moved: the drawer gets out of the way and the icon goes to the desktop
                    drag.drawerClosed = true;
                    closeDrawer(true);
                    showDropBar();
                }
                moveGhost();
                if (!drag.fromDrawer || drag.drawerClosed) {
                    updateTargets();
                }
                break;
            case MotionEvent.ACTION_UP:
                finishDrag();
                break;
            case MotionEvent.ACTION_CANCEL:
                cancelDrag();
                break;
            default:
                break;
        }
    }

    /**
     * Times how long a finger rests on a widget. This watches every touch here, not inside the widget: a widget that
     * does not use touches never gets the move or cancel events once the home screen starts a page swipe, so its own
     * timer could not be stopped and the widget was picked up in the middle of a swipe.
     */
    private void widgetHold(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            holdFired = false;
            holdView = null;
            root.removeCallbacks(holdFire);
            if (drawerOpen || editMode || resizing != null || ws == null || ws.getPageCount() == 0) {
                return;
            }
            View page = ws.pageView(ws.nearestPage());
            if (page instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) page;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View v = g.getChildAt(i);
                    if (v instanceof LauncherWidgetHostView && over(v, ev.getRawX(), ev.getRawY())) {
                        holdView = (LauncherWidgetHostView) v;
                        break;
                    }
                }
            }
            if (holdView != null) {
                holdX = ev.getRawX();
                holdY = ev.getRawY();
                int ms = LPrefs.clamp(LPrefs.get(this).getInt(LPrefs.K_WIDGET_HOLD, 1000), 1000, 3000);
                root.postDelayed(holdFire, ms);
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            // a finger that drifts even a little is a swipe, not a hold
            float slop = Math.min(android.view.ViewConfiguration.get(this).getScaledTouchSlop(), 4 * density);
            if (holdView != null && (Math.abs(ev.getRawX() - holdX) > slop || Math.abs(ev.getRawY() - holdY) > slop)) {
                root.removeCallbacks(holdFire);
                holdView = null;
            }
        } else if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_UP
                || action == MotionEvent.ACTION_CANCEL) {
            root.removeCallbacks(holdFire);
            holdView = null;
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                holdFired = false;
            }
        }
    }

    private static float angleOf(MotionEvent ev) {
        return (float) Math.toDegrees(Math.atan2(ev.getY(1) - ev.getY(0), ev.getX(1) - ev.getX(0)));
    }

    private boolean twoActive;

    private boolean anyTwoFingerGesture() {
        for (String id : new String[]{"two_up", "two_down", "pinch_in", "pinch_out", "rot_ccw", "rot_cw"}) {
            if (!"none".equals(GestureMap.get(this, id))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Two-finger gestures on the desktop: swipe up / down, pinch in / out and rotating. As soon as a second finger
     * lands, the first finger's one-finger swipe (which would open the drawer or the notifications) is cancelled and
     * the rest of the touch belongs to this method.
     */
    private boolean twoFingers(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            twoFingerDone = false;
            twoActive = false;
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN && ev.getPointerCount() == 2 && !twoActive
                && anyTwoFingerGesture()) {
            twoActive = true;
            twoFingerDone = false;
            pinchStart = (float) Math.hypot(ev.getX(0) - ev.getX(1), ev.getY(0) - ev.getY(1));
            twoStartY = (ev.getY(0) + ev.getY(1)) / 2f;
            twoStartAngle = angleOf(ev);
            MotionEvent c = MotionEvent.obtain(ev);
            c.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(c);          // ends the one-finger swipe and any press in progress
            c.recycle();
            return true;
        }
        if (!twoActive) {
            return false;
        }
        if (action == MotionEvent.ACTION_MOVE && ev.getPointerCount() >= 2 && !twoFingerDone) {
            float dist = (float) Math.hypot(ev.getX(0) - ev.getX(1), ev.getY(0) - ev.getY(1));
            float midY = (ev.getY(0) + ev.getY(1)) / 2f;
            float rot = angleOf(ev) - twoStartAngle;
            while (rot > 180) {
                rot -= 360;
            }
            while (rot < -180) {
                rot += 360;
            }
            float grow = dist - pinchStart;
            float rise = twoStartY - midY;
            String id = null;
            if (pinchStart > 0 && Math.abs(rot) > 28 && Math.abs(grow) < 70 * density) {
                id = rot > 0 ? "rot_cw" : "rot_ccw";      // the screen's y axis points down, so positive is clockwise
            } else if (pinchStart > 0 && dist > pinchStart * 1.4f && grow > 60 * density) {
                id = "pinch_out";
            } else if (pinchStart > 0 && dist < pinchStart * 0.7f && -grow > 60 * density) {
                id = "pinch_in";
            } else if (Math.abs(grow) < 70 * density && Math.abs(rot) < 25) {
                if (rise > 80 * density) {
                    id = "two_up";
                } else if (-rise > 80 * density) {
                    id = "two_down";
                }
            }
            String act = id == null ? "none" : GestureMap.get(this, id);
            if (!"none".equals(act)) {
                twoFingerDone = true;
                performHaptic();
                perform(act);
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            twoActive = false;
            twoFingerDone = false;
        }
        return true;   // the rest of this touch belongs to the gestures
    }

    // ---------------------------------------------------------------- gesture actions

    private int defaultPage() {
        int want = LPrefs.get(this).getInt(LPrefs.K_DEFAULT_PAGE, 1) - 1;
        return LPrefs.clamp(want, 0, Math.max(0, ws.getPageCount() - 1));
    }

    private void toggleDock() {
        dockOff = !dockOff;
        applyInsets();
    }

    private void toggleStatusBar() {
        barHidden = !barHidden;
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController wc = getWindow().getInsetsController();
            if (wc != null) {
                if (barHidden) {
                    wc.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    wc.hide(android.view.WindowInsets.Type.statusBars());
                } else {
                    wc.show(android.view.WindowInsets.Type.statusBars());
                }
            }
        } else {
            View dv = getWindow().getDecorView();
            int f = dv.getSystemUiVisibility();
            dv.setSystemUiVisibility(barHidden ? f | View.SYSTEM_UI_FLAG_FULLSCREEN : f & ~View.SYSTEM_UI_FLAG_FULLSCREEN);
        }
    }

    /** Runs the action chosen for a gesture (see GestureMap for how actions are written). */
    void perform(String action) {
        if (action == null || "none".equals(action) || look == null) {
            return;
        }
        try {
            if (action.startsWith("app:")) {
                String s = action.substring(4);
                int i = s.indexOf('/');
                if (i > 0) {
                    startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            .setComponent(new ComponentName(s.substring(0, i), s.substring(i + 1)))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                }
                return;
            }
            if (action.startsWith("short:")) {
                String s = action.substring(6);
                int i = s.indexOf('\n');
                Intent in = Intent.parseUri(s.substring(i + 1), 0);
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(in);
                return;
            }
        } catch (Exception e) {
            Toast.makeText(this, "That gesture could not open its app or shortcut.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!action.startsWith("nova:")) {
            return;
        }
        String id = action.substring(5);
        if (id.startsWith("jump:")) {
            try {
                int n = Integer.parseInt(id.substring(5)) - 1;
                if (!drawerOpen && !editMode) {
                    ws.snapTo(LPrefs.clamp(n, 0, Math.max(0, ws.getPageCount() - 1)));
                }
            } catch (NumberFormatException ignored) {
                // a damaged setting does nothing
            }
            return;
        }
        switch (id) {
            case "drawer":
                if (!editMode) {
                    openDrawer();
                }
                break;
            case "notifications":
                Haptics.play(this, Haptics.NOTIF);
                Gestures.notifications(this);
                break;
            case "quick":
                Gestures.quickSettings(this);
                break;
            case "recents":
                Gestures.recents(this);
                break;
            case "lock":
                Gestures.lockScreen(this);
                break;
            case "search":
                if (!editMode) {
                    openDrawer();
                    drawer.openSearch();
                }
                break;
            case "assistant":
                Gestures.assistant(this);
                break;
            case "statusbar":
                toggleStatusBar();
                break;
            case "dock":
                toggleDock();
                break;
            case "defpage":
                if (!drawerOpen && !editMode) {
                    ws.snapTo(defaultPage());
                }
                break;
            case "previews":
                if (!drawerOpen && !editMode) {
                    enterEditMode();
                }
                break;
            case "settings":
                startActivity(new Intent(this, SettingsActivity.class));
                break;
            case "power":
                Gestures.powerMenu(this);
                break;
            case "screenshot":
                Gestures.screenshot(this);
                break;
            case "favs":
                if (!editMode) {
                    openFavs();
                }
                break;
            default:
                break;
        }
    }

    private boolean over(View v, float x, float y) {
        if (v.getVisibility() != View.VISIBLE) {
            return false;
        }
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        return new Rect(loc[0], loc[1], loc[0] + v.getWidth(), loc[1] + v.getHeight()).contains(Math.round(x), Math.round(y));
    }

    private void updateTargets() {
        if (drag == null) {
            return;
        }
        dropRemove.setAlpha(over(dropRemove, rawX, rawY) ? 1f : 0.7f);
        dropInfo.setAlpha(over(dropInfo, rawX, rawY) ? 1f : 0.7f);
        dropUninstall.setAlpha(over(dropUninstall, rawX, rawY) ? 1f : 0.7f);

        for (int i = 0; i < ws.getPageCount(); i++) {
            ((CellLayout) ws.pageView(i)).clearHighlight();
        }
        clearDockHighlights();

        // holding the icon at a side edge turns the page
        int w = getResources().getDisplayMetrics().widthPixels;
        int dir = rawX < 36 * density ? -1 : rawX > w - 36 * density ? 1 : 0;
        long now = System.currentTimeMillis();
        if (dir != drag.hoverDir) {
            drag.hoverDir = dir;
            drag.hoverSince = now;
        } else if (dir != 0 && now - drag.hoverSince > 650) {
            drag.hoverSince = now;
            if (drag.item.isApp() && over(dockPanel, rawX, rawY)) {
                int dc = dockWs.nearestPage();
                if (dir < 0 && dc > 0) {
                    dockWs.snapTo(dc - 1);
                } else if (dir > 0 && dc < dockWs.getPageCount() - 1) {
                    dockWs.snapTo(dc + 1);
                }
                return;
            }
            int cur = ws.nearestPage();
            if (dir < 0 && cur > 0) {
                ws.snapTo(cur - 1);
            } else if (dir > 0 && cur < ws.getPageCount() - 1) {
                ws.snapTo(cur + 1);
            } else if (dir > 0 && !pageIsEmpty(cur)) {
                Store.setPages(this, ws.getPageCount() + 1);
                int keep = cur;
                rebuild();
                ws.setPageNow(keep);
                ws.snapTo(keep + 1);
            }
            return;
        }
        int[] spot = targetSpot();
        if (spot != null) {
            CellLayout layout = spot[0] == Item.DOCK ? dockLayout(spot[1]) : (CellLayout) ws.pageView(spot[1]);
            layout.setHighlight(spot[2], spot[3], drag.item.spanX, drag.item.spanY);
        }
    }

    /** Where the dragged item would land: {container, page, x, y}, or null if nowhere. */
    private int[] targetSpot() {
        Item it = drag.item;
        boolean dock = it.isApp() && over(dockPanel, rawX, rawY);
        CellLayout layout;
        int page = ws.nearestPage();
        if (dock) {
            page = dockWs.nearestPage();
            layout = dockLayout(page);
        } else {
            if (page < 0 || page >= ws.getPageCount()) {
                return null;
            }
            layout = (CellLayout) ws.pageView(page);
        }
        if (layout.getWidth() == 0) {
            return null;
        }
        int[] loc = new int[2];
        layout.getLocationOnScreen(loc);
        int sx = it.spanX;
        int sy = it.spanY;
        int cx = (int) ((rawX - loc[0]) / layout.cellW()) - sx / 2;
        int cy = (int) ((rawY - 24 * density - loc[1]) / layout.cellH()) - sy / 2;
        cx = Math.max(0, Math.min(layout.cols - sx, cx));
        cy = Math.max(0, Math.min(layout.rows - sy, cy));
        int container = dock ? Item.DOCK : Item.HOME;
        if (!dock && it.isApp() && sx == 1 && sy == 1) {
            float fx = (rawX - loc[0]) / layout.cellW();
            fx -= (float) Math.floor(fx);
            if (fx > 0.25f && fx < 0.75f) {
                int ox = (int) ((rawX - loc[0]) / layout.cellW());
                int oy = dock ? 0 : (int) ((rawY - 24 * density - loc[1]) / layout.cellH());
                for (Item o : items) {
                    if (o != it && (o.isApp() || o.isFolder()) && o.container == container
                            && (dock || o.page == page) && o.x == ox && o.y == oy) {
                        return new int[]{container, page, ox, oy, 1};
                    }
                }
            }
        }
        if (dock) {
            return new int[]{Item.DOCK, page, cx, 0};   // the slot under the finger; occupants swap
        }
        int[] f = Store.nearestFree(items, container, page, cx, cy, sx, sy, layout.cols, layout.rows, it);
        if (f == null) {
            return null;
        }
        return new int[]{container, page, f[0], f[1]};
    }

    private void removeStrayGhosts() {
        for (int i = root.getChildCount() - 1; i >= 0; i--) {
            if ("ghost".equals(root.getChildAt(i).getTag())) {
                root.removeViewAt(i);
            }
        }
    }

    private void endDragVisuals() {
        removeStrayGhosts();
        dropBar.setVisibility(View.GONE);
        for (int i = 0; i < ws.getPageCount(); i++) {
            ((CellLayout) ws.pageView(i)).clearHighlight();
        }
        clearDockHighlights();
    }

    private void cancelDrag() {
        Drag d = drag;
        if (d == null) {
            return;
        }
        endDragVisuals();
        drag = null;
        rebuild();
    }

    private void finishDrag() {
        final Drag d = drag;
        if (d == null) {
            return;
        }
        final Item it = d.item;
        if (d.fromDrawer && !d.drawerClosed
                && Math.hypot(rawX - d.startX, rawY - d.startY) <= 12 * density) {
            endDragVisuals();
            drag = null;
            showAppMenu(new AppInfo(Catalog.labelOf(this, it.pkg, it.cls), new ComponentName(it.pkg, it.cls)));
            return;
        }
        if (!d.fromDrawer && !d.isNew && (it.isWidget() || it.isPlaceholder())
                && Math.hypot(rawX - d.startX, rawY - d.startY) <= 12 * density) {
            endDragVisuals();
            drag = null;
            rebuild();
            showWidgetMenu(it);
            return;
        }
        if (!d.isNew && over(dropRemove, rawX, rawY)) {
            endDragVisuals();
            drag = null;
            removeItem(it);
            return;
        }
        if (it.isApp() && over(dropInfo, rawX, rawY)) {
            endDragVisuals();
            drag = null;
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + it.pkg))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            rebuild();
            return;
        }
        if (it.isApp() && over(dropUninstall, rawX, rawY)) {
            endDragVisuals();
            drag = null;
            try {
                startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + it.pkg))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (RuntimeException e) {
                Toast.makeText(this, "That app cannot be uninstalled here.", Toast.LENGTH_SHORT).show();
            }
            rebuild();
            return;
        }
        int[] spot = targetSpot();
        endDragVisuals();
        drag = null;
        if (spot == null) {
            Toast.makeText(this, "No room there.", Toast.LENGTH_SHORT).show();
            rebuild();
            return;
        }
        if (spot.length > 4 && spot[4] == 1) {
            for (Item o : items) {
                if (o != it && (o.isApp() || o.isFolder()) && o.container == spot[0]
                        && (spot[0] == Item.DOCK || o.page == spot[1]) && o.x == spot[2] && o.y == spot[3]) {
                    mergeInto(o, it, d.isNew);
                    return;
                }
            }
        }
        if (spot[0] == Item.DOCK) {
            Item occupant = null;
            for (Item o : items) {
                if (o != it && o.container == Item.DOCK && o.page == spot[1] && o.x == spot[2]) {
                    occupant = o;
                    break;
                }
            }
            if (occupant != null) {
                if (!d.isNew && it.container == Item.DOCK) {
                    occupant.x = it.x;              // swap places
                    occupant.page = it.page;
                } else {
                    int[] f = Store.nearestFree(items, Item.DOCK, spot[1], spot[2], 0, 1, 1, look.dock, 1, it);
                    if (f == null) {
                        Toast.makeText(this, "The dock is full.", Toast.LENGTH_SHORT).show();
                        rebuild();
                        return;
                    }
                    occupant.x = f[0];
                }
            }
        }
        it.container = spot[0];
        it.page = spot[1];
        it.x = spot[2];
        it.y = spot[3];
        if (d.isNew) {
            it.id = Store.nextId(this);
            items.add(it);
        }
        restorePage = it.page;
        Store.save(this, items);
        // an emptied last page that is no longer needed goes away
        trimEmptyTrailingPages();
        rebuild();
    }

    private void trimEmptyTrailingPages() {
        int pages = Store.pages(this);
        while (pages > 1 && pageIsEmpty(pages - 1)) {
            pages--;
        }
        Store.setPages(this, pages);
    }

    private void removeItem(Item it) {
        items.remove(it);
        if (it.isWidget()) {
            try {
                host.deleteAppWidgetId(it.widgetId);
            } catch (RuntimeException ignored) {
                // already deleted
            }
        }
        Store.save(this, items);
        trimEmptyTrailingPages();
        rebuild();
    }
}
