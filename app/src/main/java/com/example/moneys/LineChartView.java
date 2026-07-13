package com.example.moneys;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LineChartView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint areaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path path = new Path();
    private final Path areaPath = new Path();

    private final float paddingLeft = 100f; // More space for Y labels
    private final float paddingRight = 40f;
    private final float paddingTop = 40f;
    private final float paddingBottom = 60f;

    private List<LineData> dataSets = new ArrayList<>();
    private String[] labels = new String[0];
    private float maxValue = 0;

    public static class LineData {
        public final float[] values;
        public final int color;

        public LineData(float[] values, int color) {
            this.values = values;
            this.color = color;
        }
    }

    public LineChartView(Context context) {
        super(context);
        init();
    }

    public LineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(6f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setPathEffect(new CornerPathEffect(30f));

        areaPaint.setStyle(Paint.Style.FILL);

        axisPaint.setColor(0x15000000);
        axisPaint.setStrokeWidth(2f);

        textPaint.setColor(0xFF888888);
        textPaint.setTextSize(24f);
    }

    public void setData(List<LineData> dataSets, String[] labels) {
        this.dataSets = dataSets;
        this.labels = labels;
        this.maxValue = 0;
        for (LineData ds : dataSets) {
            for (float v : ds.values) {
                if (v > maxValue) maxValue = v;
            }
        }
        if (maxValue == 0) maxValue = 100;
        else maxValue = (float) (Math.ceil(maxValue / 100.0) * 100.0); // Round up to nearest 100
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (dataSets.isEmpty() || labels.length == 0) return;

        float width = getWidth() - paddingLeft - paddingRight;
        float height = getHeight() - paddingTop - paddingBottom;

        float xStep = width / (labels.length - 1);

        // Draw Y Axis labels and grid lines
        textPaint.setTextAlign(Paint.Align.RIGHT);
        int steps = 4;
        for (int i = 0; i <= steps; i++) {
            float yVal = maxValue * i / steps;
            float y = paddingTop + height - (yVal / maxValue * height);
            
            // Grid line
            canvas.drawLine(paddingLeft, y, getWidth() - paddingRight, y, axisPaint);
            
            // Label
            String label = String.format(Locale.getDefault(), "%.0f€", yVal);
            canvas.drawText(label, paddingLeft - 10f, y + 8f, textPaint);
        }

        // Draw X labels
        textPaint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < labels.length; i++) {
            if (i % 3 == 0 || i == labels.length - 1) {
                float x = paddingLeft + i * xStep;
                canvas.drawText(labels[i], x, getHeight() - 10f, textPaint);
            }
        }

        for (LineData ds : dataSets) {
            path.reset();
            areaPath.reset();

            for (int i = 0; i < ds.values.length; i++) {
                float x = paddingLeft + i * xStep;
                float y = paddingTop + height - (ds.values[i] / maxValue * height);

                if (i == 0) {
                    path.moveTo(x, y);
                    areaPath.moveTo(x, paddingTop + height);
                    areaPath.lineTo(x, y);
                } else {
                    path.lineTo(x, y);
                    areaPath.lineTo(x, y);
                }

                if (i == ds.values.length - 1) {
                    areaPath.lineTo(x, paddingTop + height);
                    areaPath.close();
                }
            }

            // Draw area
            int alphaColor = Color.argb(40, Color.red(ds.color), Color.green(ds.color), Color.blue(ds.color));
            areaPaint.setShader(new LinearGradient(0, paddingTop, 0, paddingTop + height,
                alphaColor, Color.TRANSPARENT, Shader.TileMode.CLAMP));
            canvas.drawPath(areaPath, areaPaint);

            // Draw line
            linePaint.setColor(ds.color);
            canvas.drawPath(path, linePaint);
        }
    }
}
