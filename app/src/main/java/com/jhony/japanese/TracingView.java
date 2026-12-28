package com.jhony.japanese;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
package com.jhony.japanese;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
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

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint userPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<Path> userPaths = new ArrayList<Path>();
    private final List<List<float[]>> userStrokes = new ArrayList<List<float[]>>();
    private Path currentPath;
    private List<float[]> currentStroke;

    private String character = "";
    private List<float[][]> referenceStrokes;
    private OnStrokeListener listener;
    private boolean completedNotified = false;

    public TracingView(Context context) {
        super(context);
        init();
    }

    public TracingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TracingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint.setColor(0x33888888);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(2f);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{12f, 12f}, 0f));

        guidePaint.setColor(0x44333333);
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(18f);
        guidePaint.setStrokeCap(Paint.Cap.ROUND);
        guidePaint.setStrokeJoin(Paint.Join.ROUND);

        userPaint.setColor(Color.BLACK);
        userPaint.setStyle(Paint.Style.STROKE);
        userPaint.setStrokeWidth(16f);
        userPaint.setStrokeCap(Paint.Cap.ROUND);
        userPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnStrokeListener(OnStrokeListener listener) {
        this.listener = listener;
    }

    public void setCharacter(String character, List<float[][]> referenceStrokes) {
        this.character = character != null ? character : "";
        this.referenceStrokes = referenceStrokes;
        clear();
    }

    public void clear() {
        userPaths.clear();
        userStrokes.clear();
        currentPath = null;
        currentStroke = null;
        completedNotified = false;
        if (listener != null) {
            listener.onScoreChanged(-1);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Crosshair guide lines
        canvas.drawLine(0f, h / 2f, w, h / 2f, gridPaint);
        canvas.drawLine(w / 2f, 0f, w / 2f, h, gridPaint);

        // Reference strokes (assumed normalized 0..109 or 0..1; auto-scales if <= 1.5)
        if (referenceStrokes != null && !referenceStrokes.isEmpty()) {
            float maxCoord = 1f;
            for (float[][] stroke : referenceStrokes) {
                for (float[] pt : stroke) {
                    if (pt[0] > maxCoord) maxCoord = pt[0];
                    if (pt[1] > maxCoord) maxCoord = pt[1];
                }
            }
            float pad = Math.min(w, h) * 0.1f;
            float size = Math.min(w, h) - pad * 2f;
            float offX = (w - size) / 2f;
            float offY = (h - size) / 2f;

            for (float[][] stroke : referenceStrokes) {
                if (stroke.length == 0) continue;
                Path p = new Path();
                p.moveTo(offX + (stroke[0][0] / maxCoord) * size,
                         offY + (stroke[0][1] / maxCoord) * size);
                for (int i = 1; i < stroke.length; i++) {
                    p.lineTo(offX + (stroke[i][0] / maxCoord) * size,
                             offY + (stroke[i][1] / maxCoord) * size);
                }
                canvas.drawPath(p, guidePaint);
            }
        }

        // User strokes
        for (Path p : userPaths) {
            canvas.drawPath(p, userPaint);
        }
        if (currentPath != null) {
            canvas.drawPath(currentPath, userPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                currentPath = new Path();
                currentPath.moveTo(x, y);
                currentStroke = new ArrayList<float[]>();
                currentStroke.add(new float[]{x, y});
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (currentPath != null) {
                    currentPath.lineTo(x, y);
                    currentStroke.add(new float[]{x, y});
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (currentPath != null && currentStroke != null) {
                    userPaths.add(currentPath);
                    userStrokes.add(currentStroke);
                    currentPath = null;
                    currentStroke = null;
                    evaluateScore();
                    invalidate();
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void evaluateScore() {
        if (listener == null) return;
        if (referenceStrokes == null || referenceStrokes.isEmpty()) {
            int score = Math.min(100, userStrokes.size() * 25);
            listener.onScoreChanged(score);
            return;
        }

        int expected = referenceStrokes.size();
        int actual = userStrokes.size();
        float ratio = Math.min(1f, (float) actual / (float) expected);
        int score = Math.round(ratio * 100f);
        listener.onScoreChanged(score);

        if (actual >= expected && !completedNotified) {
            completedNotified = true;
            listener.onCompleted();
        }
    }
}
import java.util.ArrayList;
import java.util.List;

public class TracingView extends View {

    public interface OnStrokeListener {
        void onScoreChanged(int score);
        void onCompleted();
    }

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint userPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<Path> userPaths = new ArrayList<Path>();
    private final List<List<float[]>> userStrokes = new ArrayList<List<float[]>>();
    private Path currentPath;
    private List<float[]> currentStroke;

    private String character = "";
    private List<float[][]> referenceStrokes;
    private OnStrokeListener listener;
    private boolean completedNotified = false;

    public TracingView(Context context) {
        super(context);
        init();
    }

    public TracingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TracingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint.setColor(0x33888888);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(2f);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{12f, 12f}, 0f));

        guidePaint.setColor(0x44333333);
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(18f);
        guidePaint.setStrokeCap(Paint.Cap.ROUND);
        guidePaint.setStrokeJoin(Paint.Join.ROUND);

        userPaint.setColor(Color.BLACK);
        userPaint.setStyle(Paint.Style.STROKE);
        userPaint.setStrokeWidth(16f);
        userPaint.setStrokeCap(Paint.Cap.ROUND);
        userPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnStrokeListener(OnStrokeListener listener) {
        this.listener = listener;
    }

    public void setCharacter(String character, List<float[][]> referenceStrokes) {
        this.character = character != null ? character : "";
        this.referenceStrokes = referenceStrokes;
        clear();
    }

    public void clear() {
        userPaths.clear();
        userStrokes.clear();
        currentPath = null;
        currentStroke = null;
        completedNotified = false;
        if (listener != null) {
            listener.onScoreChanged(-1);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Crosshair guide lines
        canvas.drawLine(0f, h / 2f, w, h / 2f, gridPaint);
        canvas.drawLine(w / 2f, 0f, w / 2f, h, gridPaint);

        // Reference strokes (assumed normalized 0..109 or 0..1; auto-scales if <= 1.5)
        if (referenceStrokes != null && !referenceStrokes.isEmpty()) {
            float maxCoord = 1f;
            for (float[][] stroke : referenceStrokes) {
                for (float[] pt : stroke) {
                    if (pt[0] > maxCoord) maxCoord = pt[0];
                    if (pt[1] > maxCoord) maxCoord = pt[1];
                }
            }
            float pad = Math.min(w, h) * 0.1f;
            float size = Math.min(w, h) - pad * 2f;
            float offX = (w - size) / 2f;
            float offY = (h - size) / 2f;

            for (float[][] stroke : referenceStrokes) {
                if (stroke.length == 0) continue;
                Path p = new Path();
                p.moveTo(offX + (stroke[0][0] / maxCoord) * size,
                         offY + (stroke[0][1] / maxCoord) * size);
                for (int i = 1; i < stroke.length; i++) {
                    p.lineTo(offX + (stroke[i][0] / maxCoord) * size,
                             offY + (stroke[i][1] / maxCoord) * size);
                }
                canvas.drawPath(p, guidePaint);
            }
        }

        // User strokes
        for (Path p : userPaths) {
            canvas.drawPath(p, userPaint);
        }
        if (currentPath != null) {
            canvas.drawPath(currentPath, userPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                currentPath = new Path();
                currentPath.moveTo(x, y);
                currentStroke = new ArrayList<float[]>();
                currentStroke.add(new float[]{x, y});
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (currentPath != null) {
                    currentPath.lineTo(x, y);
                    currentStroke.add(new float[]{x, y});
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (currentPath != null && currentStroke != null) {
                    userPaths.add(currentPath);
                    userStrokes.add(currentStroke);
                    currentPath = null;
                    currentStroke = null;
                    evaluateScore();
                    invalidate();
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void evaluateScore() {
        if (listener == null) return;
        if (referenceStrokes == null || referenceStrokes.isEmpty()) {
            int score = Math.min(100, userStrokes.size() * 25);
            listener.onScoreChanged(score);
            return;
        }

        int expected = referenceStrokes.size();
        int actual = userStrokes.size();
        float ratio = Math.min(1f, (float) actual / (float) expected);
        int score = Math.round(ratio * 100f);
        listener.onScoreChanged(score);

        if (actual >= expected && !completedNotified) {
            completedNotified = true;
            listener.onCompleted();
        }
    }
}
