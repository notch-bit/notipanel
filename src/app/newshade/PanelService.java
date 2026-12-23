package app.newshade;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.service.notification.StatusBarNotification;
import android.text.format.DateFormat;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.util.Date;

public class PanelService extends AccessibilityService {
    static PanelService self;
    private static final int OVERLAY = 2032; // TYPE_ACCESSIBILITY_OVERLAY, sits above the status bar
    private WindowManager wm;
    private Actions actions;
    private View left, right, eye, dim, awake;
    private FrameLayout root;
    private Grid grid;
    private LinearLayout notes;
    private TextView clock;
    private final Handler handler = new Handler();
    private float d;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (root == null) return;
            if (clock != null) clock.setText(now());
            if (grid != null) grid.invalidate();
            handler.postDelayed(this, 700);
        }
    };

    @Override protected void onServiceConnected() {
        self = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        d = getResources().getDisplayMetrics().density;
        actions = new Actions(this);
        addTriggers();
        updateFilters();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override public boolean onUnbind(Intent i) {
        close();
        for (View v : new View[] {left, right, eye, dim, awake}) remove(v);
        left = right = eye = dim = awake = null;
        self = null;
        return false;
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (wm == null) return;
        close();
        addTriggers();
    }

    private void remove(View v) {
        if (v != null) try { wm.removeView(v); } catch (IllegalArgumentException ignored) { }
    }

    private int dp(float v) { return (int) (v * d); }

    void addTriggers() {
        remove(left);
        remove(right);
        int width = getResources().getDisplayMetrics().widthPixels;
        int leftWidth = width * Prefs.get(this).getInt("split", 60) / 100;
        left = trigger(leftWidth, Gravity.LEFT, false);
        right = trigger(width - leftWidth, Gravity.RIGHT, true);
    }

    private View trigger(int width, int side, final boolean quick) {
        View v = new View(this);
        v.setOnTouchListener(new View.OnTouchListener() {
            float y;
            @Override public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) y = e.getRawY();
                else if (e.getAction() == MotionEvent.ACTION_MOVE && e.getRawY() - y > dp(24)) show(quick);
                return true;
            }
        });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(width, dp(Prefs.get(this).getInt("height", 28)), OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | side;
        wm.addView(v, lp);
        return v;
    }

    private View filter(View old, boolean wanted, int color, int extraFlags) {
        if (!wanted) { remove(old); return null; }
        if (old != null) return old;
        View v = new View(this);
        v.setBackgroundColor(color);
        wm.addView(v, new WindowManager.LayoutParams(-1, -1, OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | extraFlags,
                PixelFormat.TRANSLUCENT));
        return v;
    }

    void updateFilters() {
        eye = filter(eye, actions.on("eye"), 0x33FF8A00, 0);
        dim = filter(dim, actions.on("dim"), 0x80000000, 0);
        awake = filter(awake, actions.on("awake"), Color.TRANSPARENT, WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    void later(final int action, int delay) {
        handler.postDelayed(new Runnable() {
            @Override public void run() { performGlobalAction(action); }
        }, delay);
    }

    void close() {
        handler.removeCallbacks(tick);
        if (grid != null) grid.save();
        remove(root);
        root = null;
        grid = null;
        notes = null;
        clock = null;
    }

    private String now() {
        Date n = new Date();
        return DateFormat.getTimeFormat(this).format(n) + "   " + DateFormat.format("EEE, d MMM", n);
    }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private GradientDrawable pill(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private TextView button(String label, View.OnClickListener click) {
        TextView b = text(label, 14, Color.WHITE);
        b.setBackground(pill(0x33FFFFFF, 20));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    void show(final boolean quick) {
        if (root != null) return;
        boolean together = Prefs.get(this).getBoolean("together", false);
        root = new FrameLayout(this) {
            float y;
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                    if (e.getAction() == KeyEvent.ACTION_UP) PanelService.this.close();
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
            // Swipe up on the bottom strip to close
            @Override public boolean dispatchTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) y = e.getY();
                if (e.getAction() == MotionEvent.ACTION_UP && y > getHeight() - dp(90) && y - e.getY() > dp(60)) {
                    PanelService.this.close();
                    return true;
                }
                return super.dispatchTouchEvent(e);
            }
        };
        int alpha = Prefs.get(this).getInt("opacity", 92) * 255 / 100;
        root.setBackgroundColor((alpha << 24) | 0x10141F);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(12), dp(34), dp(12), dp(8));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        clock = text(now(), 18, Color.WHITE);
        header.addView(clock, new LinearLayout.LayoutParams(0, -2, 1));
        if (quick || together) {
            header.addView(button("Edit", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    grid.editing = !grid.editing;
                    ((TextView) v).setText(grid.editing ? "Done" : "Edit");
                    grid.save();
                    grid.invalidate();
                    View bar = root.findViewWithTag("editbar");
                    bar.setVisibility(grid.editing ? View.VISIBLE : View.GONE);
                }
            }));
            header.addView(button("\u23FB", new View.OnClickListener() {
                @Override public void onClick(View v) { actions.tap("power"); }
            }));
            header.addView(button("\u2699", new View.OnClickListener() {
                @Override public void onClick(View v) { actions.open(new Intent(PanelService.this, MainActivity.class)); }
            }));
        }
        column.addView(header);

        LinearLayout editBar = new LinearLayout(this);
        editBar.setTag("editbar");
        editBar.setGravity(Gravity.CENTER);
        editBar.setPadding(0, dp(8), 0, 0);
        editBar.addView(button("+ Add controls", new View.OnClickListener() {
            @Override public void onClick(View v) { chooser(); }
        }));
        editBar.addView(button("Reset", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Prefs.get(PanelService.this).edit().remove("layout").apply();
                grid.load();
            }
        }));
        editBar.setVisibility(View.GONE);
        column.addView(editBar);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(12), 0, dp(12));
        if (quick || together) {
            grid = new Grid(this, actions);
            body.addView(grid);
        }
        if (!quick || together) {
            notes = new LinearLayout(this);
            notes.setOrientation(LinearLayout.VERTICAL);
            body.addView(notes);
        }
        scroll.addView(body);
        column.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView handle = text("\u2501\u2501\u2501", 16, 0x88FFFFFF);
        handle.setGravity(Gravity.CENTER);
        handle.setPadding(0, dp(12), 0, dp(12));
        handle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { close(); }
        });
        column.addView(handle);

        int width = getResources().getDisplayMetrics().widthPixels;
        root.addView(column, new FrameLayout.LayoutParams(Math.min(width, dp(460)), -1, Gravity.CENTER_HORIZONTAL));
        root.setFocusableInTouchMode(true);
        wm.addView(root, new WindowManager.LayoutParams(-1, -1, OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT));
        root.requestFocus();
        root.setTranslationY(-dp(80));
        root.setAlpha(0);
        root.animate().translationY(0).alpha(1).setDuration(180);
        notificationsChanged();
        handler.post(tick);
    }

    private void chooser() {
        final ScrollView sheet = new ScrollView(this);
        sheet.setBackgroundColor(0xFA10141F);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(24), dp(48), dp(24), dp(24));
        list.addView(text("Add controls", 20, Color.WHITE));
        for (final String id : Actions.IDS) {
            if (grid.has(id) || !Actions.supported(id)) continue;
            TextView row = text("+  " + actions.label(id), 17, Color.WHITE);
            row.setPadding(0, dp(14), 0, dp(14));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { grid.add(id); root.removeView(sheet); }
            });
            list.addView(row);
        }
        TextView cancel = text("Cancel", 17, Prefs.accent(this));
        cancel.setPadding(0, dp(20), 0, dp(20));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { root.removeView(sheet); }
        });
        list.addView(cancel);
        sheet.addView(list);
        root.addView(sheet);
    }

    void notificationsChanged() {
        if (notes == null) return;
        notes.removeAllViews();
        final NotifService n = NotifService.self;
        if (n == null) {
            TextView t = text("Tap to allow notification access", 14, Color.WHITE);
            t.setPadding(dp(16), dp(20), dp(16), dp(20));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { actions.open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
            });
            notes.addView(t);
            return;
        }
        StatusBarNotification[] all;
        try { all = n.getActiveNotifications(); } catch (RuntimeException e) { return; }
        if (all == null) return;
        int shown = 0;
        for (final StatusBarNotification sbn : all) {
            final Notification note = sbn.getNotification();
            CharSequence title = note.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence body = note.extras.getCharSequence(Notification.EXTRA_TEXT);
            if ((title == null && body == null) || (note.flags & 0x200) != 0) continue; // skip group summaries
            shown++;
            String app = sbn.getPackageName();
            try { app = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(app, 0)).toString(); }
            catch (Exception ignored) { }

            LinearLayout card = new LinearLayout(this);
            card.setBackground(pill(0x26FFFFFF, 22));
            card.setPadding(dp(16), dp(12), dp(8), dp(12));
            LinearLayout words = new LinearLayout(this);
            words.setOrientation(LinearLayout.VERTICAL);
            words.addView(text(app, 11, 0x99FFFFFF));
            if (title != null) words.addView(text(title.toString(), 15, Color.WHITE));
            if (body != null) {
                TextView b = text(body.toString(), 13, 0xCCFFFFFF);
                b.setMaxLines(3);
                words.addView(b);
            }
            card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            if (sbn.isClearable()) {
                TextView x = text("\u2715", 16, 0x99FFFFFF);
                x.setPadding(dp(12), dp(8), dp(12), dp(8));
                x.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { n.cancelNotification(sbn.getKey()); }
                });
                card.addView(x);
            }
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (note.contentIntent == null) return;
                    try {
                        note.contentIntent.send();
                        if ((note.flags & Notification.FLAG_AUTO_CANCEL) != 0) n.cancelNotification(sbn.getKey());
                        close();
                    } catch (PendingIntent.CanceledException ignored) { }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(dp(5), dp(8), dp(5), 0);
            notes.addView(card, lp);
        }
        if (shown == 0) {
            TextView t = text("No notifications", 14, 0x99FFFFFF);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(32), 0, dp(32));
            notes.addView(t);
        } else {
            LinearLayout bar = new LinearLayout(this);
            bar.setGravity(Gravity.RIGHT);
            bar.setPadding(0, dp(12), dp(5), 0);
            bar.addView(button("Clear all", new View.OnClickListener() {
                @Override public void onClick(View v) { n.cancelAllNotifications(); }
            }));
            notes.addView(bar);
        }
    }
}
