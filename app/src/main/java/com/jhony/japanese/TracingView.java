package com.jhony.japanese;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TracingView extends View {
    public interface OnStrokeEvaluatedListener {
        void onEvaluationComplete(int score, boolean passed);
        void onStrokeProgress(int currentStroke, int totalStrokes, boolean lastStrokeCorrect);
    }

    private String kana = "あ";
    private int kanaIndex = 0;
    private OnStrokeEvaluatedListener evaluationListener;

    private final Paint guide = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inkActive = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inkCorrect = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inkWrong = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint number = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nextGuidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path strokePath = new Path();
    private final ArrayList<Path> userPaths = new ArrayList<Path>();
    private final ArrayList<Boolean> userStrokeResults = new ArrayList<Boolean>();
    private final List<List<P>> rawUserStrokes = new ArrayList<List<P>>();
    private List<P> currentPoints;
    private Path current;

    private float lastX, lastY;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;

    private boolean showGuide = true;
    private boolean playing = false;
    private int playStroke = -1;
    private int playPoint = 0;

    public static class P {
        public float x, y;
        public P(float x, float y) { this.x = x; this.y = y; }
    }

    private static P[][][] STROKES;
    private static Map<Integer, P[][]> STROKE_MAP;

    public TracingView(Context c) { super(c); init(c); }
    public TracingView(Context c, AttributeSet attrs) { super(c, attrs); init(c); }

    public void setOnStrokeEvaluatedListener(OnStrokeEvaluatedListener listener) {
        this.evaluationListener = listener;
    }

    public void setGuideVisible(boolean visible) {
        this.showGuide = visible;
        invalidate();
    }

    public boolean isGuideVisible() {
        return showGuide;
    }

    public int getLoadedStrokeCount() {
        if (STROKE_MAP != null && !STROKE_MAP.isEmpty()) return STROKE_MAP.size();
        return (STROKES != null) ? STROKES.length : 0;
    }

    private void loadStrokes(Context c) {
        if (STROKES != null || STROKE_MAP != null) return;
        InputStream is = null;
        DataInputStream dis = null;
        try {
            is = c.getAssets().open("strokes.bin");
            int totalBytes = is.available();
            dis = new DataInputStream(is);
            short numKana = dis.readShort();

            // Attempt reading the codepoint-header format first (from build_strokes.py)
            Map<Integer, P[][]> map = new HashMap<Integer, P[][]>();
            P[][] firstTest = null;
            boolean useMapFormat = false;

            if (totalBytes > 6) {
                dis.mark(16);
                int maybeCodepoint = dis.readInt();
                // Hiragana/Katakana/CJK codepoints live in plausible Unicode ranges
                if ((maybeCodepoint >= 0x3040 && maybeCodepoint <= 0x30FF)
                        || (maybeCodepoint >= 0x4E00 && maybeCodepoint <= 0x9FFF)) {
                    useMapFormat = true;
                    short numStrokes = dis.readShort();
                    firstTest = readCharStrokes(dis, numStrokes);
                    map.put(maybeCodepoint, firstTest);
                } else {
                    // Fallback: rewind manually by reopening asset
                    dis.close();
                    is.close();
                    is = c.getAssets().open("strokes.bin");
                    dis = new DataInputStream(is);
                    numKana = dis.readShort();
                }
            }

            if (useMapFormat) {
                for (int k = 1; k < numKana; k++) {
                    int codepoint = dis.readInt();
                    short numStrokes = dis.readShort();
                    map.put(codepoint, readCharStrokes(dis, numStrokes));
                }
                STROKE_MAP = map;
                STROKES = new P[0][][];
            } else {
                STROKES = new P[numKana][][];
                for (int k = 0; k < numKana; k++) {
                    short numStrokes = dis.readShort();
                    STROKES[k] = readCharStrokes(dis, numStrokes);
                }
                STROKE_MAP = new HashMap<Integer, P[][]>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            STROKES = new P[0][][];
            STROKE_MAP = new HashMap<Integer, P[][]>();
        } finally {
            try { if (dis != null) dis.close(); } catch (Exception ignored) {}
            try { if (is != null) is.close(); } catch (Exception ignored) {}
        }
    }

    private P[][] readCharStrokes(DataInputStream dis, short numStrokes) throws Exception {
        P[][] charStrokes = new P[numStrokes][];
        for (int s = 0; s < numStrokes; s++) {
            short numPoints = dis.readShort();
            charStrokes[s] = new P[numPoints];
            for (int p = 0; p < numPoints; p++) {
                charStrokes[s][p] = new P(dis.readFloat(), dis.readFloat());
            }
        }
        return charStrokes;
    }

    private P[][] getExpectedStrokes() {
        if (STROKE_MAP != null && !STROKE_MAP.isEmpty() && kana != null && !kana.isEmpty()) {
            P[][] byCode = STROKE_MAP.get(kana.codePointAt(0));
            if (byCode != null) return byCode;
        }
        if (STROKES != null && kanaIndex >= 0 && kanaIndex < STROKES.length) {
            return STROKES[kanaIndex];
        }
        return null;
    }

    private void init(Context c) {
        loadStrokes(c);
        setFocusable(true);

        guide.setTextAlign(Paint.Align.CENTER);
        guide.setColor(Color.rgb(225, 225, 225));
        guide.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));

        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(2);
        grid.setColor(Color.rgb(235, 235, 235));

        inkActive.setStyle(Paint.Style.STROKE);
        inkActive.setStrokeWidth(16);
        inkActive.setStrokeCap(Paint.Cap.ROUND);
        inkActive.setStrokeJoin(Paint.Join.ROUND);
        inkActive.setColor(Color.rgb(33, 33, 33));

        inkCorrect.set(inkActive);
        inkCorrect.setColor(Color.parseColor("#2E7D32"));

        inkWrong.set(inkActive);
        inkWrong.setColor(Color.parseColor("#C62828"));

        number.setTextAlign(Paint.Align.CENTER);
        number.setTypeface(Typeface.DEFAULT_BOLD);
        number.setTextSize(26);
        number.setColor(Color.rgb(90, 90, 90));

        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(6);
        guidePaint.setStrokeCap(Paint.Cap.ROUND);
        guidePaint.setStrokeJoin(Paint.Join.ROUND);
        guidePaint.setColor(Color.rgb(190, 190, 190));

        nextGuidePaint.set(guidePaint);
        nextGuidePaint.setStrokeWidth(8);
        nextGuidePaint.setColor(Color.parseColor("#64B5F6"));

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(Color.parseColor("#1976D2"));
    }

    public void setKana(String k, int idx) {
        this.kana = k;
        this.kanaIndex = idx;
        clearWriting();
        playing = false;
        playStroke = -1;
        invalidate();
    }

    public void clearWriting() {
        userPaths.clear();
        userStrokeResults.clear();
        rawUserStrokes.clear();
        current = null;
        currentPoints = null;
        invalidate();
    }

    public void undoLastStroke() {
        if (!userPaths.isEmpty()) {
            userPaths.remove(userPaths.size() - 1);
            userStrokeResults.remove(userStrokeResults.size() - 1);
            rawUserStrokes.remove(rawUserStrokes.size() - 1);
            invalidate();
        }
    }

    public void playStrokes() {
        clearWriting();
        playing = true;
        playStroke = 0;
        playPoint = 0;
        invalidate();
    }

    private float gx(float nx) {
        return getWidth() * 0.5f + (nx - 0.5f) * Math.min(getWidth(), getHeight()) * 0.70f;
    }

    private float gy(float ny) {
        return getHeight() * 0.5f + (ny - 0.5f) * Math.min(getWidth(), getHeight()) * 0.70f;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float size = Math.min(getWidth(), getHeight()) * 0.82f;
        float l = (getWidth() - size) / 2f;
        float t = (getHeight() - size) / 2f;

        c.drawRect(l, t, l + size, t + size, grid);
        c.drawLine(l + size / 2f, t, l + size / 2f, t + size, grid);
        c.drawLine(l, t + size / 2f, l + size, t + size / 2f, grid);

        if (showGuide || playing) {
            guide.setTextSize(size * 0.68f);
            c.drawText(kana, getWidth() / 2f, t + size * 0.72f, guide);
        }

        P[][] strokes = getExpectedStrokes();
        if (strokes != null && (showGuide || playing)) {
            int nextExpectedIndex = rawUserStrokes.size();

            for (int s = 0; s < strokes.length; s++) {
                if (playing && s > playStroke) continue;
                strokePath.reset();
                int limit = strokes[s].length;
                if (playing && s == playStroke) limit = Math.min(playPoint + 1, limit);

                for (int j = 0; j < limit; j++) {
                    float px = gx(strokes[s][j].x);
                    float py = gy(strokes[s][j].y);
                    if (j == 0) strokePath.moveTo(px, py);
                    else strokePath.lineTo(px, py);
                }

                boolean isNext = !playing && (s == nextExpectedIndex);
                c.drawPath(strokePath, isNext ? nextGuidePaint : guidePaint);

                if (playing && s == playStroke && limit > 0) {
                    P head = strokes[s][limit - 1];
                    c.drawCircle(gx(head.x), gy(head.y), 12, dotPaint);
                }

                if (strokes[s].length > 0) {
                    float startX = gx(strokes[s][0].x);
                    float startY = gy(strokes[s][0].y);
                    c.drawCircle(startX, startY, isNext ? 16 : 12, isNext ? nextGuidePaint : guidePaint);
                    c.drawText(String.valueOf(s + 1), startX, startY - 18, number);
                }
            }

            if (playing) {
                if (playStroke < strokes.length) {
                    playPoint++;
                    if (playPoint >= strokes[playStroke].length) {
                        playStroke++;
                        playPoint = 0;
                        if (playStroke >= strokes.length) {
                            playing = false;
                            playStroke = -1;
                        }
                    }
                    postInvalidateDelayed(35);
                }
            }
        }

        for (int i = 0; i < userPaths.size(); i++) {
            boolean ok = (i < userStrokeResults.size()) ? userStrokeResults.get(i) : true;
            c.drawPath(userPaths.get(i), ok ? inkCorrect : inkWrong);
        }
        if (current != null) c.drawPath(current, inkActive);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (playing) return false;

        int action = e.getActionMasked();
        int actionIndex = e.getActionIndex();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = e.getPointerId(0);
                lastX = e.getX();
                lastY = e.getY();
                current = new Path();
                current.moveTo(lastX, lastY);
                currentPoints = new ArrayList<P>();
                currentPoints.add(new P(lastX, lastY));
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE: {
                int pointerIndex = e.findPointerIndex(activePointerId);
                if (pointerIndex != -1 && current != null) {
                    float x = e.getX(pointerIndex);
                    float y = e.getY(pointerIndex);
                    float mx = (lastX + x) / 2f;
                    float my = (lastY + y) / 2f;
                    current.quadTo(lastX, lastY, mx, my);
                    lastX = x;
                    lastY = y;
                    currentPoints.add(new P(x, y));
                    invalidate();
                }
                return true;
            }

            case MotionEvent.ACTION_UP: {
                int pointerIndex = e.findPointerIndex(activePointerId);
                if (pointerIndex != -1 && current != null) {
                    float ex = e.getX(pointerIndex);
                    float ey = e.getY(pointerIndex);
                    current.lineTo(ex, ey);
                    currentPoints.add(new P(ex, ey));

                    boolean strokeOk = evaluateSingleStroke(rawUserStrokes.size(), currentPoints);
                    userPaths.add(current);
                    userStrokeResults.add(strokeOk);
                    rawUserStrokes.add(currentPoints);

                    current = null;
                    currentPoints = null;
                    invalidate();
                    checkCompletion(strokeOk);
                }
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                return true;
            }

            case MotionEvent.ACTION_CANCEL:
                current = null;
                currentPoints = null;
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                invalidate();
                return true;

            case MotionEvent.ACTION_POINTER_UP: {
                int pointerId = e.getPointerId(actionIndex);
                if (pointerId == activePointerId) {
                    int newPointerIndex = (actionIndex == 0) ? 1 : 0;
                    if (newPointerIndex < e.getPointerCount()) {
                        activePointerId = e.getPointerId(newPointerIndex);
                        lastX = e.getX(newPointerIndex);
                        lastY = e.getY(newPointerIndex);
                    } else {
                        activePointerId = MotionEvent.INVALID_POINTER_ID;
                    }
                }
                return true;
            }
        }
        return super.onTouchEvent(e);
    }

    private boolean evaluateSingleStroke(int strokeIndex, List<P> actual) {
        P[][] expected = getExpectedStrokes();
        if (expected == null) return true;
        if (strokeIndex >= expected.length) return false;
        return scoreStroke(expected[strokeIndex], actual) >= 60f;
    }

    private void checkCompletion(boolean lastStrokeOk) {
        P[][] expectedStrokes = getExpectedStrokes();
        if (expectedStrokes == null) return;

        if (evaluationListener != null) {
            evaluationListener.onStrokeProgress(rawUserStrokes.size(), expectedStrokes.length, lastStrokeOk);
        }

        if (rawUserStrokes.size() >= expectedStrokes.length) {
            int score = calculateAccuracy(expectedStrokes, rawUserStrokes);
            if (evaluationListener != null) {
                evaluationListener.onEvaluationComplete(score, score >= 70);
            }
        }
    }

    private float scoreStroke(P[] expStroke, List<P> actStroke) {
        if (actStroke.size() < 2 || expStroke.length < 2) return 0f;

        float maxTolerance = Math.min(getWidth(), getHeight()) * 0.13f;
        float startDist = (float) Math.hypot(
                gx(expStroke[0].x) - actStroke.get(0).x,
                gy(expStroke[0].y) - actStroke.get(0).y
        );
        float startPenalty = (startDist > maxTolerance * 1.4f) ? 0.6f : 1.0f;

        float sumDistance = 0f;
        for (P ep : expStroke) {
            float targetX = gx(ep.x);
            float targetY = gy(ep.y);
            float minDist = Float.MAX_VALUE;
            for (P ap : actStroke) {
                float dist = (float) Math.hypot(targetX - ap.x, targetY - ap.y);
                if (dist < minDist) minDist = dist;
            }
            sumDistance += minDist;
        }

        float avgDist = sumDistance / expStroke.length;
        return Math.max(0f, 1.0f - (avgDist / maxTolerance)) * 100f * startPenalty;
    }

    private int calculateAccuracy(P[][] expected, List<List<P>> actual) {
        if (actual.isEmpty()) return 0;
        int totalStrokes = expected.length;
        float totalStrokeScore = 0f;

        for (int i = 0; i < totalStrokes; i++) {
            if (i >= actual.size()) break;
            totalStrokeScore += scoreStroke(expected[i], actual.get(i));
        }

        int extraStrokes = Math.max(0, actual.size() - totalStrokes);
        float penalty = extraStrokes * 15f;
        int finalScore = Math.round((totalStrokeScore / totalStrokes) - penalty);
        return Math.max(0, Math.min(100, finalScore));
    }
}
