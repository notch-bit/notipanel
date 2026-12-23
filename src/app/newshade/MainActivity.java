package app.newshade;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private LinearLayout list;

    @Override protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        list.setPadding(pad, pad * 2, pad, pad);
        scroll.addView(list);
        setContentView(scroll);
        final SharedPreferences p = Prefs.get(this);

        heading("1. Permissions");
        String acc = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        row("Panel service (required)", acc != null && acc.contains(getPackageName()), new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        row("Modify settings (brightness, rotate)", Settings.System.canWrite(this),
                new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())));
        String listeners = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        row("Notifications and media player", listeners != null && listeners.contains(getPackageName()),
                new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        row("Do not disturb and mute", ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).isNotificationPolicyAccessGranted(),
                new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));

        heading("2. Try it");
        add("Swipe down from the top right for the Quick panel, top left for notifications.");
        button("Open the Quick panel now", new Runnable() {
            @Override public void run() {
                if (PanelService.self != null) PanelService.self.show(true);
                else Toast.makeText(MainActivity.this, "Turn on the panel service first", Toast.LENGTH_SHORT).show();
            }
        });

        heading("3. Customise");
        final boolean together = p.getBoolean("together", false);
        button("Panel style: " + (together ? "Together" : "Separate"), new Runnable() {
            @Override public void run() { p.edit().putBoolean("together", !together).apply(); build(); }
        });
        final boolean square = p.getBoolean("square", false);
        button("Button shape: " + (square ? "Rounded square" : "Circle"), new Runnable() {
            @Override public void run() { p.edit().putBoolean("square", !square).apply(); build(); }
        });
        button("Accent colour: " + Prefs.ACCENT_NAMES[p.getInt("accent", 0)], new Runnable() {
            @Override public void run() {
                new AlertDialog.Builder(MainActivity.this).setItems(Prefs.ACCENT_NAMES, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int i) { p.edit().putInt("accent", i).apply(); build(); }
                }).show();
            }
        });
        slider("Background opacity %", "opacity", 50, 100, 92);
        slider("Notification swipe area width %", "split", 20, 80, 60);
        slider("Swipe area height", "height", 16, 60, 28);
        add("To move, resize, add or remove controls, open the Quick panel and tap Edit. Hold a control to drag it; drag its white dot to resize.");
    }

    private void add(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setPadding(0, 8, 0, 16);
        list.addView(t);
    }

    private void heading(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(20);
        t.setPadding(0, 40, 0, 12);
        list.addView(t);
    }

    private void button(String s, final Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
        list.addView(b);
    }

    private void row(String name, boolean ok, final Intent i) {
        button((ok ? "\u2713  " : "Allow:  ") + name, new Runnable() {
            @Override public void run() {
                try { startActivity(i); }
                catch (ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            }
        });
    }

    private void slider(final String name, final String key, final int min, int max, int def) {
        final TextView t = new TextView(this);
        t.setText(name + ": " + Prefs.get(this).getInt(key, def));
        list.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(max - min);
        s.setProgress(Prefs.get(this).getInt(key, def) - min);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int v, boolean user) {
                t.setText(name + ": " + (v + min));
                if (user) Prefs.get(MainActivity.this).edit().putInt(key, v + min).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                if (PanelService.self != null) PanelService.self.addTriggers();
            }
        });
        list.addView(s);
    }
}
