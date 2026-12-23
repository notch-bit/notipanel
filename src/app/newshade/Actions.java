package app.newshade;

import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.*;
import android.content.res.Configuration;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.PowerManager;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.widget.Toast;

/** What every tile does and whether it is lit. */
final class Actions {
    static final String[] IDS = {"wifi","bt","data","sound","dnd","torch","rotate","air","location","hotspot",
        "saver","eye","dim","awake","dark","sync","nfc","shot","lock","power","camera","calc","alarm","settings",
        "bright","autobright","volume","media"};

    final PanelService s;
    final AudioManager audio;
    private final CameraManager cameras;
    private boolean torch;

    Actions(PanelService s) {
        this.s = s;
        audio = (AudioManager) s.getSystemService(Context.AUDIO_SERVICE);
        cameras = (CameraManager) s.getSystemService(Context.CAMERA_SERVICE);
        cameras.registerTorchCallback(new CameraManager.TorchCallback() {
            @Override public void onTorchModeChanged(String id, boolean on) { torch = on; }
        }, null);
    }

    static boolean supported(String id) {
        return !(id.equals("shot") || id.equals("lock")) || Build.VERSION.SDK_INT >= 28;
    }

    String label(String id) {
        switch (id) {
            case "wifi": return "Wi-Fi";
            case "bt": return "Bluetooth";
            case "data": return "Mobile data";
            case "sound": int m = audio.getRingerMode();
                return m == AudioManager.RINGER_MODE_NORMAL ? "Sound" : m == AudioManager.RINGER_MODE_VIBRATE ? "Vibrate" : "Mute";
            case "dnd": return "Do not disturb";
            case "torch": return "Torch";
            case "rotate": return on("rotate") ? "Auto rotate" : "Portrait";
            case "air": return "Flight mode";
            case "location": return "Location";
            case "hotspot": return "Hotspot";
            case "saver": return "Power saving";
            case "eye": return "Eye comfort";
            case "dim": return "Extra dim";
            case "awake": return "Keep screen on";
            case "dark": return "Dark mode";
            case "sync": return "Sync";
            case "nfc": return "NFC";
            case "shot": return "Screenshot";
            case "lock": return "Lock screen";
            case "power": return "Power menu";
            case "camera": return "Camera";
            case "calc": return "Calculator";
            case "alarm": return "Alarms";
            case "settings": return "Settings";
            case "bright": return "Brightness";
            case "autobright": return "Auto brightness";
            case "volume": return "Media volume";
            default: return "Media player";
        }
    }

