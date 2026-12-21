package com.example.japanesetracer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class TracingView extends View {

    public interface OnStrokeListener {
        void onScoreChanged(int score);
        void onCompleted();
    }

    private String currentChar = "あ";
    private List<float[][]> guideStrokes = new ArrayList<float[][]>();
    private int currentStrokeIndex = 0;

    private final List<Path> completedPaths = new ArrayList<Path>();
    private final Path activePath = new Path();
    private final List<float[]> activePoints = new ArrayList<float[]>();

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ghostPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guideActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint drawPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private OnStrokeListener listener;
    private int totalScoreSum = 0;
    private int scoredStrokes = 0;

    public TracingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        gridPaint.setColor(0xFFCCCCCC);
        gridPaint.setStrokeWidth(2f);
        gridPaint.setStyle(Paint.Style.STROKE);

        ghostPaint.setColor(0xFFD0D5DD);
        ghostPaint.setTextAlign(Paint.Align.CENTER);

        guidePaint.setColor(0xFF999999);
        guidePaint.setStrokeWidth(4f);
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeCap(Paint.Cap.ROUND);
        guidePaint.setStrokeJoin(Paint.Join.ROUND);

        guideActivePaint.setColor(0xFF0088CC);
        guideActivePaint.setStrokeWidth(6f);
        guideActivePaint.setStyle(Paint.Style.STROKE);
        guideActivePaint.setStrokeCap(Paint.Cap.ROUND);
        guideActivePaint.setStrokeJoin(Paint.Join.ROUND);

        numPaint.setColor(0xFF222222);
        numPaint.setTextSize(26f);
        numPaint.setTextAlign(Paint.Align.CENTER);
        numPaint.setFakeBoldText(true);

        drawPaint.setColor(0xFF2E6B30);
        drawPaint.setStrokeWidth(16f);
        drawPaint.setStyle(Paint.Style.STROKE);
        drawPaint.setStrokeCap(Paint.Cap.ROUND);
        drawPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnStrokeListener(OnStrokeListener l) {
        this.listener = l;
    }

    public void setCharacter(String ch, List<float[][]> strokes) {
        this.currentChar = ch;
        this.guideStrokes = (strokes != null) ? strokes : new ArrayList<float[][]>();
        clear();
    }

    public void clear() {
        completedPaths.clear();
        activePath.reset();
        activePoints.clear();
        currentStrokeIndex = 0;
        totalScoreSum = 0;
        scoredStrokes = 0;
        if (listener != null) listener.onScoreChanged(-1);
        invalidate();
    }

    private float boxSize() {
        return Math.min(getWidth(), getHeight()) * 0.86f;
    }

    private float gx(float nx) {
        float s = boxSize();
        return getWidth() * 0.5f + (nx - 0.5f) * s * 0.90f;
    }

    private float gy(float ny) {
        float s = boxSize();
        return getHeight() * 0.5f + (ny - 0.52f) * s * 0.90f;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float s = boxSize();
        float l = (w - s) / 2f;
        float t = (h - s) / 2f;
        float r = l + s;
        float b = t + s;

        // Outer box + crosshair grid
        c.drawRect(l, t, r, b, gridPaint);
        c.drawLine(w / 2f, t, w / 2f, b, gridPaint);
        c.drawLine(l, h / 2f, r, h / 2f, gridPaint);

        // Background ghost glyph aligned to stroke wireframe
        ghostPaint.setTextSize(s * 0.76f);
        c.drawText(currentChar, w / 2f, t + s * 0.77f, ghostPaint);

        // Draw guide strokes and stroke numbers
        for (int i = 0; i < guideStrokes.size(); i++) {
            float[][] pts = guideStrokes.get(i);
            if (pts == null || pts.length == 0) continue;

            Path p = new Path();
            p.moveTo(gx(pts[0][0]), gy(pts[0][1]));
            for (int j = 1; j < pts.length; j++) {
                p.lineTo(gx(pts[j][0]), gy(pts[j][1]));
            }
            c.drawPath(p, i == currentStrokeIndex ? guideActivePaint : guidePaint);

            float sx = gx(pts[0][0]);
            float sy = gy(pts[0][1]);
            c.drawText(String.valueOf(i + 1), sx, sy - 14f, numPaint);
        }

        // User's completed strokes
        for (Path p : completedPaths) {
            c.drawPath(p, drawPaint);
        }

        // Current active stroke
        c.drawPath(activePath, drawPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (guideStrokes.isEmpty() || currentStrokeIndex >= guideStrokes.size()) {
            return true;
        }
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                activePath.reset();
                activePath.moveTo(x, y);
                activePoints.clear();
                activePoints.add(new float[]{x, y});
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                activePath.lineTo(x, y);
                activePoints.add(new float[]{x, y});
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                evaluateCurrentStroke();
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void evaluateCurrentStroke() {
        float[][] guide = guideStrokes.get(currentStrokeIndex);
        if (activePoints.size() < 2 || guide == null || guide.length < 2) {
            activePath.reset();
            invalidate();
            return;
        }

        float distSum = 0f;
        for (float[] pt : activePoints) {
            float minD = Float.MAX_VALUE;
            for (float[] g : guide) {
                float dx = pt[0] - gx(g[0]);
                float dy = pt[1] - gy(g[1]);
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < minD) minD = d;
            }
            distSum += minD;
        }
        float avgDist = distSum / activePoints.size();
        float maxTol = boxSize() * 0.22f;
        int strokeScore = Math.max(0, Math.min(100, Math.round(100f * (1f - avgDist / maxTol))));

        totalScoreSum += strokeScore;
        scoredStrokes++;
        completedPaths.add(new Path(activePath));
        activePath.reset();
        currentStrokeIndex++;

        if (listener != null) {
            listener.onScoreChanged(totalScoreSum / scoredStrokes);
            if (currentStrokeIndex >= guideStrokes.size()) {
                listener.onCompleted();
            }
        }
        invalidate();
    }
}
