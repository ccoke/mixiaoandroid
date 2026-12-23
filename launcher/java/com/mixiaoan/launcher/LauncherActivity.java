package com.mixiaoan.launcher;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LauncherActivity extends Activity {
    private static final String PREFS = "mixiaoan_launcher";
    private static final String KEY_THEME = "theme_mode";
    private static final String THEME_SYSTEM = "system";
    private static final String THEME_LIGHT = "light";
    private static final String THEME_DARK = "dark";

    private static final String WEBSITE_URL = "https://mixiaoan.itcp.site";
    private static final String GITHUB_URL = "https://github.com/ccoke/mixiaoandroid";

    private SharedPreferences prefs;
    private Palette palette;
    private boolean darkTheme;

    private FrameLayout root;
    private LinearLayout main;
    private TextView clockView;
    private TextView dateView;
    private TextView appCountView;
    private GridView gridView;
    private AppListAdapter adapter;
    private FrameLayout overlayHost;
    private WebView webView;

    private Handler handler;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("M月d日 EEEE", Locale.CHINA);

    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            updateClock();
            if (handler != null) {
                handler.postDelayed(this, 1000 - (System.currentTimeMillis() % 1000));
            }
        }
    };

    private boolean receiverRegistered;

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reloadApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        darkTheme = resolveDarkTheme();
        palette = Palette.of(darkTheme);
        handler = new Handler(Looper.getMainLooper());
        configureWindow();
        buildUi();
        applySystemBars();
        updateClock();
    }

    private boolean resolveDarkTheme() {
        String mode = prefs.getString(KEY_THEME, THEME_SYSTEM);
        if (THEME_DARK.equals(mode)) {
            return true;
        }
        if (THEME_LIGHT.equals(mode)) {
            return false;
        }
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    private void configureWindow() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(palette.bgBottom);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        window.setBackgroundDrawable(new HomeBackgroundDrawable(palette));
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        }
    }

    private void applySystemBars() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(darkTheme ? 0 : light, light);
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.statusBars());
            }
        } else {
            View decor = window.getDecorView();
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_FULLSCREEN;
            if (!darkTheme) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackground(new HomeBackgroundDrawable(palette));

        main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        final int basePadH = Ui.dp(this, 24);
        final int basePadV = Ui.dp(this, 14);
        main.setPadding(basePadH, basePadV, basePadH, basePadV);
        main.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                int top;
                int bottom;
                if (Build.VERSION.SDK_INT >= 30) {
                    Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    top = bars.top;
                    bottom = bars.bottom;
                } else {
                    top = insets.getSystemWindowInsetTop();
                    bottom = insets.getSystemWindowInsetBottom();
                }
                view.setPadding(basePadH, basePadV + top, basePadH, basePadV + bottom);
                return insets;
            }
        });

        main.addView(buildHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        main.addView(buildInfoRow(), wrapWithTopMargin(Ui.dp(this, 12)));
        main.addView(buildSectionHeader(), wrapWithTopMargin(Ui.dp(this, 12)));
        main.addView(buildAppGrid(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        main.addView(buildDock(), wrapWithTopMargin(Ui.dp(this, 10)));

        root.addView(main, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        overlayHost = new FrameLayout(this);
        overlayHost.setVisibility(View.GONE);
        overlayHost.setClickable(true);
        root.addView(overlayHost, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    private LinearLayout.LayoutParams wrapWithTopMargin(int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = topMargin;
        return params;
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        BrandLogoView logo = new BrandLogoView(this);
        int logoSize = Ui.dp(this, 46);
        header.addView(logo, new LinearLayout.LayoutParams(logoSize, logoSize));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(Ui.dp(this, 14), 0, 0, 0);
        titleBox.addView(Ui.text(this, "米小安桌面", 20, palette.textPrimary, true));
        TextView subtitle = Ui.text(this, "MiXiaoAn Studio · " + safeBuildString(Build.MODEL, "Android"),
                11, palette.textSecondary, false);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = Ui.dp(this, 3);
        titleBox.addView(subtitle, subtitleParams);
        header.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);
        clockBox.setGravity(Gravity.END);
        clockView = Ui.text(this, "", 26, palette.textPrimary, true);
        clockView.setGravity(Gravity.END);
        clockBox.addView(clockView);
        dateView = Ui.text(this, "", 11, palette.textSecondary, false);
        dateView.setGravity(Gravity.END);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateParams.topMargin = Ui.dp(this, 3);
        clockBox.addView(dateView, dateParams);
        header.addView(clockBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return header;
    }

    private View buildInfoRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        MemoryStat memory = readMemory();
        String storage = formatShortBytes(readAvailableDataBytes()) + " 可用";
        addInfoPill(row, "设备", safeBuildString(Build.MODEL, "Android"), 1f, 0);
        addInfoPill(row, "系统", "Android " + Build.VERSION.RELEASE, 1f, Ui.dp(this, 8));
        addInfoPill(row, "运行内存", memory.percent + "%", 1f, Ui.dp(this, 8));
        addInfoPill(row, "存储", storage, 1f, Ui.dp(this, 8));
        return row;
    }

    private void addInfoPill(LinearLayout row, String label, String value, float weight, int leftMargin) {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.VERTICAL);
        pill.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        pill.setBackground(Ui.roundedStroke(this, palette.surface, palette.border, 1, 14));
        TextView labelView = Ui.text(this, label, 10, palette.textSecondary, false);
        pill.addView(labelView);
        TextView valueView = Ui.text(this, value, 12, palette.textPrimary, true);
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueParams.topMargin = Ui.dp(this, 3);
        pill.addView(valueView, valueParams);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        params.leftMargin = leftMargin;
        row.addView(pill, params);
    }

    private View buildSectionHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(Ui.text(this, "全部应用", 14, palette.textPrimary, true));
        appCountView = Ui.text(this, "", 11, palette.textSecondary, false);
        appCountView.setGravity(Gravity.END);
        row.addView(appCountView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private View buildAppGrid() {
        gridView = new GridView(this);
        int widthDp = getResources().getConfiguration().screenWidthDp;
        int columns = Math.max(3, Math.min(6, Math.round(widthDp / 105f)));
        gridView.setNumColumns(columns);
        gridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        gridView.setHorizontalSpacing(Ui.dp(this, 4));
        gridView.setVerticalSpacing(Ui.dp(this, 8));
        gridView.setSelector(new ColorDrawable(Color.TRANSPARENT));
        gridView.setVerticalScrollBarEnabled(false);
        gridView.setClipToPadding(false);
        gridView.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        gridView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        gridView.setFocusable(false);
        adapter = new AppListAdapter(this, palette);
        gridView.setAdapter(adapter);
        gridView.setOnItemClickListener((parent, view, position, id) -> openApp(adapter.getItem(position)));
        gridView.setOnItemLongClickListener((parent, view, position, id) -> {
            openAppDetails(adapter.getItem(position));
            return true;
        });
        return gridView;
    }

    private View buildDock() {
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        int height = Ui.dp(this, 44);
        addDockButton(dock, "桌面设置", true, v -> showSettingsOverlay(), 0, height);
        addDockButton(dock, "系统设置", false, v -> openSystemSettings(), Ui.dp(this, 8), height);
        addDockButton(dock, "文件管理", false, v -> openDocuments(), Ui.dp(this, 8), height);
        addDockButton(dock, "米小安官网", false, v -> showWebsiteOverlay(WEBSITE_URL, "米小安工作站"), Ui.dp(this, 8), height);
        return dock;
    }

    private void addDockButton(LinearLayout dock, String label, boolean primary,
                               View.OnClickListener click, int leftMargin, int height) {
        TextView button = Ui.text(this, label, 13, primary ? palette.primaryText : palette.textPrimary, true);
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        button.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        Drawable background = primary
                ? Ui.rounded(this, palette.primary, 13)
                : Ui.roundedStroke(this, palette.surface, palette.border, 1, 13);
        button.setBackground(Ui.withRipple(background, Ui.alpha(primary ? palette.primaryText : palette.primary, 40)));
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnClickListener(click);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, height, 1f);
        params.leftMargin = leftMargin;
        dock.addView(button, params);
    }

    private void updateClock() {
        Date now = new Date();
        if (clockView != null) {
            clockView.setText(timeFormat.format(now));
        }
        if (dateView != null) {
            dateView.setText(dateFormat.format(now));
        }
    }

    private void reloadApps() {
        if (adapter == null) {
            return;
        }
        List<AppEntry> loaded = loadApps();
        adapter.setApps(loaded);
        if (appCountView != null) {
            appCountView.setText("共 " + loaded.size() + " 个应用");
        }
    }

    private List<AppEntry> loadApps() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(query, 0);
        Map<String, AppEntry> byPackage = new LinkedHashMap<>();
        for (ResolveInfo info : resolved) {
            ActivityInfo activityInfo = info.activityInfo;
            if (activityInfo == null || TextUtils.equals(activityInfo.packageName, getPackageName())) {
                continue;
            }
            if (byPackage.containsKey(activityInfo.packageName)) {
                continue;
            }
            CharSequence labelChars = info.loadLabel(pm);
            String label = labelChars == null ? "" : labelChars.toString().trim();
            if (label.isEmpty()) {
                label = activityInfo.packageName;
            }
            Drawable icon;
            try {
                icon = info.loadIcon(pm);
            } catch (Throwable ignored) {
                icon = pm.getDefaultActivityIcon();
            }
            ComponentName component = new ComponentName(activityInfo.packageName, activityInfo.name);
            Intent launch = new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(component)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            boolean systemApp = (activityInfo.applicationInfo.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0;
            byPackage.put(activityInfo.packageName,
                    new AppEntry(label, activityInfo.packageName, icon, launch, systemApp));
        }
        List<AppEntry> result = new ArrayList<>(byPackage.values());
        final Collator collator = Collator.getInstance(Locale.CHINA);
        Collections.sort(result, (left, right) -> {
            int priorityLeft = priority(left);
            int priorityRight = priority(right);
            if (priorityLeft != priorityRight) {
                return Integer.compare(priorityLeft, priorityRight);
            }
            return collator.compare(left.label, right.label);
        });
        return result;
    }

    private static int priority(AppEntry entry) {
        switch (entry.packageName) {
            case "com.android.settings":
                return 0;
            case "com.android.documentsui":
                return 1;
            case "com.android.deskclock":
                return 2;
            case "com.android.calendar":
                return 3;
            case "com.android.camera2":
                return 4;
            case "com.android.gallery3d":
                return 5;
            case "com.android.music":
                return 6;
            case "org.chromium.webview_shell":
                return 7;
            default:
                return entry.systemApp ? 50 : 10;
        }
    }

    private void openApp(AppEntry entry) {
        try {
            startActivity(entry.launchIntent);
        } catch (Throwable throwable) {
            toast("无法打开 " + entry.label);
        }
    }

    private void openAppDetails(AppEntry entry) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", entry.packageName, null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable throwable) {
            toast("无法打开应用信息");
        }
    }

    private void openSystemSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable throwable) {
            toast("无法打开系统设置");
        }
    }

    private void openDocuments() {
        Intent intent = getPackageManager().getLaunchIntentForPackage("com.android.documentsui");
        if (intent == null) {
            toast("系统未提供文件管理应用");
            return;
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable throwable) {
            toast("无法打开文件管理");
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void showOverlay(View content) {
        overlayHost.removeAllViews();
        overlayHost.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlayHost.setVisibility(View.VISIBLE);
        overlayHost.bringToFront();
    }

    private void hideOverlay() {
        if (overlayHost == null) {
            return;
        }
        overlayHost.setVisibility(View.GONE);
        overlayHost.removeAllViews();
        cleanupWebView();
    }

    private void cleanupWebView() {
        WebView view = webView;
        webView = null;
        if (view != null) {
            try {
                view.stopLoading();
                view.destroy();
            } catch (Throwable ignored) {
            }
        }
    }

    private FrameLayout buildScrim() {
        FrameLayout scrim = new FrameLayout(this);
        scrim.setBackgroundColor(palette.scrim);
        scrim.setOnClickListener(v -> hideOverlay());
        scrim.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        return scrim;
    }

    private int[] systemBarInsets() {
        int left = 0;
        int top = 0;
        int right = 0;
        int bottom = 0;
        if (root != null) {
            WindowInsets insets = root.getRootWindowInsets();
            if (insets != null) {
                if (Build.VERSION.SDK_INT >= 30) {
                    Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    left = bars.left;
                    top = bars.top;
                    right = bars.right;
                    bottom = bars.bottom;
                } else {
                    left = insets.getSystemWindowInsetLeft();
                    top = insets.getSystemWindowInsetTop();
                    right = insets.getSystemWindowInsetRight();
                    bottom = insets.getSystemWindowInsetBottom();
                }
            }
        }
        return new int[]{left, top, right, bottom};
    }

    private void showSettingsOverlay() {
        cleanupWebView();
        FrameLayout scrim = buildScrim();
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int[] insets = systemBarInsets();
        int safeHeight = screenHeight - insets[1] - insets[3];
        int cardWidth = Math.min(screenWidth - insets[0] - insets[2] - Ui.dp(this, 32), Ui.dp(this, 560));
        int cardHeight = Math.min(safeHeight - Ui.dp(this, 32), Ui.dp(this, 640));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.roundedStroke(this, palette.surface, palette.border, 1, 22));
        card.setElevation(Ui.dp(this, 12));
        card.setClipToOutline(true);
        card.setClickable(true);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 12));
        TextView title = Ui.text(this, "米小安桌面设置", 18, palette.textPrimary, true);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(closeButton(v -> hideOverlay()));
        card.addView(header);
        card.addView(buildDivider());

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 20));

        addSectionTitle(content, "设备信息", 8);
        MemoryStat memory = readMemory();
        long memoryUsed = Math.max(0, memory.total - memory.avail);
        addInfoRow(content, "设备型号", safeBuildString(Build.MODEL, "Android"));
        addInfoRow(content, "设备名称", safeBuildString(Build.DEVICE, "redroid"));
        addInfoRow(content, "Android 版本", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        addInfoRow(content, "桌面版本", versionName());
        addInfoRow(content, "运行内存", formatShortBytes(memoryUsed) + " / " + formatShortBytes(memory.total));
        addInfoRow(content, "存储空间", formatShortBytes(readAvailableDataBytes())
                + " 可用 / " + formatShortBytes(readTotalDataBytes()));

        addSectionTitle(content, "外观主题", 16);
        String currentTheme = prefs.getString(KEY_THEME, THEME_SYSTEM);
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        addThemeChip(themeRow, "跟随系统", THEME_SYSTEM, currentTheme, 0);
        addThemeChip(themeRow, "浅色", THEME_LIGHT, currentTheme, Ui.dp(this, 8));
        addThemeChip(themeRow, "深色", THEME_DARK, currentTheme, Ui.dp(this, 8));
        content.addView(themeRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addSectionTitle(content, "桌面操作", 16);
        addActionButton(content, "刷新应用列表", false, v -> {
            reloadApps();
            hideOverlay();
            toast("应用列表已刷新");
        });
        addActionButton(content, "打开系统设置", false, v -> openSystemSettings());
        addActionButton(content, "重启模拟器", true, v -> showRebootConfirm());

        addSectionTitle(content, "关于", 16);
        addLinkRow(content, "米小安工作站官网", WEBSITE_URL, v -> showWebsiteOverlay(WEBSITE_URL, "米小安工作站"));
        addLinkRow(content, "GitHub 开源仓库", GITHUB_URL, v -> showWebsiteOverlay(GITHUB_URL, "mixiaoandroid"));
        TextView footer = Ui.text(this, "MiXiaoAn Android Launcher · Redroid 14 / Houdini",
                11, palette.textSecondary, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerParams.topMargin = Ui.dp(this, 16);
        content.addView(footer, footerParams);

        scrollView.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(cardWidth, cardHeight, Gravity.CENTER);
        scrim.addView(card, cardParams);
        showOverlay(scrim);
    }

    private void addSectionTitle(LinearLayout parent, String title, int topMarginDp) {
        TextView view = Ui.text(this, title, 11, palette.textSecondary, true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, topMarginDp);
        params.bottomMargin = Ui.dp(this, 6);
        parent.addView(view, params);
    }

    private void addInfoRow(LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        TextView labelView = Ui.text(this, label, 12, palette.textSecondary, false);
        row.addView(labelView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
        TextView valueView = Ui.text(this, value, 12, palette.textPrimary, true);
        valueView.setGravity(Gravity.END);
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(valueView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f));
        parent.addView(row);
    }

    private void addThemeChip(LinearLayout row, String label, String value, String current, int leftMargin) {
        boolean selected = value.equals(current);
        TextView chip = Ui.text(this, label, 13,
                selected ? palette.primaryText : palette.textPrimary, selected);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        chip.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
        Drawable background = selected
                ? Ui.rounded(this, palette.primary, 12)
                : Ui.roundedStroke(this, palette.surfaceSoft, palette.border, 1, 12);
        chip.setBackground(Ui.withRipple(background, Ui.alpha(selected ? palette.primaryText : palette.primary, 40)));
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(v -> {
            prefs.edit().putString(KEY_THEME, value).apply();
            recreate();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.leftMargin = leftMargin;
        row.addView(chip, params);
    }

    private void addActionButton(LinearLayout parent, String label, boolean danger, View.OnClickListener click) {
        TextView button = Ui.text(this, label, 14, danger ? palette.danger : palette.textPrimary, true);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setSingleLine(true);
        button.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        Drawable background = Ui.roundedStroke(this, palette.surfaceSoft, palette.border, 1, 13);
        button.setBackground(Ui.withRipple(background, Ui.alpha(danger ? palette.danger : palette.primary, 36)));
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnClickListener(click);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        parent.addView(button, params);
    }

    private void addLinkRow(LinearLayout parent, String label, String url, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 11), Ui.dp(this, 16), Ui.dp(this, 11));
        Drawable background = Ui.roundedStroke(this, palette.surfaceSoft, palette.border, 1, 13);
        row.setBackground(Ui.withRipple(background, Ui.alpha(palette.primary, 36)));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(click);
        row.addView(Ui.text(this, label, 13, palette.textPrimary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.text(this, "打开", 11, palette.textSecondary, false));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 6);
        parent.addView(row, params);
    }

    private TextView closeButton(View.OnClickListener click) {
        TextView button = Ui.text(this, "关闭", 13, palette.textPrimary, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        button.setBackground(Ui.withRipple(Ui.rounded(this, palette.surfaceSoft, 11),
                Ui.alpha(palette.primary, 36)));
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnClickListener(click);
        return button;
    }

    private View buildDivider() {
        View divider = new View(this);
        divider.setBackgroundColor(palette.border);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.5f))));
        return divider;
    }

    private void showRebootConfirm() {
        cleanupWebView();
        FrameLayout scrim = buildScrim();
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int[] insets = systemBarInsets();
        int cardWidth = Math.min(screenWidth - insets[0] - insets[2] - Ui.dp(this, 48), Ui.dp(this, 400));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 24), Ui.dp(this, 20));
        card.setBackground(Ui.roundedStroke(this, palette.surface, palette.border, 1, 22));
        card.setElevation(Ui.dp(this, 12));
        card.setClipToOutline(true);
        card.setClickable(true);

        card.addView(Ui.text(this, "重启模拟器", 18, palette.textPrimary, true));
        TextView message = Ui.text(this, "当前模拟器将立即重启，未保存的应用进度可能会丢失。", 13,
                palette.textSecondary, false);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = Ui.dp(this, 10);
        card.addView(message, messageParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = Ui.dp(this, 22);

        TextView cancel = Ui.text(this, "取消", 14, palette.textPrimary, true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        cancel.setBackground(Ui.withRipple(Ui.roundedStroke(this, palette.surfaceSoft, palette.border, 1, 13),
                Ui.alpha(palette.primary, 36)));
        cancel.setClickable(true);
        cancel.setFocusable(true);
        cancel.setOnClickListener(v -> showSettingsOverlay());
        actions.addView(cancel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView confirm = Ui.text(this, "确认重启", 14, Color.WHITE, true);
        confirm.setGravity(Gravity.CENTER);
        confirm.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        confirm.setBackground(Ui.withRipple(Ui.rounded(this, palette.danger, 13), 0x40FFFFFF));
        confirm.setClickable(true);
        confirm.setFocusable(true);
        confirm.setOnClickListener(v -> rebootDevice());
        LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        confirmParams.leftMargin = Ui.dp(this, 10);
        actions.addView(confirm, confirmParams);

        card.addView(actions, actionsParams);
        scrim.addView(card, new FrameLayout.LayoutParams(cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        showOverlay(scrim);
    }

    private void rebootDevice() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (powerManager == null) {
                throw new IllegalStateException("power service unavailable");
            }
            powerManager.reboot("mixiaoan-launcher");
        } catch (Throwable throwable) {
            toast("无法重启：当前系统未授予重启权限");
            showSettingsOverlay();
        }
    }

    private void showWebsiteOverlay(String url, String titleText) {
        cleanupWebView();
        FrameLayout scrim = buildScrim();
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int[] insets = systemBarInsets();
        int safeHeight = screenHeight - insets[1] - insets[3];
        int cardWidth = Math.min(screenWidth - insets[0] - insets[2] - Ui.dp(this, 24), Ui.dp(this, 1000));
        int cardHeight = safeHeight - Ui.dp(this, 24);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.roundedStroke(this, palette.surface, palette.border, 1, 20));
        card.setElevation(Ui.dp(this, 12));
        card.setClipToOutline(true);
        card.setClickable(true);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 18), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        header.addView(Ui.text(this, titleText, 16, palette.textPrimary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(closeButton(v -> hideOverlay()));
        card.addView(header);
        card.addView(buildDivider());

        FrameLayout webWrap = new FrameLayout(this);
        webWrap.setBackgroundColor(palette.surface);

        final TextView loadingView = Ui.text(this, "正在加载页面…", 13, palette.textSecondary, false);
        loadingView.setGravity(Gravity.CENTER);
        webWrap.addView(loadingView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final TextView errorView = Ui.text(this, "暂时无法打开页面\n\n" + url + "\n\n请检查网络连接后重试，或点击此处重新加载。",
                13, palette.textSecondary, false);
        errorView.setGravity(Gravity.CENTER);
        errorView.setPadding(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24));
        errorView.setVisibility(View.GONE);
        webWrap.addView(errorView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        try {
            final WebView view = new WebView(this);
            webView = view;
            view.setBackgroundColor(palette.surface);
            WebSettings settings = view.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setDatabaseEnabled(true);
            settings.setLoadWithOverviewMode(true);
            settings.setUseWideViewPort(true);
            settings.setBuiltInZoomControls(false);
            settings.setDisplayZoomControls(false);
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
            settings.setUserAgentString(settings.getUserAgentString() + " MiXiaoAnLauncher/" + versionName());
            view.setWebChromeClient(new WebChromeClient());
            view.setWebViewClient(new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest request) {
                    return false;
                }

                @Override
                public void onPageFinished(WebView webView, String loadedUrl) {
                    loadingView.setVisibility(View.GONE);
                }

                @Override
                public void onReceivedError(WebView webView, WebResourceRequest request, WebResourceError error) {
                    if (request.isForMainFrame()) {
                        loadingView.setVisibility(View.GONE);
                        errorView.setVisibility(View.VISIBLE);
                    }
                }
            });
            errorView.setOnClickListener(v -> {
                errorView.setVisibility(View.GONE);
                loadingView.setVisibility(View.VISIBLE);
                view.loadUrl(url);
            });
            view.loadUrl(url);
            webWrap.addView(view, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable throwable) {
            loadingView.setVisibility(View.GONE);
            errorView.setText("当前系统 WebView 不可用。\n\n" + url);
            errorView.setVisibility(View.VISIBLE);
        }

        card.addView(webWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        scrim.addView(card, new FrameLayout.LayoutParams(cardWidth, cardHeight, Gravity.CENTER));
        showOverlay(scrim);
    }

    @Override
    public void onBackPressed() {
        if (overlayHost != null && overlayHost.getVisibility() == View.VISIBLE) {
            if (webView != null && webView.canGoBack()) {
                webView.goBack();
                return;
            }
            hideOverlay();
            return;
        }
        // Home screen consumes the back key so the launcher never exits to a blank screen.
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        hideOverlay();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_PACKAGE_ADDED);
            filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
            filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
            filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
            filter.addDataScheme("package");
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(packageReceiver, filter);
            }
            receiverRegistered = true;
        }
        reloadApps();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (receiverRegistered) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (Throwable ignored) {
            }
            receiverRegistered = false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (handler != null) {
            handler.removeCallbacks(clockTicker);
            clockTicker.run();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (handler != null) {
            handler.removeCallbacks(clockTicker);
        }
    }

    @Override
    protected void onDestroy() {
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        cleanupWebView();
        super.onDestroy();
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            return "14.0.1";
        }
    }

    private static String safeBuildString(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    private static final class MemoryStat {
        long total;
        long avail;
        int percent;
    }

    private MemoryStat readMemory() {
        MemoryStat stat = new MemoryStat();
        try {
            ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (manager != null) {
                ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
                manager.getMemoryInfo(info);
                stat.total = info.totalMem;
                stat.avail = info.availMem;
                if (stat.total > 0) {
                    stat.percent = (int) Math.round((stat.total - stat.avail) * 100.0 / stat.total);
                }
            }
        } catch (Throwable ignored) {
        }
        return stat;
    }

    private long readTotalDataBytes() {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            return stat.getTotalBytes();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private long readAvailableDataBytes() {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            return stat.getAvailableBytes();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static String formatShortBytes(long bytes) {
        if (bytes <= 0) {
            return "0M";
        }
        double gb = bytes / (1024.0 * 1024.0 * 1024.0);
        if (gb >= 100) {
            return String.format(Locale.US, "%.0fG", gb);
        }
        if (gb >= 1) {
            return String.format(Locale.US, "%.1fG", gb);
        }
        double mb = bytes / (1024.0 * 1024.0);
        return String.format(Locale.US, "%.0fM", mb);
    }
}
