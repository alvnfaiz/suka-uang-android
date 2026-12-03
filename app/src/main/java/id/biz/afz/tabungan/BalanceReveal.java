package id.biz.afz.tabungan;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;
import java.text.NumberFormat;
import java.util.Locale;

final class BalanceReveal extends TextView {
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String digits = "";
    private float phase = 1;
    private ValueAnimator animation;
    private final NumberFormat rupiah = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"));

    BalanceReveal(Context context) {
        super(context);
    }

    void reveal() {
        if (!isAttachedToWindow() || !ValueAnimator.areAnimatorsEnabled()) return;
        if (animation != null) animation.cancel();
        digits = getText().toString().replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return;
        setPhase(0);
        animation = ValueAnimator.ofFloat(0, 1);
        animation.setDuration(Math.min(2400, Math.max(650, digits.length() * 245L)));
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(timer -> setPhase((float) timer.getAnimatedValue()));
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animator) {
                setPhase(1);
                animation = null;
            }
        });
        animation.start();
    }

    void revealIncrease(long from, long to) {
        if (animation != null) animation.cancel();
        String destination = "Rp" + rupiah.format(to);
        if (!isAttachedToWindow() || !ValueAnimator.areAnimatorsEnabled() || from >= to) {
            setText(destination);
            return;
        }
        setText("Rp" + rupiah.format(from));
        animation = ValueAnimator.ofFloat(0f, 1f);
        animation.setDuration(900);
        animation.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animation.addUpdateListener(timer -> {
            long increase = Math.min(to - from, Math.round((to - from) * (double) (float) timer.getAnimatedValue()));
            setText("Rp" + rupiah.format(from + increase));
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animator) {
                setText(destination);
                animation = null;
            }
        });
        animate().cancel();
        setTranslationY(getTextSize() * 0.26f);
        animate().translationY(0).setDuration(360).start();
        animation.start();
    }

    private void setPhase(float phase) {
        this.phase = phase;
        invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        if (animation != null) animation.cancel();
        animate().cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        Layout layout = getLayout();
        if (phase >= 1 || digits.isEmpty() || layout == null || layout.getLineCount() != 1) {
            super.onDraw(canvas);
            return;
        }

        float position = phase * digits.length();
        int activeDigit = Math.min(digits.length() - 1, (int) position);
        float progress = Math.min(1, (position - activeDigit) / 0.78f);
        String visible = formattedPrefix(digits, activeDigit + 1);
        String prefix = visible.substring(0, visible.length() - 1);
        float baseline = getBaseline();
        glyph.set(getPaint());
        glyph.setColor(getCurrentTextColor());
        int save = canvas.save();
        canvas.translate(getCompoundPaddingLeft(), 0);
        canvas.drawText(prefix, 0, baseline, glyph);
        float x = glyph.measureText(prefix) + glyph.measureText("0") / 2;
        drawDigit(canvas, digits.charAt(activeDigit) - '0', progress, x, baseline);
        canvas.restoreToCount(save);
    }

    static String formattedPrefix(String digits, int length) {
        StringBuilder value = new StringBuilder("Rp");
        for (int index = 0; index < length; index++) {
            if (index > 0 && (length - index) % 3 == 0) value.append('.');
            value.append(digits.charAt(index));
        }
        return value.toString();
    }

    private void drawDigit(Canvas canvas, int digit, float progress, float x, float baseline) {
        int steps = 4;
        float position = steps * (1 - (1 - progress) * (1 - progress));
        int step = (int) position;
        float offset = position - step;
        int current = (digit + 10 - steps + step) % 10;
        float line = glyph.descent() - glyph.ascent();
        float glitch = GlitchAccents.pulse(progress, 0.06f, 0.65f);
        int save = canvas.save();
        canvas.clipRect(0, baseline + glyph.ascent(), getWidth(), baseline + glyph.descent());
        glyph.setTextAlign(Paint.Align.CENTER);
        paintDigit(canvas, current, x, baseline - offset * line, glitch);
        if (offset > 0) paintDigit(canvas, (current + 1) % 10, x, baseline + (1 - offset) * line, glitch);
        glyph.setTextAlign(Paint.Align.LEFT);
        canvas.restoreToCount(save);
    }

    private void paintDigit(Canvas canvas, int digit, float x, float y, float glitch) {
        String text = Integer.toString(digit);
        if (glitch > 0) {
            float shift = getTextSize() * 0.039f * glitch;
            glyph.setColor(GlitchAccents.RED);
            glyph.setAlpha(Math.round(155 * glitch));
            canvas.drawText(text, x - shift, y + shift, glyph);
            glyph.setColor(GlitchAccents.BLUE);
            glyph.setAlpha(Math.round(155 * glitch));
            canvas.drawText(text, x + shift, y - shift, glyph);
        }
        glyph.setColor(getCurrentTextColor());
        canvas.drawText(text, x, y, glyph);
    }
}
