package br.com.bentech.centralmultimidia;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioManager;
import android.media.MediaMetadataRetriever;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;

public class PlayerActivity extends Activity {
    TextView titleV, artistV, timeCur, timeTot, playBtn, shuffleBtn, listHeader;
    ImageView art;
    SeekBar seek;
    ListView listView;
    TrackAdapter adapter;
    final Handler h = new Handler();
    boolean dragging = false;
    int shownIndex = -2;
    AsyncTask<Void, Void, ArrayList<File>> scanTask;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        buildUI();
        if (MusicService.tracks.isEmpty()) scan(); else updateHeader();
    }

    void buildUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(Ui.BG);
        int pad = Ui.dp(this, 14);
        root.setPadding(pad, pad, pad, pad);
        setContentView(root);

        // ===== Painel esquerdo: reprodução =====
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        root.addView(left, new LinearLayout.LayoutParams(0, -1, 1f));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Ui.button(this, "◀  PAINEL", 14);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        top.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 130), Ui.dp(this, 46)));
        TextView brand = Ui.text(this, "  ♫ MÚSICA", 20, Ui.CYAN);
        brand.setTypeface(null, Typeface.BOLD);
        top.addView(brand);
        left.addView(top, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout artBox = new FrameLayout(this);
        artBox.setBackgroundColor(Ui.PANEL);
        TextView ph = Ui.text(this, "♫", 90, Ui.PANEL2);
        ph.setGravity(Gravity.CENTER);
        artBox.addView(ph, new FrameLayout.LayoutParams(-1, -1));
        art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artBox.addView(art, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, 0, 1f);
        ap.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));
        left.addView(artBox, ap);

        titleV = Ui.text(this, "Nenhuma música", 20, Color.WHITE);
        titleV.setTypeface(null, Typeface.BOLD);
        titleV.setSingleLine(true);
        titleV.setEllipsize(TextUtils.TruncateAt.END);
        left.addView(titleV);
        artistV = Ui.text(this, "", 14, Color.LTGRAY);
        artistV.setSingleLine(true);
        artistV.setEllipsize(TextUtils.TruncateAt.END);
        left.addView(artistV);

        LinearLayout seekRow = new LinearLayout(this);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);
        timeCur = Ui.text(this, "0:00", 13, Color.LTGRAY);
        timeTot = Ui.text(this, "0:00", 13, Color.LTGRAY);
        seek = new SeekBar(this);
        seek.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser) timeCur.setText(Ui.time(p));
            }
            public void onStartTrackingTouch(SeekBar s) { dragging = true; }
            public void onStopTrackingTouch(SeekBar s) {
                dragging = false;
                MusicService.seek(PlayerActivity.this, s.getProgress());
            }
        });
        seekRow.addView(timeCur);
        seekRow.addView(seek, new LinearLayout.LayoutParams(0, -2, 1f));
        seekRow.addView(timeTot);
        left.addView(seekRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout ctr = new LinearLayout(this);
        shuffleBtn = Ui.button(this, "ALEATÓRIO", 12);
        shuffleBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            MusicService.shuffle = !MusicService.shuffle; paintShuffle();
        }});
        TextView prev = Ui.button(this, "|◀", 26);
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cmd(MusicService.A_PREV); } });
        playBtn = Ui.button(this, "▶", 34);
        playBtn.setTextColor(Ui.CYAN);
        playBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cmd(MusicService.A_TOGGLE); } });
        TextView next = Ui.button(this, "▶|", 26);
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cmd(MusicService.A_NEXT); } });
        int hgt = Ui.dp(this, 78), m = Ui.dp(this, 3);
        addCtl(ctr, shuffleBtn, 1f, hgt, m);
        addCtl(ctr, prev, 1f, hgt, m);
        addCtl(ctr, playBtn, 1.5f, hgt, m);
        addCtl(ctr, next, 1f, hgt, m);
        left.addView(ctr, new LinearLayout.LayoutParams(-1, -2));
        paintShuffle();

        // ===== Painel direito: lista =====
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -1, 1f);
        rp.setMargins(pad, 0, 0, 0);
        root.addView(right, rp);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        listHeader = Ui.text(this, "PLAYLIST", 14, Ui.CYAN);
        hdr.addView(listHeader, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView refresh = Ui.button(this, "ATUALIZAR", 12);
        refresh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { scan(); } });
        hdr.addView(refresh, new LinearLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 44)));
        right.addView(hdr, new LinearLayout.LayoutParams(-1, -2));

        listView = new ListView(this);
        listView.setDivider(new ColorDrawable(Ui.BG));
        listView.setDividerHeight(Ui.dp(this, 2));
        adapter = new TrackAdapter();
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                MusicService.play(PlayerActivity.this, pos);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1f);
        lp.setMargins(0, Ui.dp(this, 8), 0, 0);
        right.addView(listView, lp);
    }

    void addCtl(LinearLayout row, View v, float w, int h, int m) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, h, w);
        p.setMargins(m, m, m, m);
        row.addView(v, p);
    }

    void cmd(String action) {
        if (MusicService.tracks.isEmpty()) {
            Toast.makeText(this, "Nenhuma música encontrada.", Toast.LENGTH_SHORT).show();
            return;
        }
        MusicService.send(this, action);
    }

    void paintShuffle() {
        shuffleBtn.setTextColor(MusicService.shuffle ? Ui.CYAN : Color.WHITE);
        shuffleBtn.setText(MusicService.shuffle ? "ALEATÓRIO\nLIGADO" : "ALEATÓRIO\nDESLIGADO");
    }

    void updateHeader() {
        listHeader.setText("PLAYLIST  •  " + MusicService.tracks.size() + " músicas");
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    // ===== Busca de músicas =====
    void scan() {
        if (scanTask != null) scanTask.cancel(true);
        listHeader.setText("Procurando músicas...");
        scanTask = new AsyncTask<Void, Void, ArrayList<File>>() {
            @Override protected ArrayList<File> doInBackground(Void... p) {
                ArrayList<File> out = new ArrayList<File>();
                HashSet<String> seen = new HashSet<String>();
                scanDir(Environment.getExternalStorageDirectory(), 0, out, seen, this);
                File[] mounts = new File("/storage").listFiles();
                if (mounts != null) {
                    for (File mnt : mounts) {
                        String n = mnt.getName();
                        if (n.equals("emulated") || n.equals("self") || !mnt.isDirectory()) continue;
                        scanDir(mnt, 0, out, seen, this);
                    }
                }
                Collections.sort(out, new Comparator<File>() {
                    public int compare(File a, File b) { return a.getAbsolutePath().compareToIgnoreCase(b.getAbsolutePath()); }
                });
                return out;
            }
            @Override protected void onPostExecute(ArrayList<File> res) {
                if (isFinishing()) return;
                File cur = (MusicService.index >= 0 && MusicService.index < MusicService.tracks.size())
                    ? MusicService.tracks.get(MusicService.index) : null;
                MusicService.tracks = res;
                MusicService.index = cur != null ? res.indexOf(cur) : -1;
                shownIndex = -2;
                updateHeader();
                if (res.isEmpty()) Toast.makeText(PlayerActivity.this,
                    "Nenhuma música encontrada no armazenamento.", Toast.LENGTH_LONG).show();
            }
        };
        scanTask.execute();
    }

    static void scanDir(File dir, int depth, ArrayList<File> out, HashSet<String> seen, AsyncTask<?, ?, ?> task) {
        if (depth > 10 || task.isCancelled()) return;
        try {
            if (!seen.add(dir.getCanonicalPath())) return;
        } catch (IOException e) { return; }
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            String n = f.getName();
            if (n.startsWith(".")) continue;
            if (f.isDirectory()) {
                if (n.equalsIgnoreCase("Android") || n.equalsIgnoreCase("Notifications")
                    || n.equalsIgnoreCase("Ringtones") || n.equalsIgnoreCase("Alarms")
                    || n.equalsIgnoreCase("WhatsApp")) continue;
                scanDir(f, depth + 1, out, seen, task);
            } else if (n.toLowerCase().matches(".*\\.(mp3|m4a|aac|ogg|wav|flac)$") && f.length() > 50 * 1024) {
                out.add(f);
            }
        }
    }

    // ===== Informações da faixa atual =====
    void showTrack() {
        int i = MusicService.index;
        if (i < 0 || i >= MusicService.tracks.size()) {
            titleV.setText("Nenhuma música");
            artistV.setText("");
            art.setImageDrawable(null);
            return;
        }
        File f = MusicService.tracks.get(i);
        String title = Ui.stripExt(f.getName()), artist = "";
        Bitmap bmp = null;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(f.getAbsolutePath());
            String t = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            if (t != null && t.trim().length() > 0) title = t;
            String a = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            if (a != null) artist = a;
            byte[] pic = r.getEmbeddedPicture();
            if (pic != null) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 2;
                o.inPreferredConfig = Bitmap.Config.RGB_565;
                bmp = BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
            }
        } catch (Throwable e) {
            // metadados são opcionais
        } finally {
            try { r.release(); } catch (Throwable e) { }
        }
        titleV.setText(title);
        artistV.setText(artist);
        art.setImageBitmap(bmp);
    }

    final Runnable tick = new Runnable() {
        public void run() {
            if (MusicService.index != shownIndex) {
                shownIndex = MusicService.index;
                showTrack();
                adapter.notifyDataSetChanged();
                if (shownIndex >= 0) listView.setSelection(shownIndex);
            }
            MusicService s = MusicService.instance;
            if (s != null) {
                int d = s.getDuration(), p = s.getPos();
                if (!dragging) {
                    seek.setMax(d > 0 ? d : 1);
                    seek.setProgress(p);
                    timeCur.setText(Ui.time(p));
                }
                timeTot.setText(Ui.time(d));
                playBtn.setText(s.isPlaying() ? "II" : "▶");
            } else {
                playBtn.setText("▶");
            }
            h.postDelayed(this, 500);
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

    @Override protected void onDestroy() {
        if (scanTask != null) scanTask.cancel(true);
        super.onDestroy();
    }

    class TrackAdapter extends BaseAdapter {
        public int getCount() { return MusicService.tracks.size(); }
        public Object getItem(int i) { return MusicService.tracks.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int pos, View convert, ViewGroup parent) {
            TextView t;
            if (convert instanceof TextView) t = (TextView) convert;
            else {
                t = new TextView(PlayerActivity.this);
                t.setTextSize(16);
                t.setSingleLine(true);
                t.setEllipsize(TextUtils.TruncateAt.END);
                t.setGravity(Gravity.CENTER_VERTICAL);
                t.setPadding(Ui.dp(PlayerActivity.this, 12), 0, Ui.dp(PlayerActivity.this, 12), 0);
                t.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1, Ui.dp(PlayerActivity.this, 52)));
            }
            boolean cur = pos == MusicService.index;
            t.setText((cur ? "♫  " : "") + Ui.stripExt(MusicService.tracks.get(pos).getName()));
            t.setTextColor(cur ? Ui.CYAN : Color.WHITE);
            t.setBackgroundColor(cur ? Ui.PANEL2 : Ui.PANEL);
            return t;
        }
    }
}
