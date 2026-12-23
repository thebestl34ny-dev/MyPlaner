package de.myplaner.app;

import android.app.*;
import android.content.*;
import android.os.Build;

public class Reminder extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            Notification.Builder b = new Notification.Builder(context);
            if (Build.VERSION.SDK_INT >= 26) {
                Class<?> c = Class.forName("android.app.NotificationChannel");
                Object ch = c.getConstructor(String.class, CharSequence.class, int.class).newInstance("plan", "MyPlaner", 3);
                NotificationManager.class.getMethod("createNotificationChannel", c).invoke(nm, ch);
                Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, "plan");
            }
            PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class), 0x04000000);
            b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("📅 Termin")
             .setContentText(intent.getStringExtra("text")).setContentIntent(open).setAutoCancel(true);
            nm.notify((int) (System.currentTimeMillis() % 100000), b.build());
        } catch (Exception e) {
            android.util.Log.w("MyPlaner", e);
        }
    }
}
