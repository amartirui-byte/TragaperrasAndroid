package com.example.tragaperras.device;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Build;
import com.example.tragaperras.R;
import com.example.tragaperras.domain.SpinDetails;
import com.example.tragaperras.settings.AppLanguages;
import com.example.tragaperras.ui.VictoryActivity;

/** Publica un aviso con icono de la app que abre los datos persistidos de esa victoria. */
public final class VictoryNotifications {
    private static final String CHANNEL = "victories";
    private final Context application;
    /** Conserva únicamente el contexto de aplicación. */
    public VictoryNotifications(Context context) { application = context.getApplicationContext(); }
    /** Comprueba tanto el permiso de Android 13 como el bloqueo global o del canal. */
    public boolean allowed() {
        if (Build.VERSION.SDK_INT >= 33 && application.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager manager = application.getSystemService(NotificationManager.class);
        if (!manager.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
            if (channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE) return false;
        }
        return true;
    }
    /** Devuelve true solamente si se ha enviado; el repositorio lo marcará entonces como notificado. */
    @SuppressWarnings("deprecation")
    public boolean show(SpinDetails details) {
        if (!details.isVictory() || details.notificationSent || !allowed()) return false;
        Context context = AppLanguages.wrap(application);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                    context.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notification_channel_description));
            manager.createNotificationChannel(channel);
        }
        Intent intent = new Intent(context, VictoryActivity.class).putExtra(VictoryActivity.EXTRA_SPIN_ID, details.spin.id);
        intent.setData(android.net.Uri.parse("tragaperras://victory/" + details.spin.id));
        PendingIntent pending = TaskStackBuilder.create(context).addNextIntentWithParentStack(intent)
                .getPendingIntent((int) details.spin.id, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        Bitmap icon = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        Drawable drawable = context.getDrawable(R.drawable.ic_app); drawable.setBounds(0, 0, 128, 128);
        drawable.draw(new Canvas(icon));
        String text = context.getString(R.string.notification_body, details.spin.prize, details.spin.netChange());
        builder.setSmallIcon(R.drawable.ic_notification).setLargeIcon(icon)
                .setContentTitle(context.getString(R.string.victory_title)).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pending).setAutoCancel(true).setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_EVENT).setWhen(details.spin.playedAt).setShowWhen(true);
        try { manager.notify("victory-" + details.spin.id, 1, builder.build()); return true; }
        catch (SecurityException error) { return false; }
    }
}
