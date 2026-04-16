package com.crowja.bauhausdecide;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SpinWheelView extends View {

    private static final int[] SEGMENT_COLORS = new int[]{
            0xFFE63946, // red
            0xFF1D4ED8, // blue
            0xFFFFD60A, // yellow
            0xFF000000  // black
    };

    private final Paint segmentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();

    private List<String> options = new ArrayList<>();

    public SpinWheelView(Context context) {
        super(context);
        init();
    }

    public SpinWheelView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SpinWheelView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        segmentPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.BLACK);
        strokePaint.setStrokeWidth(dp(4));
        textPaint.setTextAlign(Paint.Align.CENTER);
        try {
            Typeface tf = Typeface.createFromAsset(getContext().getAssets(), "fonts/Oswald-Bold.ttf");
            textPaint.setTypeface(tf);
        } catch (Exception e) {
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        }
        textPaint.setFakeBoldText(true);
        textPaint.setLetterSpacing(0.08f);
        centerPaint.setStyle(Paint.Style.FILL);
        centerPaint.setColor(Color.WHITE);
    }

    public void setOptions(List<String> opts) {
        this.options = new ArrayList<>(opts);
        invalidate();
    }

    public int getSegmentCount() {
        return options == null ? 0 : options.size();
    }

    /**
     * Return the index of the segment currently under the pointer at top (12 o'clock),
     * given current rotation in degrees.
     */
    public int getSegmentIndexAtTop(float rotationDegrees) {
        int n = getSegmentCount();
        if (n == 0) return -1;
        float sweep = 360f / n;
        // Segment 0 originally starts at angle -90 (top) and goes clockwise.
        // After rotation R (applied to the whole view), the effective start of seg i is -90 + R + i*sweep.
        // The pointer is fixed at the top, so we want to find i such that
        // (-90 + R + i*sweep) <= -90  <  (-90 + R + (i+1)*sweep)  in mod 360 terms.
        // Simplify: we need the angle relative to top that corresponds to index.
        float r = ((-rotationDegrees) % 360f + 360f) % 360f;
        int idx = (int) (r / sweep) % n;
        return idx;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = getSegmentCount();
        if (n == 0) return;

        int w = getWidth();
        int h = getHeight();
        float size = Math.min(w, h) - dp(8);
        float cx = w / 2f;
        float cy = h / 2f;
        float radius = size / 2f;
        bounds.set(cx - radius, cy - radius, cx + radius, cy + radius);

        float sweep = 360f / n;
        float startAngle = -90f; // top

        for (int i = 0; i < n; i++) {
            segmentPaint.setColor(SEGMENT_COLORS[i % SEGMENT_COLORS.length]);
            canvas.drawArc(bounds, startAngle + i * sweep, sweep, true, segmentPaint);
        }

        // Stroke each segment edge (spokes)
        for (int i = 0; i < n; i++) {
            double angle = Math.toRadians(startAngle + i * sweep);
            float x = (float) (cx + radius * Math.cos(angle));
            float y = (float) (cy + radius * Math.sin(angle));
            canvas.drawLine(cx, cy, x, y, strokePaint);
        }

        // Outer circle
        canvas.drawCircle(cx, cy, radius, strokePaint);

        // Text per segment
        float textSize = Math.max(dp(12), Math.min(dp(22), radius / 6f));
        textPaint.setTextSize(textSize);
        for (int i = 0; i < n; i++) {
            int col = SEGMENT_COLORS[i % SEGMENT_COLORS.length];
            // choose contrast: on black → white; on yellow → black; on red/blue → white
            if (col == 0xFFFFD60A) {
                textPaint.setColor(Color.BLACK);
            } else {
                textPaint.setColor(Color.WHITE);
            }
            float midAngle = startAngle + i * sweep + sweep / 2f;
            double rad = Math.toRadians(midAngle);
            float textRadius = radius * 0.62f;
            float tx = (float) (cx + textRadius * Math.cos(rad));
            float ty = (float) (cy + textRadius * Math.sin(rad));

            canvas.save();
            canvas.rotate(midAngle + 90, tx, ty);
            String label = options.get(i);
            if (label == null) label = "";
            String up = label.toUpperCase();
            // Truncate if too long
            float maxW = radius * 0.85f;
            if (textPaint.measureText(up) > maxW) {
                while (up.length() > 3 && textPaint.measureText(up + "…") > maxW) {
                    up = up.substring(0, up.length() - 1);
                }
                up = up + "…";
            }
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = ty - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(up, tx, textY, textPaint);
            canvas.restore();
        }

        // Center hub — small white circle with black ring
        float hub = radius * 0.12f;
        canvas.drawCircle(cx, cy, hub, centerPaint);
        canvas.drawCircle(cx, cy, hub, strokePaint);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
