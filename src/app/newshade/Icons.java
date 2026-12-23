package app.newshade;

import android.graphics.*;

/** Original line icons, drawn on a 24x24 grid. */
final class Icons {
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static Canvas c;

    static void draw(Canvas canvas, String id, float cx, float cy, float size, int color) {
        c = canvas;
        c.save();
        c.translate(cx - size / 2, cy - size / 2);
        c.scale(size / 24, size / 24);
        p.setColor(color);
        p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);
        switch (id) {
            case "wifi": arc(12, 18, 14, 225, 90); arc(12, 18, 9, 225, 90); arc(12, 18, 4, 225, 90); dot(12, 19); break;
            case "bt": path(7,7, 17,17, 12,22, 12,2, 17,7, 7,17); break;
            case "data": path(8,19, 8,5, 4,9); path(16,5, 16,19, 20,15); break;
            case "sound": case "volume": path(4,9, 8,9, 13,5, 13,19, 8,15, 4,15, 4,9); arc(12,12,4,-45,90); arc(12,12,8,-45,90); break;
            case "dnd": circle(12,12,9); line(7,12,17,12); break;
            case "torch": path(8,3, 16,3, 16,7, 14,10, 14,21, 10,21, 10,10, 8,7, 8,3); line(12,12,12,14); break;
            case "rotate": arc(12,12,8,30,130); arc(12,12,8,210,130); path(4,19, 5,15, 9,16); path(20,5, 19,9, 15,8); break;
            case "air": path(12,2, 13.5f,4, 13.5f,9, 21,14, 21,16, 13.5f,13.5f, 13.5f,18, 16,20, 16,22, 12,21, 8,22, 8,20, 10.5f,18, 10.5f,13.5f, 3,16, 3,14, 10.5f,9, 10.5f,4, 12,2); break;
            case "location": arc(12,9,7,150,240); path(5.9f,12.5f, 12,22, 18.1f,12.5f); circle(12,9,2.5f); break;
            case "hotspot": dot(12,12); arc(12,12,5,135,90); arc(12,12,5,-45,90); arc(12,12,9,135,90); arc(12,12,9,-45,90); break;
            case "saver": path(8,5, 16,5, 16,22, 8,22, 8,5); line(10,2.5f,14,2.5f); line(12,10,12,17); line(8.5f,13.5f,15.5f,13.5f); break;
            case "eye": arc(12,21,13,235,70); arc(12,3,13,55,70); circle(12,12,2.5f); break;
            case "dim": circle(12,12,4); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; dot(12 + (float)Math.cos(a)*9, 12 + (float)Math.sin(a)*9); } break;
            case "bright": circle(12,12,4.5f); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; line(12 + (float)Math.cos(a)*7.5f, 12 + (float)Math.sin(a)*7.5f, 12 + (float)Math.cos(a)*10, 12 + (float)Math.sin(a)*10); } break;
            case "autobright": path(6,18, 12,5, 18,18); line(8.5f,13,15.5f,13); break;
            case "awake": path(3,5, 21,5, 21,17, 3,17, 3,5); line(9,21,15,21); dot(12,11); break;
            case "dark": arc(12,12,9,40,280); arc(19,8,7,100,115); break;
            case "sync": arc(12,12,8,190,150); arc(12,12,8,10,150); path(20,5, 20,10, 15,10); path(4,19, 4,14, 9,14); break;
            case "nfc": path(5,19, 5,5, 19,19, 19,5); break;
            case "shot": path(4,9, 4,4, 9,4); path(15,4, 20,4, 20,9); path(20,15, 20,20, 15,20); path(9,20, 4,20, 4,15); break;
            case "lock": path(5,11, 19,11, 19,21, 5,21, 5,11); arc(12,8,4,180,180); line(8,8,8,11); line(16,8,16,11); break;
            case "power": arc(12,13,8,-60,300); line(12,2,12,11); break;
            case "camera": path(3,7, 8,7, 10,4, 14,4, 16,7, 21,7, 21,20, 3,20, 3,7); circle(12,13,3.5f); break;
            case "calc": path(5,3, 19,3, 19,21, 5,21, 5,3); line(8,7,16,7); dot(8,12); dot(12,12); dot(16,12); dot(8,17); dot(12,17); dot(16,17); break;
            case "alarm": circle(12,13,8); path(12,9, 12,13, 15,15); line(3,6,6,3); line(18,3,21,6); break;
            case "settings": circle(12,12,3); circle(12,12,7); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; line(12 + (float)Math.cos(a)*7, 12 + (float)Math.sin(a)*7, 12 + (float)Math.cos(a)*10, 12 + (float)Math.sin(a)*10); } break;
            case "edit": path(4,20, 5,15, 16,4, 20,8, 9,19, 4,20); break;
            case "prev": fill(); path(18,6, 9,12, 18,18); line(7,6,7,18); break;
            case "next": fill(); path(6,6, 15,12, 6,18); line(17,6,17,18); break;
            case "play": fill(); path(8,5, 19,12, 8,19, 8,5); break;
            case "pause": line(8,5,8,19); line(16,5,16,19); break;
            default: circle(12,12,8);
        }
        c.restore();
    }

    private static void fill() { p.setStyle(Paint.Style.FILL_AND_STROKE); }
    private static void line(float a, float b, float x, float y) { c.drawLine(a, b, x, y, p); }
    private static void circle(float x, float y, float r) { c.drawCircle(x, y, r, p); }
    private static void arc(float x, float y, float r, float from, float sweep) {
        c.drawArc(new RectF(x - r, y - r, x + r, y + r), from, sweep, false, p);
    }
    private static void dot(float x, float y) {
        Paint.Style old = p.getStyle();
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, 1.4f, p);
        p.setStyle(old);
    }
    private static void path(float... v) {
        Path path = new Path();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        c.drawPath(path, p);
    }
}
