package com.mixiaoan.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

class HomeBackgroundDrawable extends Drawable {
    private final Palette palette;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    HomeBackgroundDrawable(Palette palette) {
        this.palette = palette;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int width = bounds.width();
        int height = bounds.height();
        if (width <= 0 || height <= 0) {
            return;
        }
        paint.setShader(new LinearGradient(
                bounds.left, bounds.top, bounds.left + width * 0.4f, bounds.bottom,
                palette.bgTop, palette.bgBottom, Shader.TileMode.CLAMP));
        canvas.drawRect(bounds, paint);

        float glowRadius = Math.max(width, height) * 0.6f;
        paint.setShader(new RadialGradient(
                bounds.left + width * 0.94f, bounds.top - height * 0.04f, glowRadius,
                new int[]{palette.glowOrange, palette.glowOrange & 0x00FFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(bounds, paint);

        paint.setShader(new RadialGradient(
                bounds.left + width * 0.04f, bounds.top + height * 1.02f, glowRadius,
                new int[]{palette.glowBlue, palette.glowBlue & 0x00FFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(bounds, paint);
        paint.setShader(null);
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
