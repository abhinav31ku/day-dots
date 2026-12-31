package com.minimal.daydots;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.Toast;

/**
 * Minimal pure-black companion screen allowing one-tap pinning of the widget on Android 8+.
 * The home-screen widget itself runs completely independently once added and contains zero text.
 */
public class MainActivity extends Activity {

    private DayDotsView previewView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                int lightMask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(0, lightMask);
            }
        }

        View root = findViewById(R.id.root_container);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                applyLegacyInsets(v, insets);
            }
            return insets;
        });

        previewView = findViewById(R.id.preview_dots_view);

        Button addButton = findViewById(R.id.add_widget_button);
        addButton.setOnClickListener(v -> requestPinWidget());

        // Ensure any existing widget instances are fresh and midnight alarm is armed.
        DayDotsWidgetProvider.updateAllWidgets(this);
        DayDotsWidgetProvider.scheduleMidnightAlarm(this);
    }

    @SuppressWarnings("deprecation")
    private static void applyLegacyInsets(View v, WindowInsets insets) {
        v.setPadding(
                insets.getSystemWindowInsetLeft(),
                insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),
                insets.getSystemWindowInsetBottom()
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (previewView != null) {
            previewView.invalidate();
        }
    }

    private void requestPinWidget() {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, DayDotsWidgetProvider.class);
        if (manager != null && manager.isRequestPinAppWidgetSupported()) {
            boolean requested = manager.requestPinAppWidget(provider, null, null);
            if (!requested) {
                Toast.makeText(this, R.string.pin_not_supported, Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, R.string.pin_not_supported, Toast.LENGTH_LONG).show();
        }
    }
}
