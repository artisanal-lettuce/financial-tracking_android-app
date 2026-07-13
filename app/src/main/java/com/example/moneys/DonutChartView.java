package com.example.moneys;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class DonutChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectF = new RectF();
    private List<DataPoint> dataPoints = new ArrayList<>();
    private float totalValue = 0;
    private float strokeWidth = 40f;

    public static class DataPoint {
        public final float value;
        public final int color;

        public DataPoint(float value, int color) {
            this.value = value;
            this.color = color;
        }
    }

    public DonutChartView(Context context) {
        super(context);
        init();
    }

    public DonutChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    public void setData(List<DataPoint> data) {
        this.dataPoints = data;
        this.totalValue = 0;
        for (DataPoint dp : data) {
            totalValue += dp.value;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (totalValue <= 0 || dataPoints.isEmpty()) {
            // Draw a grey ring if no data
            paint.setColor(0xFFEEEEEE);
            paint.setStrokeWidth(strokeWidth);
            float padding = strokeWidth / 2f + 10f;
            rectF.set(padding, padding, getWidth() - padding, getHeight() - padding);
            canvas.drawArc(rectF, 0, 360, false, paint);
            return;
        }

        float padding = strokeWidth / 2f + 10f;
        rectF.set(padding, padding, getWidth() - padding, getHeight() - padding);
        paint.setStrokeWidth(strokeWidth);

        float currentAngle = -90;
        for (DataPoint dp : dataPoints) {
            float sweepAngle = (dp.value / totalValue) * 360f;
            paint.setColor(dp.color);
            canvas.drawArc(rectF, currentAngle, sweepAngle, false, paint);
            currentAngle += sweepAngle;
        }
    }

    public void setStrokeWidth(float width) {
        this.strokeWidth = width;
        invalidate();
    }
}
