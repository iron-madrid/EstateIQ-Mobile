package com.estateiq.mobile.ui.detail;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.estateiq.mobile.R;

public class FairPriceBarView extends View {

    private Paint trackPaint;
    private Paint rangePaint;
    private Paint dotPaint;
    private Paint dotBorderPaint;

    private long askingPrice = 0;
    private long estimatedLow = 0;
    private long estimatedHigh = 0;
    private String verdict = "fair-value";

    private RectF rangeRect = new RectF();

    public FairPriceBarView(Context context) {
        super(context);
        init(context);
    }

    public FairPriceBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public FairPriceBarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.stone_15));
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dpToPx(2));

        rangePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rangePaint.setColor(ContextCompat.getColor(context, R.color.olive_20));
        rangePaint.setStyle(Paint.Style.FILL);

        dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setColor(ContextCompat.getColor(context, R.color.olive));
        dotPaint.setStyle(Paint.Style.FILL);

        dotBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotBorderPaint.setColor(ContextCompat.getColor(context, R.color.white));
        dotBorderPaint.setStyle(Paint.Style.STROKE);
        dotBorderPaint.setStrokeWidth(dpToPx(2));
    }

    public void setPrices(long asking, long low, long high, String verdict) {
        this.askingPrice = asking;
        this.estimatedLow = low;
        this.estimatedHigh = high;
        this.verdict = verdict != null ? verdict.toLowerCase() : "fair-value";

        int dotColor;
        if (this.verdict.contains("above")) {
            dotColor = ContextCompat.getColor(getContext(), R.color.error);
        } else if (this.verdict.contains("below")) {
            dotColor = ContextCompat.getColor(getContext(), R.color.olive);
        } else {
            dotColor = ContextCompat.getColor(getContext(), R.color.charcoal);
        }
        dotPaint.setColor(dotColor);

        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredHeight = dpToPx(28);
        int height = resolveSize(desiredHeight, heightMeasureSpec);
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        float padding = dpToPx(16);
        float trackY = height / 2f;
        float trackStart = padding;
        float trackEnd = width - padding;
        float trackWidth = trackEnd - trackStart;

        // 1. Draw base horizontal bar (2dp, stone/15 bg)
        canvas.drawLine(trackStart, trackY, trackEnd, trackY, trackPaint);

        if (estimatedLow <= 0 && estimatedHigh <= 0 && askingPrice <= 0) {
            return;
        }

        long minVal = Math.min(askingPrice > 0 ? askingPrice : estimatedLow, estimatedLow > 0 ? estimatedLow : askingPrice);
        long maxVal = Math.max(askingPrice > 0 ? askingPrice : estimatedHigh, estimatedHigh > 0 ? estimatedHigh : askingPrice);

        long spread = maxVal - minVal;
        if (spread <= 0) spread = 1;

        long boundsMin = (long) (minVal - spread * 0.20);
        long boundsMax = (long) (maxVal + spread * 0.20);
        long totalRange = boundsMax - boundsMin;
        if (totalRange <= 0) totalRange = 1;

        float xLow = trackStart + ((float) (estimatedLow - boundsMin) / totalRange) * trackWidth;
        float xHigh = trackStart + ((float) (estimatedHigh - boundsMin) / totalRange) * trackWidth;
        float xAsking = trackStart + ((float) (askingPrice - boundsMin) / totalRange) * trackWidth;

        xLow = Math.max(trackStart, Math.min(trackEnd, xLow));
        xHigh = Math.max(trackStart, Math.min(trackEnd, xHigh));
        xAsking = Math.max(trackStart, Math.min(trackEnd, xAsking));

        // 2. Range highlight (olive/20) between estimatedLow and estimatedHigh
        float rangeHeight = dpToPx(6);
        rangeRect.set(Math.min(xLow, xHigh), trackY - (rangeHeight / 2f), Math.max(xLow, xHigh), trackY + (rangeHeight / 2f));
        canvas.drawRoundRect(rangeRect, dpToPx(3), dpToPx(3), rangePaint);

        // 3. Marker dot at asking price
        float dotRadius = dpToPx(6);
        canvas.drawCircle(xAsking, trackY, dotRadius, dotPaint);
        canvas.drawCircle(xAsking, trackY, dotRadius, dotBorderPaint);
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
