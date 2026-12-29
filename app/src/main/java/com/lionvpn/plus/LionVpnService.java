package com.lionvpn.plus;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import java.io.IOException;

public class LionVpnService extends VpnService {
    public static final String ACTION_CONNECT = "com.lionvpn.plus.CONNECT";
    public static final String ACTION_DISCONNECT = "com.lionvpn.plus.DISCONNECT";
    public static final String CHANNEL_ID = "lion_vpn_channel";
    private ParcelFileDescriptor vpnInterface;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_DISCONNECT.equals(intent.getAction())) {
            stopVpn();
            stopSelf();
            return START_NOT_STICKY;
        }
        String server = intent != null ? intent.getStringExtra("server") : "de1.lionvpn.local";
        String protocol = intent != null ? intent.getStringExtra("protocol") : "V2Ray";
        startForeground(1, buildNotification("متصل عبر " + protocol + " — " + server));
        establishTunnel();
        return START_STICKY;
    }

    private void establishTunnel() {
        try {
            if (vpnInterface != null) return;
            Builder builder = new Builder()
                    .setSession("LION VPN PLUS")
                    .setMtu(1500)
                    .addAddress("10.0.0.2", 32)
                    .addDnsServer("1.1.1.1")
                    .addDnsServer("8.8.8.8");
            vpnInterface = builder.establish();
        } catch (Exception ignored) {
        }
    }

    private void stopVpn() {
        try {
            if (vpnInterface != null) {
                vpnInterface.close();
                vpnInterface = null;
            }
        } catch (IOException ignored) {
        }
        stopForeground(true);
    }

    private Notification buildNotification(String text) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "LION VPN PLUS Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
            return new Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle("LION VPN PLUS")
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setOngoing(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setContentTitle("LION VPN PLUS")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        stopVpn();
        super.onDestroy();
    }
}
