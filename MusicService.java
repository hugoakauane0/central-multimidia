package br.com.bentech.centralmultimidia;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Random;

public class MusicService extends Service implements MediaPlayer.OnCompletionListener,
        MediaPlayer.OnErrorListener, AudioManager.OnAudioFocusChangeListener {

    public static final String A_PLAY = "cm.PLAY", A_TOGGLE = "cm.TOGGLE", A_NEXT = "cm.NEXT",
        A_PREV = "cm.PREV", A_SEEK = "cm.SEEK", A_STOP = "cm.STOP";

    public static MusicService instance;
    public static ArrayList<File> tracks = new ArrayList<File>();
    public static int index = -1;
    public static boolean shuffle = false;

    private MediaPlayer mp;
    private AudioManager am;
    private boolean prepared = false, resumeOnFocus = false;
    private final Random rnd = new Random();

    static void send(Context c, String action) {
        c.startService(new Intent(c, MusicService.class).setAction(action));
    }
    static void play(Context c, int i) {
        c.startService(new Intent(c, MusicService.class).setAction(A_PLAY).putExtra("index", i));
    }
    static void seek(Context c, int ms) {
        c.startService(new Intent(c, MusicService.class).setAction(A_SEEK).putExtra("ms", ms));
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
    }

    @Override public int onStartCommand(Intent in, int flags, int id) {
        if (in == null || in.getAction() == null) return START_STICKY;
        String a = in.getAction();
        if (A_PLAY.equals(a)) playIndex(in.getIntExtra("index", 0));
        else if (A_TOGGLE.equals(a)) toggle();
        else if (A_NEXT.equals(a)) next();
        else if (A_PREV.equals(a)) prev();
        else if (A_SEEK.equals(a)) { if (prepared && mp != null) mp.seekTo(in.getIntExtra("ms", 0)); }
        else if (A_STOP.equals(a)) { stopAll(); }
        return START_STICKY;
    }

    public boolean isPlaying() {
        try { return mp != null && prepared && mp.isPlaying(); } catch (IllegalStateException e) { return false; }
    }
    public int getPos() {
        try { return (mp != null && prepared) ? mp.getCurrentPosition() : 0; } catch (IllegalStateException e) { return 0; }
    }
    public int getDuration() {
        try { return (mp != null && prepared) ? mp.getDuration() : 0; } catch (IllegalStateException e) { return 0; }
    }

    private void releasePlayer() {
        prepared = false;
        if (mp != null) {
            try { mp.reset(); mp.release(); } catch (Exception e) { }
            mp = null;
        }
    }

    private void playIndex(int i) {
        if (tracks.isEmpty() || i < 0 || i >= tracks.size()) return;
        index = i;
        releasePlayer();
        resumeOnFocus = false;
        am.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        try {
            mp = new MediaPlayer();
            mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mp.setDataSource(tracks.get(i).getAbsolutePath());
            mp.setOnCompletionListener(this);
            mp.setOnErrorListener(this);
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer p) { prepared = true; p.start(); }
            });
            mp.prepareAsync();
            showNotification(tracks.get(i).getName());
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível tocar este arquivo.", Toast.LENGTH_SHORT).show();
            releasePlayer();
        }
    }

    private void toggle() {
        if (mp == null || !prepared) {
            if (!tracks.isEmpty()) playIndex(index >= 0 ? index : 0);
            return;
        }
        if (mp.isPlaying()) mp.pause();
        else { am.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN); mp.start(); }
    }

    private void next() {
        int n = tracks.size();
        if (n == 0) return;
        int i;
        if (shuffle && n > 1) {
            do { i = rnd.nextInt(n); } while (i == index);
        } else i = (index + 1) % n;
        playIndex(i);
    }

    private void prev() {
        int n = tracks.size();
        if (n == 0) return;
        if (getPos() > 3000) { mp.seekTo(0); return; }
        playIndex(index <= 0 ? n - 1 : index - 1);
    }

    private void stopAll() {
        releasePlayer();
        am.abandonAudioFocus(this);
        stopForeground(true);
        stopSelf();
    }

    @Override public void onCompletion(MediaPlayer p) { next(); }

    @Override public boolean onError(MediaPlayer p, int what, int extra) {
        Toast.makeText(this, "Erro ao reproduzir o arquivo.", Toast.LENGTH_SHORT).show();
        releasePlayer();
        return true;
    }

    @Override public void onAudioFocusChange(int change) {
        if (mp == null || !prepared) return;
        try {
            switch (change) {
                case AudioManager.AUDIOFOCUS_LOSS:
                    resumeOnFocus = false; mp.pause(); break;
                case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                    resumeOnFocus = mp.isPlaying(); mp.pause(); break;
                case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                    mp.setVolume(0.25f, 0.25f); break;
                case AudioManager.AUDIOFOCUS_GAIN:
                    mp.setVolume(1f, 1f);
                    if (resumeOnFocus) { mp.start(); resumeOnFocus = false; }
                    break;
            }
        } catch (IllegalStateException e) { }
    }

    private void showNotification(String name) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("cm_music", "Música", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, "cm_music");
        } else {
            b = new Notification.Builder(this);
        }
        Intent open = new Intent(this, PlayerActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, 0);
        b.setContentTitle(Ui.stripExt(name)).setContentText("Central Multimídia")
            .setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(pi).setOngoing(true);
        startForeground(1, b.build());
    }

    @Override public void onDestroy() {
        releasePlayer();
        instance = null;
        super.onDestroy();
    }
}
