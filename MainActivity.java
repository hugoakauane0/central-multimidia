package br.com.bentech.centralmultimidia;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    static final String[] VIDEO_DEFAULTS = {"org.videolan.vlc"};
    static final String[] NAV_DEFAULTS = {"com.waze", "com.google.android.apps.maps",
        "net.osmand.plus", "net.osmand", "com.mapswithme.maps.pro", "com.here.app.maps"};

    SharedPreferences prefs;
    TextView npTitle, npPlay;
    final Handler h = new Handler();

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("cm", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 23
            && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
        buildUI();
    }

    void buildUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        int pad = Ui.dp(this, 16);
        root.setPadding(pad, pad, pad, pad);
        setContentView(root);

        // Cabeçalho: marca + relógio
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = Ui.text(this, "◆ CENTRAL MULTIMÍDIA", 22, Ui.CYAN);
        brand.setTypeface(null, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);
        clockBox.setGravity(Gravity.RIGHT);
        TextClock time = new TextClock(this);
        time.setFormat24Hour("HH:mm");
        time.setFormat12Hour("HH:mm");
        time.setTextSize(34);
        time.setTextColor(Color.WHITE);
        time.setTypeface(null, Typeface.BOLD);
        TextClock date = new TextClock(this);
        date.setFormat24Hour("EEE, dd/MM");
        date.setFormat12Hour("EEE, dd/MM");
        date.setTextSize(13);
        date.setTextColor(Color.LTGRAY);
        date.setGravity(Gravity.RIGHT);
        clockBox.addView(time);
        clockBox.addView(date);
        header.addView(clockBox);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // Grade de atalhos 3 x 2
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, 0, 1f);
        gp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        root.addView(grid, gp);

        LinearLayout row1 = newRow(grid), row2 = newRow(grid);
        addTile(row1, "♫", "MÚSICA", new Runnable() { public void run() {
            startActivity(new Intent(MainActivity.this, PlayerActivity.class)); } }, null);
        addTile(row1, "▶", "VÍDEO", new Runnable() { public void run() {
            openConfigurable("video_pkg", VIDEO_DEFAULTS); } }, new Runnable() { public void run() {
            chooseApp("video_pkg"); } });
        addTile(row1, "▲", "NAVEGAÇÃO", new Runnable() { public void run() {
            openConfigurable("nav_pkg", NAV_DEFAULTS); } }, new Runnable() { public void run() {
            chooseApp("nav_pkg"); } });
        addTile(row2, "▤", "ARQUIVOS", new Runnable() { public void run() {
            startActivity(new Intent(MainActivity.this, FilesActivity.class)); } }, null);
        addTile(row2, "▧", "APLICATIVOS", new Runnable() { public void run() {
            chooseApp(null); } }, null);
        addTile(row2, "◈", "AJUSTES", new Runnable() { public void run() {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            catch (Exception e) { toast("Não foi possível abrir os ajustes."); } } }, null);

        // Barra "tocando agora"
        LinearLayout np = new LinearLayout(this);
        np.setGravity(Gravity.CENTER_VERTICAL);
        np.setBackgroundColor(Ui.PANEL);
        npTitle = Ui.text(this, "", 15, Color.WHITE);
        npTitle.setSingleLine(true);
        npTitle.setEllipsize(TextUtils.TruncateAt.END);
        npTitle.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 8), 0);
        npTitle.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            startActivity(new Intent(MainActivity.this, PlayerActivity.class)); } });
        np.addView(npTitle, new LinearLayout.LayoutParams(0, -1, 1f));
        TextView prev = Ui.button(this, "|◀", 20);
        npPlay = Ui.button(this, "▶", 22);
        TextView next = Ui.button(this, "▶|", 20);
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ctl(MusicService.A_PREV); } });
        npPlay.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ctl(MusicService.A_TOGGLE); } });
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ctl(MusicService.A_NEXT); } });
        int bw = Ui.dp(this, 72);
        np.addView(prev, new LinearLayout.LayoutParams(bw, -1));
        np.addView(npPlay, new LinearLayout.LayoutParams(bw, -1));
        np.addView(next, new LinearLayout.LayoutParams(bw, -1));
        root.addView(np, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));
    }

    LinearLayout newRow(LinearLayout grid) {
        LinearLayout r = new LinearLayout(this);
        grid.addView(r, new LinearLayout.LayoutParams(-1, 0, 1f));
        return r;
    }

    void addTile(LinearLayout row, String icon, String label, final Runnable click, final Runnable longClick) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setClickable(true);
        t.setBackgroundDrawable(Ui.bg(Ui.PANEL, Ui.PANEL2));
        TextView ic = Ui.text(this, icon, 44, Ui.CYAN);
        ic.setGravity(Gravity.CENTER);
        TextView lb = Ui.text(this, label, 16, Color.WHITE);
        lb.setTypeface(null, Typeface.BOLD);
        lb.setGravity(Gravity.CENTER);
        t.addView(ic);
        t.addView(lb);
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { click.run(); } });
        if (longClick != null) {
            t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
                longClick.run(); return true; } });
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1f);
        int m = Ui.dp(this, 5);
        p.setMargins(m, m, m, m);
        row.addView(t, p);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // ===== Atalhos para outros aplicativos =====
    boolean isInstalled(String pkg) {
        try { getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    boolean launchApp(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return false;
        try { startActivity(i); return true; } catch (Exception e) { return false; }
    }

    void openConfigurable(String key, String[] defaults) {
        String pkg = prefs.getString(key, null);
        if (pkg == null) {
            for (String d : defaults) { if (isInstalled(d)) { pkg = d; break; } }
        }
        if (pkg != null && launchApp(pkg)) return;
        toast("Escolha o aplicativo. Depois, segure o botão para trocar.");
        chooseApp(key);
    }

    /** key == null: lista de todos os apps (só abre). key != null: escolhe, salva e abre. */
    void chooseApp(final String key) {
        final PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN);
        q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> all = pm.queryIntentActivities(q, 0);
        Collections.sort(all, new ResolveInfo.DisplayNameComparator(pm));
        final ArrayList<ResolveInfo> apps = new ArrayList<ResolveInfo>();
        for (ResolveInfo ri : all) {
            if (!ri.activityInfo.packageName.equals(getPackageName())) apps.add(ri);
        }
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(pm).toString();
        new AlertDialog.Builder(this)
            .setTitle(key == null ? "Aplicativos" : "Escolha o aplicativo")
            .setItems(names, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int which) {
                    String pkg = apps.get(which).activityInfo.packageName;
                    if (key != null) prefs.edit().putString(key, pkg).commit();
                    if (!launchApp(pkg)) toast("Não foi possível abrir este aplicativo.");
                }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    // ===== Barra "tocando agora" =====
    void ctl(String action) {
        if (MusicService.tracks.isEmpty()) {
            startActivity(new Intent(this, PlayerActivity.class));
            return;
        }
        MusicService.send(this, action);
    }

    final Runnable tick = new Runnable() {
        public void run() {
            MusicService s = MusicService.instance;
            int i = MusicService.index;
            if (s != null && i >= 0 && i < MusicService.tracks.size()) {
                npTitle.setText("♫  " + Ui.stripExt(MusicService.tracks.get(i).getName()));
                npPlay.setText(s.isPlaying() ? "II" : "▶");
            } else {
                npTitle.setText("Nenhuma música tocando • toque para abrir o player");
                npPlay.setText("▶");
            }
            h.postDelayed(this, 700);
        }
    };

    @Override protected void onResume() {
        super.onResume();
        Ui.immersive(this);
        h.post(tick);
    }

    @Override protected void onPause() {
        h.removeCallbacks(tick);
        super.onPause();
    }

    // Como tela inicial, o botão Voltar não deve fechar o painel.
    @Override public void onBackPressed() { }
}
