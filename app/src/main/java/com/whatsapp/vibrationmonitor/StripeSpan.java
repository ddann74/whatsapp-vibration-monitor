package com.whatsapp.vibrationmonitor;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.text.style.LeadingMarginSpan;

/** A coloured bar down the left of a whole message, however many lines it wraps to. */
final class StripeSpan implements LeadingMarginSpan {

    private final int color;
    private final int width;
    private final int gap;

    StripeSpan(int color, float density) {
        this.color = color;
        width = Math.round(4 * density);
        gap = Math.round(8 * density);
    }

    @Override
    public int getLeadingMargin(boolean first) { return width + gap; }

    @Override
    public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom,
                                  CharSequence text, int start, int end, boolean first, Layout layout) {
        int before = p.getColor();
        p.setColor(color);
        c.drawRect(Math.min(x, x + dir * width), top, Math.max(x, x + dir * width), bottom, p);
        p.setColor(before);
    }
}
