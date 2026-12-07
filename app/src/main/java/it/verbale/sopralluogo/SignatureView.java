package it.verbale.sopralluogo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Area su cui l'operatore firma con il dito. */
public class SignatureView extends View {

    private final Path path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float lastX, lastY;
    private boolean empty = true;

    public SignatureView(Context context) {
        super(context);
        paint.setColor(Color.rgb(10, 20, 80));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(3f));
        linePaint.setColor(Color.rgb(180, 180, 180));
        linePaint.setStrokeWidth(dp(1f));
        setBackgroundColor(Color.WHITE);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float y = getHeight() * 0.78f;
        canvas.drawLine(dp(24), y, getWidth() - dp(24), y, linePaint);
        canvas.drawPath(path, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                path.moveTo(x, y);
                path.lineTo(x + 0.1f, y + 0.1f);
                lastX = x;
                lastY = y;
                empty = false;
                break;
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getHistorySize(); i++) {
                    addPoint(e.getHistoricalX(i), e.getHistoricalY(i));
                }
                addPoint(x, y);
                break;
            case MotionEvent.ACTION_UP:
                path.lineTo(x, y);
                break;
            default:
                return false;
        }
        invalidate();
        return true;
    }

    private void addPoint(float x, float y) {
        float mx = (x + lastX) / 2f, my = (y + lastY) / 2f;
        path.quadTo(lastX, lastY, mx, my);
        lastX = x;
        lastY = y;
    }

    public void clear() {
        path.reset();
        empty = true;
        invalidate();
    }

    public boolean isEmpty() {
        return empty;
    }

    /** Restituisce la firma ritagliata, su sfondo trasparente. */
    public Bitmap getSignatureBitmap() {
        RectF b = new RectF();
        path.computeBounds(b, true);
        float pad = paint.getStrokeWidth() * 2;
        b.inset(-pad, -pad);
        int w = Math.max(1, (int) Math.ceil(b.width()));
        int h = Math.max(1, (int) Math.ceil(b.height()));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.translate(-b.left, -b.top);
        c.drawPath(path, paint);
        return bmp;
    }
}
