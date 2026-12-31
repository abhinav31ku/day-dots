package com.minimal.daydots;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.time.LocalDate;

/**
 * Pure geometry and Canvas renderer for the minimalist annual day-dot grid.
 *
 * Works automatically for every year forever (including leap years):
 * - Normal years (365 days): 25 columns × 15 rows (14 full rows of 25 + 15 dots on row 15)
 * - Leap years (366 days):   25 columns × 15 rows (14 full rows of 25 + 16 dots on row 15)
 * - Equal horizontal and vertical center-to-center spacing (square pitch)
 * - Monochromatic palette on pure black (#000000):
 *     - Past days:    dark charcoal grey (#333333)
 *     - Current day:  medium grey        (#7F7F7F)
 *     - Future days:  light grey         (#D2D2D2)
 */
public final class DotGridRenderer {

    public static final int COLUMNS = 25;
    public static final int ROWS = 15;

    public static final int COLOR_BACKGROUND = Color.rgb(0, 0, 0);      // #000000
    public static final int COLOR_PAST = Color.rgb(51, 51, 51);         // #333333
    public static final int COLOR_CURRENT = Color.rgb(127, 127, 127);   // #7F7F7F
    public static final int COLOR_FUTURE = Color.rgb(210, 210, 210);    // #D2D2D2

    /** Dot diameter as a fraction of cell pitch (0.50 => gap equals dot diameter). */
    public static final float DOT_FILL_RATIO = 0.50f;

    /** Balanced outer padding as a fraction of the limiting widget dimension. */
    public static final float PADDING_RATIO = 0.055f;

    /** Bitmap size bounds to stay sharp on QHD+ screens while keeping IPC well under limits. */
    private static final int MIN_LONG_EDGE_PX = 480;
    private static final int MAX_LONG_EDGE_PX = 1080;

    private DotGridRenderer() {
    }

    /**
     * Returns the exact number of days in {@code date}'s year (365 normally, 366 in leap years).
     */
    public static int getTotalDays(LocalDate date) {
        return date.lengthOfYear();
    }

    /**
     * Returns the zero-based day index within {@code date}'s year ({@code 0..364} or {@code 0..365}).
     */
    public static int getTodayIndex(LocalDate date) {
        return date.getDayOfYear() - 1;
    }

    /**
     * Renders the annual dot grid into a new {@link Bitmap} preserving the requested aspect ratio.
     */
    public static Bitmap renderBitmap(int requestedWidthPx, int requestedHeightPx, LocalDate date) {
        int w = Math.max(1, requestedWidthPx);
        int h = Math.max(1, requestedHeightPx);

        int longEdge = Math.max(w, h);
        float scale = 1f;
        if (longEdge > MAX_LONG_EDGE_PX) {
            scale = (float) MAX_LONG_EDGE_PX / longEdge;
        } else if (longEdge < MIN_LONG_EDGE_PX) {
            scale = (float) MIN_LONG_EDGE_PX / longEdge;
        }

        int targetW = Math.max(1, Math.round(w * scale));
        int targetH = Math.max(1, Math.round(h * scale));

        Bitmap bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawGrid(canvas, targetW, targetH, date);
        return bitmap;
    }

    /**
     * Draws the pure-black background and every circular day dot for {@code date}'s year.
     */
    public static void drawGrid(Canvas canvas, int width, int height, LocalDate date) {
        canvas.drawColor(COLOR_BACKGROUND);

        if (width <= 0 || height <= 0) {
            return;
        }

        float pad = Math.min(width, height) * PADDING_RATIO;
        float availW = Math.max(1f, width - 2f * pad);
        float availH = Math.max(1f, height - 2f * pad);

        float spanCols = (COLUMNS - 1) + DOT_FILL_RATIO;
        float spanRows = (ROWS - 1) + DOT_FILL_RATIO;

        // Uniform square pitch guarantees equal horizontal & vertical spacing and perfect circles.
        float step = Math.min(availW / spanCols, availH / spanRows);
        float dotDiameter = step * DOT_FILL_RATIO;
        float dotRadius = dotDiameter / 2f;

        float gridW = spanCols * step;
        float gridH = spanRows * step;

        float startX = (width - gridW) / 2f + dotRadius;
        float startY = (height - gridH) / 2f + dotRadius;

        int totalDays = getTotalDays(date);
        int todayIndex = getTodayIndex(date);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setDither(true);

        for (int i = 0; i < totalDays; i++) {
            int col = i % COLUMNS;
            int row = i / COLUMNS;

            float cx = startX + col * step;
            float cy = startY + row * step;

            if (i < todayIndex) {
                paint.setColor(COLOR_PAST);
            } else if (i == todayIndex) {
                paint.setColor(COLOR_CURRENT);
            } else {
                paint.setColor(COLOR_FUTURE);
            }

            canvas.drawCircle(cx, cy, dotRadius, paint);
        }
    }
}
