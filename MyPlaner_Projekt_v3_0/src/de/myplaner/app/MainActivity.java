package de.myplaner.app;

import android.app.*;
import android.content.Context;
import android.os.*;
import android.webkit.*;

public class MainActivity extends Activity {
    private static final String PERM = "android.permission.POST_NOTIFICATIONS";
    private WebView web;
    private int nextId = 1;
    private ValueCallback<android.net.Uri[]> files;

    @Override
    protected void onActivityResult(int code, int result, android.content.Intent data) {
        if (code == 2 && files != null) {
            files.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            files = null;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<android.net.Uri[]> cb, FileChooserParams params) {
                if (files != null) files.onReceiveValue(null);
                files = cb;
                try {
                    startActivityForResult(params.createIntent(), 2);
                } catch (Exception e) {
                    files = null;
                    return false;
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.setLongClickable(false);
        web.setHapticFeedbackEnabled(false);
        web.setOnLongClickListener(new android.view.View.OnLongClickListener() {
            public boolean onLongClick(android.view.View v) { return true; }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private boolean allowed() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(PERM) != 0) return false;
        try {
            Object nm = getSystemService(Context.NOTIFICATION_SERVICE);
            return (Boolean) NotificationManager.class.getMethod("areNotificationsEnabled").invoke(nm);
        } catch (Exception e) {
            return true;
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        web.evaluateJavascript("window.__perm&&window.__perm('" + (allowed() ? "granted" : "denied") + "')", null);
    }

    public class Bridge {
        @JavascriptInterface
        public String permission() { return allowed() ? "granted" : "default"; }

        @JavascriptInterface
        public void request() {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (allowed()) onRequestPermissionsResult(1, null, null);
                    else requestPermissions(new String[]{PERM}, 1);
                }
            });
        }

        @JavascriptInterface
        public void remind(int id, double at, String text) {
            ((AlarmManager) getSystemService(Context.ALARM_SERVICE))
                .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, (long) at, pending(id, text));
        }

        @JavascriptInterface
        public void unremind(int id) {
            ((AlarmManager) getSystemService(Context.ALARM_SERVICE)).cancel(pending(id, ""));
        }

        private PendingIntent pending(int id, String text) {
            android.content.Intent i = new android.content.Intent(MainActivity.this, Reminder.class).putExtra("text", text);
            return PendingIntent.getBroadcast(MainActivity.this, id, i, PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000);
        }

        @JavascriptInterface
        public void settings() {
            android.content.Intent i = new android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS");
            i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
            if (Build.VERSION.SDK_INT >= 26) startActivity(i);
        }

        @JavascriptInterface
        public void show(String title, String body) {
            if (!allowed()) return;
            try {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                Notification.Builder b = new Notification.Builder(MainActivity.this);
                if (Build.VERSION.SDK_INT >= 26) {
                    Class<?> c = Class.forName("android.app.NotificationChannel");
                    Object ch = c.getConstructor(String.class, CharSequence.class, int.class).newInstance("plan", "MyPlaner", 3);
                    NotificationManager.class.getMethod("createNotificationChannel", c).invoke(nm, ch);
                    Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, "plan");
                }
                b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(body)
                 .setStyle(new Notification.BigTextStyle().bigText(body)).setAutoCancel(true);
                nm.notify(nextId++, b.build());
            } catch (Exception e) {
                android.util.Log.w("MyPlaner", e);
            }
        }
    }
}
