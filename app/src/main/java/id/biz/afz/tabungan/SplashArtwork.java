package id.biz.afz.tabungan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class SplashArtwork extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    SplashArtwork(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float scale = Math.min(getWidth() / 360f, getHeight() / 300f);
        canvas.save();
        canvas.translate((getWidth() - 360 * scale) * 0.67f, (getHeight() - 300 * scale) * 0.43f);
        canvas.scale(scale, scale);

        canvas.save();
        canvas.rotate(13, 139, 182);
        paint.setColor(0xff283332);
        canvas.drawRoundRect(22, 119, 254, 246, 14, 14, paint);
        paint.setColor(0xff4d5955);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        canvas.drawRoundRect(22, 119, 254, 246, 14, 14, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();

        canvas.rotate(-12, 214, 118);
        paint.setColor(0xff99e5ba);
        canvas.drawRoundRect(94, 54, 335, 182, 14, 14, paint);
        paint.setColor(0xff25453a);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        canvas.drawRoundRect(113, 74, 141, 94, 4, 4, paint);
        canvas.drawLine(122, 75, 122, 93, paint);
        canvas.drawLine(132, 75, 132, 93, paint);
        canvas.drawLine(114, 84, 140, 84, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(114, 146, 154, 150, 2, 2, paint);
        canvas.restore();
    }
}
