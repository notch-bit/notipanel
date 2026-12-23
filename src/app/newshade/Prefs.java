package app.newshade;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static SharedPreferences get(Context c) { return c.getSharedPreferences("p", 0); }
    static final int[] ACCENTS = {0xFF3E82F7, 0xFF23A55A, 0xFF8B5CF6, 0xFFE8663C, 0xFFE0508A, 0xFF0FA3B1};
    static final String[] ACCENT_NAMES = {"Blue", "Green", "Violet", "Orange", "Pink", "Teal"};
    static int accent(Context c) { return ACCENTS[get(c).getInt("accent", 0)]; }
}
