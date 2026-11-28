package br.com.bentech.centralmultimidia;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

final class Ui {
    static final int BG = Color.rgb(13, 18, 25);
    static final int PANEL = Color.rgb(25, 34, 45);
    static final int PANEL2 = Color.rgb(38, 54, 72);
    static final int CYAN = Color.rgb(0, 210, 220);
    static final int GREEN = Color.rgb(90, 220, 140);

    private Ui() {}

    static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static TextView text(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static Drawable bg(int normal, int pressed) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(pressed));
        d.addState(new int[]{}, new ColorDrawable(normal));
        return d;
    }

    static TextView button(Context c, String label, int sp) {
        TextView t = text(c, label, sp, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setClickable(true);
        t.setBackgroundDrawable(bg(PANEL, PANEL2));
        return t;
    }

    static void immersive(Activity a) {
        a.getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    static String stripExt(String n) {
        int i = n.lastIndexOf('.');
        return i > 0 ? n.substring(0, i) : n;
    }

    static String time(int ms) {
        int s = ms / 1000;
        return String.format("%d:%02d", s / 60, s % 60);
    }
}
