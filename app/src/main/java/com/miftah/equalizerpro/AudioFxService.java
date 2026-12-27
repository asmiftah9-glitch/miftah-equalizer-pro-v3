package com.miftah.equalizerpro;

import android.app.*;
import android.content.*;
import android.media.audiofx.*;
import android.os.Build;
import android.os.IBinder;

public class AudioFxService extends Service {
    public static final String ACTION_START = "com.miftah.equalizerpro.START";
    public static final String ACTION_UPDATE = "com.miftah.equalizerpro.UPDATE";
    public static final String ACTION_STOP = "com.miftah.equalizerpro.STOP";
    private static final String CHANNEL = "miftah_audio_engine";
    private static final int NOTIFICATION_ID = 71;

    private Equalizer equalizer;
    private BassBoost bassBoost;
    private Virtualizer virtualizer;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();

        if (ACTION_STOP.equals(action)) {
            stopEngine();
            return START_NOT_STICKY;
        }

        if (ACTION_START.equals(action) || ACTION_UPDATE.equals(action)) {
            // The service is started only by the user's explicit START action.
            startForeground(NOTIFICATION_ID, buildNotification());
            applySettings();
            return START_STICKY;
        }
        return START_NOT_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "Miftah Equalizer", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Status audio engine Miftah Equalizer Pro.");
            channel.setShowBadge(false);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(
                this, 1, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, AudioFxService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(
                this, 2, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);

        builder.setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Miftah Equalizer Pro")
                .setContentText("Equalizer aktif di latar belakang")
                .setContentIntent(openPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .addAction(android.R.drawable.ic_media_pause, "STOP", stopPending);
        return builder.build();
    }

    private void applySettings() {
        android.content.SharedPreferences prefs =
                getSharedPreferences(MainActivity.PREF, MODE_PRIVATE);

        int[] hz = {31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000};
        boolean hasEqChanges = false;
        for (int i = 0; i < 10; i++) {
            if (prefs.getInt("eq" + i, 0) != 0) {
                hasEqChanges = true;
                break;
            }
        }

        // Do not keep DSP effects enabled when their control is at zero.
        if (hasEqChanges) {
            try {
                if (equalizer == null) equalizer = new Equalizer(0, 0);
                short[] range = equalizer.getBandLevelRange();
                short bands = equalizer.getNumberOfBands();
                int[] values = new int[hz.length];
                for (int i = 0; i < values.length; i++) values[i] = prefs.getInt("eq" + i, 0);
                // Interpolate the 10 UI bands onto the actual number/frequencies
                // exposed by the phone (many phones expose only 5 hardware bands).
                for (short band = 0; band < bands; band++) {
                    double centerHz = Math.max(1.0, equalizer.getCenterFreq(band) / 1000.0);
                    double db = interpolateLogFrequency(hz, values, centerHz);
                    short level = (short) Math.max(range[0], Math.min(range[1], Math.round((float) db * 100)));
                    equalizer.setBandLevel(band, level);
                }
                equalizer.setEnabled(true);
            } catch (Exception unsupported) {
                releaseEqualizer();
            }
        } else {
            releaseEqualizer();
        }

        int bass = prefs.getInt("bass", 0);
        if (bass > 0) {
            try {
                if (bassBoost == null) bassBoost = new BassBoost(0, 0);
                bassBoost.setStrength((short) Math.min(1000, bass * 10));
                bassBoost.setEnabled(true);
            } catch (Exception unsupported) {
                releaseBass();
            }
        } else {
            releaseBass();
        }

        int width = prefs.getInt("wide", 0);
        if (width > 0) {
            try {
                if (virtualizer == null) virtualizer = new Virtualizer(0, 0);
                virtualizer.setStrength((short) Math.min(1000, width * 10));
                virtualizer.setEnabled(true);
            } catch (Exception unsupported) {
                releaseVirtualizer();
            }
        } else {
            releaseVirtualizer();
        }
    }


    private double interpolateLogFrequency(int[] frequencies, int[] values, double hz) {
        if (hz <= frequencies[0]) return values[0];
        int last = frequencies.length - 1;
        if (hz >= frequencies[last]) return values[last];
        double x = Math.log(hz);
        for (int i = 0; i < last; i++) {
            double x0 = Math.log(frequencies[i]);
            double x1 = Math.log(frequencies[i + 1]);
            if (x >= x0 && x <= x1) {
                double t = (x - x0) / (x1 - x0);
                return values[i] + (values[i + 1] - values[i]) * t;
            }
        }
        return 0;
    }

    private void releaseEqualizer() {
        try { if (equalizer != null) equalizer.release(); } catch (Exception ignored) {}
        equalizer = null;
    }
    private void releaseBass() {
        try { if (bassBoost != null) bassBoost.release(); } catch (Exception ignored) {}
        bassBoost = null;
    }
    private void releaseVirtualizer() {
        try { if (virtualizer != null) virtualizer.release(); } catch (Exception ignored) {}
        virtualizer = null;
    }

    private void stopEngine() {
        releaseEqualizer();
        releaseBass();
        releaseVirtualizer();
        getSharedPreferences(MainActivity.PREF, MODE_PRIVATE)
                .edit().putBoolean("active", false).apply();
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        releaseEqualizer();
        releaseBass();
        releaseVirtualizer();
        getSharedPreferences(MainActivity.PREF, MODE_PRIVATE)
                .edit().putBoolean("active", false).apply();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
