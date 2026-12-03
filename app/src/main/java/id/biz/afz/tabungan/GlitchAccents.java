package id.biz.afz.tabungan;

import android.graphics.Canvas;
import android.graphics.Paint;

final class GlitchAccents {
    static final int RED = 0xffff4767;
    static final int BLUE = 0xff3bd9ff;

    private GlitchAccents() {}

    static float pulse(float phase, float start, float end) {
        if (phase <= start || phase >= end) return 0;
        return (float) Math.sin(Math.PI * (phase - start) / (end - start));
    }

    static void drawSlices(Canvas canvas, Paint paint, float x, float y, float width, float intensity) {
        if (intensity <= 0) return;
        paint.setColor(RED);
        paint.setAlpha(Math.round(178 * intensity));
        canvas.drawRect(x - 5, y, x + width * 0.66f, y + 2, paint);
        canvas.drawRect(x + width * 0.53f, y + 15, x + width + 6, y + 17, paint);
        paint.setColor(BLUE);
        paint.setAlpha(Math.round(178 * intensity));
        canvas.drawRect(x + 5, y + 4, x + width * 0.72f, y + 6, paint);
        canvas.drawRect(x + width * 0.53f, y + 19, x + width + 11, y + 21, paint);
        paint.setAlpha(255);
    }
}
