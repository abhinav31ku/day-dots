package com.minimal.daydots;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;

/**
 * Native Android home-screen widget provider for the all-year minimalist day-dot tracker.
 *
 * Updates automatically across every day and every year (including leap years) via:
 * - Local-midnight AlarmManager wakeup (single lightweight wakeup every 24h, no special permission)
 * - System broadcasts for date change, time change, timezone change, reboot, and app update
 * - Widget resize events (OPTION_APPWIDGET_MIN/MAX or OPTION_APPWIDGET_SIZES)
 *
 * Progress is derived strictly from the device's local date and timezone, so device restarts
 * never reset or lose progress, and no background service or persistent storage is needed.
 */
public class DayDotsWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_MIDNIGHT_TICK = "com.minimal.daydots.ACTION_MIDNIGHT_TICK";

    private static final int MIDNIGHT_REQUEST_CODE = 365;
    private static final long MIDNIGHT_BUFFER_MS = 2_000L;

    // Default 5×3 cell fallback dimensions in dp: (70 * cells) - 30.
    private static final float DEFAULT_WIDTH_DP = 320f;
    private static final float DEFAULT_HEIGHT_DP = 180f;

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) {
            return;
        }

        String action = intent.getAction();
        if (ACTION_MIDNIGHT_TICK.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            updateAllWidgets(context);
            scheduleMidnightAlarm(context);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        for (int appWidgetId : appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId,
                    appWidgetManager.getAppWidgetOptions(appWidgetId), today);
        }
        scheduleMidnightAlarm(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context,
                                          AppWidgetManager appWidgetManager,
                                          int appWidgetId,
                                          Bundle newOptions) {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        updateSingleWidget(context, appWidgetManager, appWidgetId, newOptions, today);
        scheduleMidnightAlarm(context);
    }

    @Override
    public void onEnabled(Context context) {
        scheduleMidnightAlarm(context);
    }

    @Override
    public void onDisabled(Context context) {
        cancelMidnightAlarm(context);
    }

    /**
     * Re-renders every placed instance of this widget.
     */
    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, DayDotsWidgetProvider.class));
        if (ids == null || ids.length == 0) {
            return;
        }
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        for (int id : ids) {
            updateSingleWidget(context, manager, id, manager.getAppWidgetOptions(id), today);
        }
    }

    private static void updateSingleWidget(Context context,
                                           AppWidgetManager manager,
                                           int appWidgetId,
                                           Bundle options,
                                           LocalDate date) {
        int[] sizePx = resolveWidgetSizePx(context, options);
        int widthPx = sizePx[0];
        int heightPx = sizePx[1];

        try {
            pushWidgetBitmap(context, manager, appWidgetId, widthPx, heightPx, date);
        } catch (RuntimeException ex) {
            // Defensive fallback at half resolution for OEM launchers with tighter Binder limits.
            pushWidgetBitmap(context, manager, appWidgetId,
                    Math.max(240, widthPx / 2), Math.max(144, heightPx / 2), date);
        }
    }

    private static void pushWidgetBitmap(Context context,
                                         AppWidgetManager manager,
                                         int appWidgetId,
                                         int widthPx,
                                         int heightPx,
                                         LocalDate date) {
        Bitmap bitmap = DotGridRenderer.renderBitmap(widthPx, heightPx, date);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_day_dots);
        views.setImageViewBitmap(R.id.dots_image, bitmap);
        manager.updateAppWidget(appWidgetId, views);
    }

    /**
     * Computes exact widget pixel dimensions matching the launcher's allocated box so the
     * 25×15 grid fills the widget efficiently while keeping dots perfectly circular.
     */
    private static int[] resolveWidgetSizePx(Context context, Bundle options) {
        float widthDp = DEFAULT_WIDTH_DP;
        float heightDp = DEFAULT_HEIGHT_DP;

        if (options != null) {
            boolean isLandscape = context.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;

            float optW = isLandscape
                    ? options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
                    : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
            float optH = isLandscape
                    ? options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                    : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ArrayList<SizeF> sizes;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    sizes = options.getParcelableArrayList(
                            AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF.class);
                } else {
                    @SuppressWarnings("deprecation")
                    ArrayList<SizeF> legacySizes = options.getParcelableArrayList(
                            AppWidgetManager.OPTION_APPWIDGET_SIZES);
                    sizes = legacySizes;
                }
                if (sizes != null && !sizes.isEmpty()) {
                    SizeF chosen = sizes.get(0);
                    if (optW > 0f) {
                        float bestDiff = Math.abs(chosen.getWidth() - optW);
                        for (int i = 1; i < sizes.size(); i++) {
                            SizeF candidate = sizes.get(i);
                            float diff = Math.abs(candidate.getWidth() - optW);
                            if (diff < bestDiff) {
                                bestDiff = diff;
                                chosen = candidate;
                            }
                        }
                    }
                    if (chosen.getWidth() > 0f && chosen.getHeight() > 0f) {
                        optW = chosen.getWidth();
                        optH = chosen.getHeight();
                    }
                }
            }

            if (optW > 0f && optH > 0f) {
                widthDp = optW;
                heightDp = optH;
            }
        }

        float density = context.getResources().getDisplayMetrics().density;
        int widthPx = Math.max(1, Math.round(widthDp * density));
        int heightPx = Math.max(1, Math.round(heightDp * density));
        return new int[]{widthPx, heightPx};
    }

    /**
     * Schedules a single low-power alarm just after the next local midnight.
     * Uses {@code setAndAllowWhileIdle} so no exact-alarm user permission is required.
     */
    public static void scheduleMidnightAlarm(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, DayDotsWidgetProvider.class));
        if (ids == null || ids.length == 0) {
            cancelMidnightAlarm(context);
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        ZoneId zone = ZoneId.systemDefault();
        ZonedDateTime nextMidnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone);
        long triggerAtMillis = nextMidnight.toInstant().toEpochMilli() + MIDNIGHT_BUFFER_MS;

        PendingIntent pendingIntent = buildMidnightPendingIntent(context);
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
    }

    private static void cancelMidnightAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        alarmManager.cancel(buildMidnightPendingIntent(context));
    }

    private static PendingIntent buildMidnightPendingIntent(Context context) {
        Intent intent = new Intent(context, DayDotsWidgetProvider.class);
        intent.setAction(ACTION_MIDNIGHT_TICK);
        return PendingIntent.getBroadcast(
                context,
                MIDNIGHT_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
