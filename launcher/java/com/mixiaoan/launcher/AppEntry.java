package com.mixiaoan.launcher;

import android.content.Intent;
import android.graphics.drawable.Drawable;

final class AppEntry {
    final String label;
    final String packageName;
    final Drawable icon;
    final Intent launchIntent;
    final boolean systemApp;

    AppEntry(String label, String packageName, Drawable icon, Intent launchIntent, boolean systemApp) {
        this.label = label;
        this.packageName = packageName;
        this.icon = icon;
        this.launchIntent = launchIntent;
        this.systemApp = systemApp;
    }
}