    boolean on(String id) {
        try {
            ContentResolver r = s.getContentResolver();
            switch (id) {
                case "wifi": return ((WifiManager) s.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).isWifiEnabled();
                case "bt": BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter(); return b != null && b.isEnabled();
                case "data": return Settings.Global.getInt(r, "mobile_data", 0) == 1;
                case "sound": return audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
                case "dnd": return ((NotificationManager) s.getSystemService(Context.NOTIFICATION_SERVICE))
                        .getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL;
                case "torch": return torch;
                case "rotate": return Settings.System.getInt(r, Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
                case "air": return Settings.Global.getInt(r, Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
                case "location": return Settings.Secure.getInt(r, Settings.Secure.LOCATION_MODE, 0) != 0;
                case "saver": return ((PowerManager) s.getSystemService(Context.POWER_SERVICE)).isPowerSaveMode();
                case "eye": case "dim": case "awake": return Prefs.get(s).getBoolean(id, false);
                case "dark": return (s.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                case "sync": return ContentResolver.getMasterSyncAutomatically();
                case "nfc": NfcAdapter n = NfcAdapter.getDefaultAdapter(s); return n != null && n.isEnabled();
                case "autobright": return Settings.System.getInt(r, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1;
                default: return false;
            }
        } catch (Exception e) { return false; }
    }

    void tap(String id) {
        try {
            switch (id) {
                case "wifi":
                    WifiManager w = (WifiManager) s.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                    if (!w.setWifiEnabled(!w.isWifiEnabled())) settings(id);
                    break;
                case "bt":
                    BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter();
                    if (b == null) toast("This phone has no Bluetooth");
                    else if (!(b.isEnabled() ? b.disable() : b.enable())) settings(id);
                    break;
                case "sound":
                    int m = audio.getRingerMode();
                    audio.setRingerMode(m == AudioManager.RINGER_MODE_NORMAL ? AudioManager.RINGER_MODE_VIBRATE
                            : m == AudioManager.RINGER_MODE_VIBRATE ? AudioManager.RINGER_MODE_SILENT : AudioManager.RINGER_MODE_NORMAL);
                    break;
                case "dnd":
                    NotificationManager nm = (NotificationManager) s.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (!nm.isNotificationPolicyAccessGranted()) open(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                    else nm.setInterruptionFilter(on(id) ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_PRIORITY);
                    break;
                case "torch":
                    for (String c : cameras.getCameraIdList()) {
                        if (Boolean.TRUE.equals(cameras.getCameraCharacteristics(c).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                            cameras.setTorchMode(c, !torch);
                            return;
                        }
                    }
                    toast("This phone has no flash");
                    break;
                case "rotate": put(Settings.System.ACCELEROMETER_ROTATION, on(id) ? 0 : 1); break;
                case "autobright": put(Settings.System.SCREEN_BRIGHTNESS_MODE, on(id) ? 0 : 1); break;
                case "eye": case "dim": case "awake":
                    Prefs.get(s).edit().putBoolean(id, !on(id)).apply();
                    s.updateFilters();
                    break;
                case "sync": ContentResolver.setMasterSyncAutomatically(!on(id)); break;
                case "shot": s.close(); s.later(9, 600); break;
                case "lock": s.close(); s.later(8, 100); break;
                case "power": s.close(); s.later(6, 100); break;
                default: settings(id);
            }
        } catch (SecurityException e) {
            if (id.equals("sound") || id.equals("dnd")) open(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            else settings(id);
        } catch (Exception e) { settings(id); }
    }

    /** Long press, and tap for things Android does not let an ordinary app switch. */
    void settings(String id) {
        String a = Settings.ACTION_SETTINGS;
        switch (id) {
            case "wifi": a = Settings.ACTION_WIFI_SETTINGS; break;
            case "bt": a = Settings.ACTION_BLUETOOTH_SETTINGS; break;
            case "data": a = Settings.ACTION_DATA_ROAMING_SETTINGS; break;
            case "sound": case "volume": case "dnd": a = Settings.ACTION_SOUND_SETTINGS; break;
            case "air": a = Settings.ACTION_AIRPLANE_MODE_SETTINGS; break;
            case "location": a = Settings.ACTION_LOCATION_SOURCE_SETTINGS; break;
            case "saver": a = "android.settings.BATTERY_SAVER_SETTINGS"; break;
            case "rotate": case "dark": case "bright": case "autobright": case "eye": case "dim": case "awake":
                a = Settings.ACTION_DISPLAY_SETTINGS; break;
            case "sync": a = Settings.ACTION_SYNC_SETTINGS; break;
            case "nfc": a = Settings.ACTION_NFC_SETTINGS; break;
            case "hotspot":
                if (!open(new Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings")))
                    open(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
                return;
            case "camera": open(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); return;
            case "calc":
                if (!open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))) toast("No calculator found");
                return;
            case "alarm": open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)); return;
        }
        if (!open(new Intent(a))) open(new Intent(Settings.ACTION_SETTINGS));
    }

    boolean open(Intent i) {
        try {
            s.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            s.close();
            return true;
        } catch (Exception e) { return false; }
    }

    private boolean canWrite() {
        if (Settings.System.canWrite(s)) return true;
        toast("Allow 'Modify system settings' first");
        open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + s.getPackageName())));
        return false;
    }

    private void put(String key, int v) { if (canWrite()) Settings.System.putInt(s.getContentResolver(), key, v); }

    float level(String id) {
        if (id.equals("volume"))
            return audio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        return Settings.System.getInt(s.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) / 255f;
    }

    void level(String id, float f) {
        f = Math.max(0, Math.min(1, f));
        try {
            if (id.equals("volume")) {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(f * audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0);
            } else if (canWrite()) {
                Settings.System.putInt(s.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                put(Settings.System.SCREEN_BRIGHTNESS, Math.max(2, Math.round(f * 255)));
            }
        } catch (SecurityException e) { toast("Turn off Do not disturb to change this"); }
    }

    void toast(String t) { Toast.makeText(s, t, Toast.LENGTH_SHORT).show(); }
}
