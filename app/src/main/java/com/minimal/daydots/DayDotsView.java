package com.minimal.daydots;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Lightweight custom View mirroring the home-screen widget inside the companion preview screen.
 */
public class DayDotsView extends View {

    public DayDotsView(Context context) {
        super(context);
    }

    public DayDotsView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DayDotsView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // Preserve the 25:15 (5:3) aspect ratio cleanly on any phone screen.
        int idealHeight = Math.round(width * ((float) DotGridRenderer.ROWS / DotGridRenderer.COLUMNS));
        int height = resolveSize(idealHeight, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        DotGridRenderer.drawGrid(canvas, getWidth(), getHeight(), today);
    }
}
