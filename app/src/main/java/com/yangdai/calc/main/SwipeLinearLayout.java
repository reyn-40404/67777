package com.yangdai.calc.main;

import android.content.Context;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.widget.LinearLayout;

/**
 * 會偵測「左滑／右滑」的 LinearLayout。
 * 只是旁聽觸控事件，不會搶走裡面按鍵、清單的觸控，所以點按鍵、上下滑動都照常運作。
 */
public class SwipeLinearLayout extends LinearLayout {

    public interface OnHorizontalSwipeListener {
        /** @param toLeft true = 往左滑（手指由右往左），false = 往右滑 */
        void onSwipe(boolean toLeft);
    }

    private OnHorizontalSwipeListener listener;
    private final GestureDetector detector;

    public SwipeLinearLayout(Context context) {
        this(context, null);
    }

    public SwipeLinearLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        detector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || listener == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                float minDistance = 100 * getResources().getDisplayMetrics().density;
                // 要夠長、夠快、而且明顯是橫向（上下滑是歷史紀錄，不要誤判）
                if (Math.abs(dx) < minDistance || Math.abs(dx) < Math.abs(dy) * 2
                        || Math.abs(velocityX) < 800) {
                    return false;
                }
                listener.onSwipe(dx < 0);
                return true;
            }
        });
    }

    public void setOnHorizontalSwipeListener(OnHorizontalSwipeListener listener) {
        this.listener = listener;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        detector.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }
}
