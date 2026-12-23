package com.mixiaoan.launcher;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

class AppListAdapter extends BaseAdapter {
    private final Context context;
    private final Palette palette;
    private final List<AppEntry> entries = new ArrayList<>();
    private final int iconTileSize;
    private final int iconSize;

    AppListAdapter(Context context, Palette palette) {
        this.context = context;
        this.palette = palette;
        this.iconTileSize = Ui.dp(context, 54);
        this.iconSize = Ui.dp(context, 36);
    }

    void setApps(List<AppEntry> apps) {
        entries.clear();
        entries.addAll(apps);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return entries.size();
    }

    @Override
    public AppEntry getItem(int position) {
        return entries.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder holder;
        if (convertView == null) {
            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(Ui.dp(context, 4), Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6));
            item.setLayoutParams(new AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            FrameLayout tile = new FrameLayout(context);
            tile.setBackground(Ui.rounded(context, palette.iconTile, 17));
            ImageView icon = new ImageView(context);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            tile.addView(icon, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
            item.addView(tile, new LinearLayout.LayoutParams(iconTileSize, iconTileSize));

            TextView label = Ui.text(context, "", 12, palette.textPrimary, false);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.topMargin = Ui.dp(context, 6);
            item.addView(label, labelParams);

            holder = new Holder(tile, icon, label);
            item.setTag(holder);
            convertView = item;
        } else {
            holder = (Holder) convertView.getTag();
        }

        AppEntry entry = entries.get(position);
        holder.icon.setImageDrawable(entry.icon);
        holder.label.setText(entry.label);
        holder.tile.setBackground(Ui.rounded(context, palette.iconTile, 17));
        holder.label.setTextColor(palette.textPrimary);
        return convertView;
    }

    private static final class Holder {
        final FrameLayout tile;
        final ImageView icon;
        final TextView label;

        Holder(FrameLayout tile, ImageView icon, TextView label) {
            this.tile = tile;
            this.icon = icon;
            this.label = label;
        }
    }
}
