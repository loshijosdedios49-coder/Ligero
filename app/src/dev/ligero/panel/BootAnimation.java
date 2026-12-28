// SPDX-License-Identifier: GPL-3.0-or-later

package dev.ligero.panel;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * What the panel shows while iOS is not there yet: Ligero's own picture, a phone outline that
 * draws itself and a feather that drifts down into it, swaying, and settles. Then the feather
 * breathes gently while the system starts. Original artwork of this fork (see TRADEMARKS.md:
 * a changed version carries its own picture).
 *
 * The picture is a function of the time alone and is drawn in its own units: WIDTH wide, its
 * middle at x = 0, y grows downwards. The API (INTRO, WIDTH, TOP, BOTTOM, draw) is the one
 * PanelView expects.
 */
final class BootAnimation {
    /** Seconds after which the story has been told; from then on the picture only idles. */
    static final float INTRO = 2.6f;
    /** The picture's width and how far it reaches above and below the origin. */
    static final float WIDTH = 232, TOP = -150, BOTTOM = 74;

    private static final int WHITE = 0xFFF5F5F7, SKY = 0xFF7FD1FF;
    private static final float OUTLINE_END = 0.9f, FALL_START = 0.5f, LANDED = 2.2f;
    // The phone outline, in picture units.
    private static final float PH_W = 120, PH_TOP = -146, PH_BOTTOM = 70, PH_R = 22;

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final android.graphics.PathMeasure measure = new android.graphics.PathMeasure();
    private final Path part = new Path();

    BootAnimation() {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
    }

    void draw(Canvas c, float cx, float cy, float unit, float t) {
        c.save();
        c.translate(cx, cy);
        c.scale(unit, unit);
        drawOutline(c, t);
        drawFeather(c, t);
        c.restore();
    }

    private void drawOutline(Canvas c, float t) {
        path.reset();
        path.addRoundRect(-PH_W / 2, PH_TOP, PH_W / 2, PH_BOTTOM, PH_R, PH_R, Path.Direction.CW);
        measure.setPath(path, true);
        float u = smooth(clamp(t / OUTLINE_END));
        part.reset();
        measure.getSegment(0, measure.getLength() * u, part, true);
        stroke.setColor(WHITE);
        stroke.setStrokeWidth(7);
        stroke.setAlpha((int) (255 * Math.min(1, u * 1.5f)));
        c.drawPath(part, stroke);
    }

    private void drawFeather(Canvas c, float t) {
        if (t < FALL_START) return;
        float u = clamp((t - FALL_START) / (LANDED - FALL_START));
        float fall = cubicOut(u);
        // Drifts down from above the phone, swaying less and less as it lands.
        float sway = (1 - fall) * 34 * (float) Math.sin(u * 3 * Math.PI);
        float y = lerp(-230, -38, fall);
        float tilt = (1 - fall) * 28 * (float) Math.sin(u * 3 * Math.PI + 0.6);
        float breath = t > LANDED ? 1 + 0.03f * (float) Math.sin((t - LANDED) * 2.2) : 1;
        c.save();
        c.translate(sway, y);
        c.rotate(-24 + tilt);
        c.scale(breath, breath);
        path.reset();
        // The vane: two curved edges meeting at the tip and at the quill.
        path.moveTo(0, -74);
        path.cubicTo(30, -50, 30, 20, 4, 58);
        path.lineTo(-4, 58);
        path.cubicTo(-30, 20, -30, -50, 0, -74);
        path.close();
        fill.setColor(SKY);
        fill.setAlpha((int) (255 * Math.min(1, u * 3)));
        c.drawPath(path, fill);
        // The shaft and a few barbs.
        stroke.setColor(WHITE);
        stroke.setStrokeWidth(4);
        stroke.setAlpha(fill.getAlpha());
        c.drawLine(0, -66, 0, 82, stroke);
        stroke.setStrokeWidth(2.5f);
        for (int i = 0; i < 4; i++) {
            float by = -40 + i * 22;
            c.drawLine(0, by, 16, by - 12, stroke);
            c.drawLine(0, by + 8, -16, by - 4, stroke);
        }
        c.restore();
    }

    private static float clamp(float u) { return u < 0 ? 0 : u > 1 ? 1 : u; }
    private static float lerp(float a, float b, float u) { return a + (b - a) * u; }
    private static float smooth(float u) { return u * u * (3 - 2 * u); }
    private static float cubicOut(float u) { float v = 1 - u; return 1 - v * v * v; }
}
