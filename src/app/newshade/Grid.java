package app.newshade;

import android.content.Context;
import android.graphics.*;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.content.ComponentName;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/** The quick panel: a 4 column grid of tiles, sliders and the media card, with an edit mode. */
final class Grid extends View {
    static final int COLS = 4;
    static final String DEFAULT = "wifi:2:1,bt:2:1,media:4:2,bright:4:1,volume:4:1,sound:1:1,dnd:1:1,torch:1:1,rotate:1:1,"
            + "data:1:1,air:1:1,location:1:1,saver:1:1,eye:1:1,dim:1:1,hotspot:1:1,dark:1:1";

    static final class Item {
        final String id; int w, h; final RectF r = new RectF(); int col, row;
        Item(String id, int w, int h) { this.id = id; this.w = w; this.h = h; }
    }

    final List<Item> items = new ArrayList<Item>();
    boolean editing;
    private final PanelService s;
    private final Actions a;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint t = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private float cw, ch, downX, downY;
    private Item held;
    private boolean moved, resizing, dragging, sliding;
    private final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (held == null) return;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (editing) { dragging = true; getParent().requestDisallowInterceptTouchEvent(true); invalidate(); }
            else { Item i = held; held = null; a.settings(i.id); }
        }
    };

    Grid(PanelService s, Actions a) {
        super(s);
        this.s = s;
        this.a = a;
        d = getResources().getDisplayMetrics().density;
        load();
    }

    static boolean slider(String id) { return id.equals("bright") || id.equals("volume"); }

    void load() {
        items.clear();
        for (String part : Prefs.get(s).getString("layout", DEFAULT).split(",")) {
            String[] f = part.split(":");
            if (f.length == 3 && Actions.supported(f[0])) items.add(new Item(f[0], Integer.parseInt(f[1]), Integer.parseInt(f[2])));
        }
        requestLayout();
        invalidate();
    }

    void save() {
        StringBuilder b = new StringBuilder();
        for (Item i : items) b.append(i.id).append(':').append(i.w).append(':').append(i.h).append(',');
        Prefs.get(s).edit().putString("layout", b.toString()).apply();
    }

    void add(String id) {
        items.add(id.equals("media") ? new Item(id, 4, 2) : slider(id) ? new Item(id, 4, 1) : new Item(id, 1, 1));
        save();
        requestLayout();
        invalidate();
    }

    boolean has(String id) {
        for (Item i : items) if (i.id.equals(id)) return true;
        return false;
    }

    /** First free slot, scanning in list order. Returns the number of rows used. */
    private int pack() {
        List<boolean[]> used = new ArrayList<boolean[]>();
        int rows = 0;
        for (Item i : items) {
            search:
            for (int row = 0; ; row++) {
                while (used.size() < row + i.h) used.add(new boolean[COLS]);
                for (int col = 0; col + i.w <= COLS; col++) {
                    boolean free = true;
                    for (int y = row; y < row + i.h; y++)
                        for (int x = col; x < col + i.w; x++) free &= !used.get(y)[x];
                    if (!free) continue;
                    for (int y = row; y < row + i.h; y++)
                        for (int x = col; x < col + i.w; x++) used.get(y)[x] = true;
                    i.col = col;
                    i.row = row;
                    rows = Math.max(rows, row + i.h);
                    break search;
                }
            }
        }
        return rows;
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws);
        cw = w / (float) COLS;
        ch = Math.min(cw, 92 * d);
        setMeasuredDimension(w, (int) (pack() * ch + 8 * d));
    }

    private void box(Canvas c, RectF r, float radius, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRoundRect(r, radius, radius, p);
    }

    private void text(Canvas c, String s, float x, float y, float max, float sp, int color, Paint.Align align) {
        t.setTextSize(sp * d);
        t.setColor(color);
        t.setTextAlign(align);
        c.drawText(TextUtils.ellipsize(s, t, max, TextUtils.TruncateAt.END).toString(), x, y, t);
    }

    @Override protected void onDraw(Canvas c) {
        pack();
        int accent = Prefs.accent(s);
        boolean squircle = Prefs.get(s).getBoolean("square", false);
        for (Item i : items) {
            float m = 5 * d;
            i.r.set(i.col * cw + m, i.row * ch + m, (i.col + i.w) * cw - m, (i.row + i.h) * ch - m);
            RectF r = i.r;
            float round = Math.min(r.height() / 2, 28 * d);
            boolean on = a.on(i.id);
            if (slider(i.id)) drawSlider(c, i, round);
            else if (i.id.equals("media")) drawMedia(c, i);
            else if (i.w == 1 && i.h == 1) {
                float rad = Math.min(r.width(), r.height()) * .34f;
                float cy = r.top + rad + 2 * d;
                box(c, new RectF(r.centerX() - rad, cy - rad, r.centerX() + rad, cy + rad),
                        squircle ? rad * .55f : rad, on ? accent : 0x33FFFFFF);
                Icons.draw(c, i.id, r.centerX(), cy, rad * 1.1f, Color.WHITE);
                text(c, a.label(i.id), r.centerX(), r.bottom - d, cw - 2 * d, 10.5f, 0xDDFFFFFF, Paint.Align.CENTER);
            } else {
                box(c, r, round, 0x26FFFFFF);
                float rad = 20 * d, x = r.left + 12 * d + rad;
                float cy = i.h > 1 ? r.top + 12 * d + rad : r.centerY();
                box(c, new RectF(x - rad, cy - rad, x + rad, cy + rad), squircle ? rad * .55f : rad, on ? accent : 0x33FFFFFF);
                Icons.draw(c, i.id, x, cy, rad * 1.15f, Color.WHITE);
                if (i.h > 1) text(c, a.label(i.id), r.left + 14 * d, r.bottom - 16 * d, r.width() - 24 * d, 14, Color.WHITE, Paint.Align.LEFT);
                else text(c, a.label(i.id), x + rad + 10 * d, cy + 5 * d, r.right - x - rad - 18 * d, 14, Color.WHITE, Paint.Align.LEFT);
            }
            if (editing) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f * d);
                p.setColor(dragging && i == held ? accent : 0x66FFFFFF);
                c.drawRoundRect(r, 16 * d, 16 * d, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFE5484D);
                c.drawCircle(r.left + 8 * d, r.top + 8 * d, 9 * d, p);
                p.setColor(Color.WHITE);
                c.drawRect(r.left + 4 * d, r.top + 7 * d, r.left + 12 * d, r.top + 9 * d, p);
                c.drawCircle(r.right - 8 * d, r.bottom - 8 * d, 9 * d, p);
                p.setColor(accent);
                c.drawCircle(r.right - 8 * d, r.bottom - 8 * d, 4 * d, p);
            }
        }
    }

    private void drawSlider(Canvas c, Item i, float round) {
        RectF r = i.r;
        box(c, r, round, 0x26FFFFFF);
        boolean vertical = i.h > i.w;
        float f = a.level(i.id);
        c.save();
        Path clip = new Path();
        clip.addRoundRect(r, round, round, Path.Direction.CW);
        c.clipPath(clip);
        RectF fill = vertical ? new RectF(r.left, r.bottom - r.height() * f, r.right, r.bottom)
                : new RectF(r.left, r.top, r.left + r.width() * f, r.bottom);
        box(c, fill, 0, 0xCCFFFFFF);
        c.restore();
        float x = vertical ? r.centerX() : r.left + 26 * d, y = vertical ? r.bottom - 26 * d : r.centerY();
        Icons.draw(c, i.id, x, y, 24 * d, f > (vertical ? 26 * d / r.height() : 26 * d / r.width()) ? 0xFF1C2230 : Color.WHITE);
    }

    private MediaController media() {
        if (NotifService.self == null) return null;
        try {
            List<MediaController> l = ((MediaSessionManager) s.getSystemService(Context.MEDIA_SESSION_SERVICE))
                    .getActiveSessions(new ComponentName(s, NotifService.class));
            return l.isEmpty() ? null : l.get(0);
        } catch (SecurityException e) { return null; }
    }

    private static boolean playing(MediaController m) {
        return m != null && m.getPlaybackState() != null && m.getPlaybackState().getState() == PlaybackState.STATE_PLAYING;
    }

    private void drawMedia(Canvas c, Item i) {
        RectF r = i.r;
        box(c, r, 24 * d, 0x26FFFFFF);
        MediaController m = media();
        MediaMetadata md = m == null ? null : m.getMetadata();
        String title = md == null ? null : md.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = md == null ? null : md.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (title == null) title = NotifService.self == null ? "Allow notification access" : "Nothing playing";
        text(c, title, r.left + 16 * d, r.top + 28 * d, r.width() - 30 * d, 14, Color.WHITE, Paint.Align.LEFT);
        if (artist != null) text(c, artist, r.left + 16 * d, r.top + 46 * d, r.width() - 30 * d, 12, 0x99FFFFFF, Paint.Align.LEFT);
        float y = r.bottom - 28 * d, gap = r.width() / 4;
        Icons.draw(c, "prev", r.centerX() - gap, y, 24 * d, Color.WHITE);
        Icons.draw(c, playing(m) ? "pause" : "play", r.centerX(), y, 28 * d, Color.WHITE);
        Icons.draw(c, "next", r.centerX() + gap, y, 24 * d, Color.WHITE);
    }

    private void mediaTap(Item i, float x) {
        MediaController m = media();
        if (m == null) {
            if (NotifService.self == null) a.open(new android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            return;
        }
        float third = (x - i.r.left) / i.r.width();
        if (third < .375f) m.getTransportControls().skipToPrevious();
        else if (third > .625f) m.getTransportControls().skipToNext();
        else if (playing(m)) m.getTransportControls().pause();
        else m.getTransportControls().play();
    }

    private Item at(float x, float y) {
        for (Item i : items) if (i.r.contains(x, y)) return i;
        return null;
    }

    private void slide(float x, float y) {
        RectF r = held.r;
        a.level(held.id, held.h > held.w ? (r.bottom - y) / r.height() : (x - r.left) / r.width());
        invalidate();
    }

    /** Sliders: 1-4 wide, 1-3 tall. Media: half or full width. Tiles: up to 4x2. */
    private void resize(Item i, float x, float y) {
        int w = Math.max(1, Math.min(COLS, Math.round((x - i.col * cw) / cw)));
        int h = Math.max(1, Math.min(slider(i.id) ? 3 : 2, Math.round((y - i.row * ch) / ch)));
        if (i.id.equals("media")) { w = w > 2 ? 4 : 2; h = 2; }
        if (w == i.w && h == i.h) return;
        i.w = w;
        i.h = h;
        requestLayout();
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                held = at(x, y);
                downX = x;
                downY = y;
                moved = resizing = dragging = sliding = false;
                if (held == null) return true;
                if (editing && x > held.r.right - 28 * d && y > held.r.bottom - 28 * d) {
                    resizing = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                } else if (editing || !(slider(held.id) || held.id.equals("media"))) {
                    postDelayed(longPress, 400);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (held == null) return true;
                float dx = Math.abs(x - downX), dy = Math.abs(y - downY);
                if (!moved && Math.max(dx, dy) > 8 * d) {
                    moved = true;
                    if (!dragging) removeCallbacks(longPress);
                    if (!editing && slider(held.id) && (held.h > held.w ? dy > dx : dx > dy)) {
                        sliding = true;
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                }
                if (resizing) resize(held, x, y);
                else if (sliding) slide(x, y);
                else if (dragging) {
                    Item over = at(x, y);
                    if (over != null && over != held) {
                        int to = items.indexOf(over);
                        items.remove(held);
                        items.add(to, held);
                        pack();
                        requestLayout();
                        invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                if (held != null && !moved && !dragging) {
                    if (editing) {
                        if (x < held.r.left + 28 * d && y < held.r.top + 28 * d) {
                            items.remove(held);
                            requestLayout();
                        }
                    } else if (slider(held.id)) slide(x, y);
                    else if (held.id.equals("media")) mediaTap(held, x);
                    else a.tap(held.id);
                }
                if (editing) save();
                held = null;
                dragging = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                if (editing) save();
                held = null;
                dragging = false;
                invalidate();
                return true;
        }
        return true;
    }
}
