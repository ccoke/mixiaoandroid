package com.mixiaoan.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

class BrandLogoView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path markPath = new Path();

    BrandLogoView(Context context) {
        super(context);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(0xFFFFFFFF);
        dotPaint.setColor(0xFFFF8300);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float radius = width * 0.27f;
        fillPaint.setShader(new LinearGradient(0, 0, width, height, 0xFF153FEF, 0xFF0628EA, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(0, 0, width, height, radius, radius, fillPaint);
        fillPaint.setShader(null);

        strokePaint.setStrokeWidth(width * 0.085f);
        markPath.reset();
        markPath.moveTo(width * 0.28f, height * 0.69f);
        markPath.lineTo(width * 0.28f, height * 0.35f);
        markPath.lineTo(width * 0.5f, height * 0.56f);
        markPath.lineTo(width * 0.72f, height * 0.35f);
        markPath.lineTo(width * 0.72f, height * 0.69f);
        canvas.drawPath(markPath, strokePaint);

        canvas.drawCircle(width * 0.76f, height * 0.27f, width * 0.085f, dotPaint);
    }
}
