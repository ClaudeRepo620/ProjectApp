package com.projectapp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

/** Small helpers for building views in code. */
final class Ui {

    static final int ACCENT = Color.parseColor("#3F51B5");
    static final int TEXT = Color.parseColor("#212121");
    static final int MUTED = Color.parseColor("#757575");
    static final int DONE_GREEN = Color.parseColor("#2E7D32");
    static final int DIVIDER = Color.parseColor("#E0E0E0");

    private Ui() {}

    static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
}
