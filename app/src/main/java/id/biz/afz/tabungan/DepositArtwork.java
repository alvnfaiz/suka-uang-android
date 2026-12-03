package id.biz.afz.tabungan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

final class DepositArtwork extends View {
    private static final float CENTER_X = 130;
    private static final float CENTER_Y = 108;
    private static final String ORBIT_TEXT = "SETORAN TERSIMPAN   /   ";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lettering = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path orbit = new Path();
    private float phase = 1;

    DepositArtwork(Context context, Typeface face) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        lettering.setTypeface(face);
        lettering.setTextSize(10.5f);
        orbit.addCircle(CENTER_X, CENTER_Y, 83, Path.Direction.CW);
    }

    void setPhase(float phase) {
        this.phase = phase;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float scale = Math.min(getWidth() / 260f, getHeight() / 216f);
        canvas.save();
        canvas.translate((getWidth() - 260 * scale) / 2, (getHeight() - 216 * scale) / 2);
        canvas.scale(scale, scale);

        float glitch = GlitchAccents.pulse(phase, 0.50f, 0.70f);
        drawOrbit(canvas, glitch);
        paint.setColor(0xff25403a);
        canvas.drawCircle(CENTER_X, CENTER_Y, 59, paint);
        canvas.save();
        canvas.translate(30, 21);
        canvas.scale(0.91f, 0.91f);
        drawCelengan(canvas, glitch);
        drawCash(canvas);
        canvas.restore();

        GlitchAccents.drawSlices(canvas, paint, 50, 98, 151, glitch);
        canvas.restore();
    }

    private void drawOrbit(Canvas canvas, float glitch) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        paint.setColor(0xff355851);
        canvas.drawCircle(CENTER_X, CENTER_Y, 71, paint);
        paint.setColor(0xff4c756c);
        canvas.drawArc(34, 12, 226, 204, 203, 72, false, paint);
        canvas.drawArc(34, 12, 226, 204, 23, 72, false, paint);
        paint.setStyle(Paint.Style.FILL);

        canvas.save();
        canvas.rotate(-116 + phase * 192, CENTER_X, CENTER_Y);
        drawOrbitText(canvas, 0, glitch);
        drawOrbitText(canvas, 261, glitch);
        canvas.restore();
    }

    private void drawOrbitText(Canvas canvas, float offset, float glitch) {
        if (glitch > 0) {
            lettering.setColor(GlitchAccents.RED);
            lettering.setAlpha(Math.round(148 * glitch));
            canvas.drawTextOnPath(ORBIT_TEXT, orbit, offset - 2, 2, lettering);
            lettering.setColor(GlitchAccents.BLUE);
            lettering.setAlpha(Math.round(148 * glitch));
            canvas.drawTextOnPath(ORBIT_TEXT, orbit, offset + 2, -2, lettering);
        }
        lettering.setColor(0xffa3edc9);
        canvas.drawTextOnPath(ORBIT_TEXT, orbit, offset, 0, lettering);
    }

    private void drawCelengan(Canvas canvas, float glitch) {
        float impact = Math.max(0, (phase - 0.51f) / 0.49f);
        float bounce = (float) (Math.sin(impact * Math.PI * 3) * (1 - impact) * 7);
        canvas.save();
        canvas.translate(0, bounce);
        if (glitch > 0) {
            paint.setColor(GlitchAccents.RED);
            paint.setAlpha(Math.round(glitch * 131));
            canvas.drawCircle(110 - glitch * 7, 103 + glitch * 2, 42, paint);
            paint.setColor(GlitchAccents.BLUE);
            paint.setAlpha(Math.round(glitch * 152));
            canvas.drawCircle(110 + glitch * 7, 103 - glitch * 2, 42, paint);
        }
        paint.setColor(0xff377f68);
        canvas.drawRoundRect(78, 119, 93, 144, 5, 5, paint);
        canvas.drawRoundRect(126, 119, 141, 144, 5, 5, paint);
        canvas.drawOval(137, 92, 162, 119, paint);
        paint.setColor(0xff76cba1);
        canvas.drawCircle(110, 103, 41, paint);
        paint.setColor(0xffa1e6bb);
        canvas.drawOval(79, 78, 107, 104, paint);
        paint.setColor(0xff235346);
        canvas.drawRoundRect(95, 71, 125, 76, 2.5f, 2.5f, paint);
        canvas.drawCircle(132, 95, 3, paint);
        paint.setColor(0xffc5f2d7);
        canvas.drawOval(143, 97, 162, 114, paint);
        paint.setColor(0xff316c59);
        canvas.drawCircle(150, 105, 1.8f, paint);
        canvas.drawCircle(156, 105, 1.8f, paint);
        canvas.restore();
    }

    private void drawCash(Canvas canvas) {
        if (phase < 0.57f) {
            float fall = phase / 0.57f;
            canvas.save();
            canvas.clipRect(64, 0, 156, 75);
            canvas.translate(110, 12 + 72 * fall * fall);
            canvas.rotate(-22 + fall * 36);
            paint.setColor(0xff167367);
            canvas.drawRoundRect(-19, -10, 19, 10, 4, 4, paint);
            paint.setColor(0xffa1f1bf);
            canvas.drawRoundRect(-16, -7, 16, 7, 2, 2, paint);
            paint.setColor(0xff26957c);
            canvas.drawCircle(0, 0, 4, paint);
            canvas.restore();
        } else {
            float burst = (phase - 0.57f) / 0.43f;
            for (int index = 0; index < 7; index++) {
                double angle = Math.PI + index * Math.PI / 6;
                float distance = 14 + burst * 36;
                float x = 110 + distance * (float) Math.cos(angle);
                float y = 70 + distance * (float) Math.sin(angle);
                paint.setColor(index % 2 == 0 ? GlitchAccents.RED : GlitchAccents.BLUE);
                paint.setAlpha((int) ((1 - burst) * 225));
                canvas.drawRect(x - 2, y - 1, x + 2, y + 1, paint);
            }
            paint.setAlpha(255);
        }
    }
}
