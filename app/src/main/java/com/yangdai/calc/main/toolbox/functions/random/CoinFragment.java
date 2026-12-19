package com.yangdai.calc.main.toolbox.functions.random;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 擲硬幣：正反面機率各一半，附翻轉動畫與統計 */
public class CoinFragment extends Fragment {

    private static final String STATE_HEADS = "heads";
    private static final String STATE_HEADS_COUNT = "headsCount";
    private static final String STATE_TAILS_COUNT = "tailsCount";
    private static final String STATE_HISTORY = "history";
    private static final int MAX_HISTORY = 10;

    private final Random random = new Random();
    private ValueAnimator animator;
    private CoinView coin;
    private TextView resultText, statsText, historyText;
    private MaterialButton flipButton, resetButton;
    private SharedPreferences prefs;

    /** 目前朝上的面：true = 正面 */
    private boolean heads = true;
    private int headsCount, tailsCount;
    /** 最近的結果，最新的在最後面；true = 正面 */
    private final List<Boolean> history = new ArrayList<>();

    public static CoinFragment newInstance() {
        return new CoinFragment();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            heads = savedInstanceState.getBoolean(STATE_HEADS, true);
            headsCount = savedInstanceState.getInt(STATE_HEADS_COUNT, 0);
            tailsCount = savedInstanceState.getInt(STATE_TAILS_COUNT, 0);
            String saved = savedInstanceState.getString(STATE_HISTORY, "");
            history.clear();
            for (char c : saved.toCharArray()) {
                history.add(c == '1');
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HEADS, heads);
        outState.putInt(STATE_HEADS_COUNT, headsCount);
        outState.putInt(STATE_TAILS_COUNT, tailsCount);
        StringBuilder sb = new StringBuilder();
        for (boolean h : history) {
            sb.append(h ? '1' : '0');
        }
        outState.putString(STATE_HISTORY, sb.toString());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        boolean wide = getResources().getDisplayMetrics().widthPixels
                > getResources().getDisplayMetrics().heightPixels;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(16), dp(24), dp(16));

        coin = new CoinView(context);
        root.addView(coin, wide
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 3)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(panel, wide
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 2)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 2));

        LinearLayout.LayoutParams panelParams = (LinearLayout.LayoutParams) panel.getLayoutParams();
        panelParams.setMargins(wide ? dp(24) : 0, wide ? 0 : dp(16), 0, 0);

        resultText = new TextView(context);
        resultText.setTextColor(Color.WHITE);
        resultText.setTextSize(36);
        resultText.setTypeface(resultText.getTypeface(), android.graphics.Typeface.BOLD);
        resultText.setGravity(Gravity.CENTER);
        panel.addView(resultText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        statsText = new TextView(context);
        statsText.setTextColor(Color.WHITE);
        statsText.setTextSize(16);
        statsText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statsParams.topMargin = dp(8);
        panel.addView(statsText, statsParams);

        historyText = new TextView(context);
        historyText.setTextColor(0xB3FFFFFF);
        historyText.setTextSize(14);
        historyText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams historyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        historyParams.topMargin = dp(4);
        panel.addView(historyText, historyParams);

        // 把按鈕推到面板下方
        panel.addView(new View(context), new LinearLayout.LayoutParams(0, 0, 1));

        flipButton = new MaterialButton(context);
        flipButton.setText("擲硬幣");
        flipButton.setTextSize(20);
        panel.addView(flipButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        resetButton = new MaterialButton(context);
        resetButton.setText("重置統計");
        resetButton.setTextColor(Color.WHITE);
        resetButton.setBackgroundTintList(ColorStateList.valueOf(0x66000000));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        resetParams.topMargin = dp(8);
        panel.addView(resetButton, resetParams);

        coin.setFace(heads);
        refreshTexts(false);

        flipButton.setOnClickListener(v -> flip());
        coin.setOnClickListener(v -> flip());
        resetButton.setOnClickListener(v -> {
            headsCount = 0;
            tailsCount = 0;
            history.clear();
            refreshTexts(false);
        });
        return root;
    }

    private void flip() {
        if (animator != null && animator.isRunning()) {
            return;
        }
        // 先決定結果（各 50%），再讓動畫剛好停在那一面
        final boolean result = random.nextBoolean();
        // 每翻半圈換一面：結果跟目前同一面 → 偶數個半圈，不同面 → 奇數個半圈
        int halfTurns = 8 + random.nextInt(5);
        if ((halfTurns % 2 == 0) != (result == heads)) {
            halfTurns++;
        }
        final float from = heads ? 0f : 180f;
        final float to = from + 180f * halfTurns;

        flipButton.setEnabled(false);
        resetButton.setEnabled(false);
        resultText.setText("…");

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1700);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            // 角度前快後慢；高度是一段拋物線（拋起再落下）
            float eased = 1f - (1f - f) * (1f - f);
            coin.setPose(from + (to - from) * eased, (float) Math.sin(Math.PI * f));
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (cancelled || coin == null) {
                    return;
                }
                heads = result;
                coin.setFace(heads);
                if (heads) {
                    headsCount++;
                } else {
                    tailsCount++;
                }
                history.add(heads);
                while (history.size() > MAX_HISTORY) {
                    history.remove(0);
                }
                flipButton.setEnabled(true);
                resetButton.setEnabled(true);
                refreshTexts(true);
                if (prefs.getBoolean("vib", false)) {
                    coin.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                }
            }
        });
        animator.start();
    }

    private void refreshTexts(boolean showResult) {
        int total = headsCount + tailsCount;
        if (showResult || !history.isEmpty()) {
            resultText.setText(heads ? "正面" : "反面");
        } else {
            resultText.setText("點硬幣或按下按鈕");
            resultText.setTextSize(20);
        }
        if (showResult || !history.isEmpty()) {
            resultText.setTextSize(36);
        }
        statsText.setText(total == 0
                ? ""
                : "正面 " + headsCount + "　反面 " + tailsCount + "　共 " + total + " 次");
        if (history.isEmpty()) {
            historyText.setText("");
        } else {
            StringBuilder sb = new StringBuilder("最近：");
            for (boolean h : history) {
                sb.append(h ? "正 " : "反 ");
            }
            historyText.setText(sb.toString().trim());
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (animator != null) {
            animator.cancel();
        }
        coin = null;
        resultText = null;
        statsText = null;
        historyText = null;
        flipButton = null;
        resetButton = null;
    }

    /** 硬幣繪製：用垂直壓縮模擬翻轉，角度的 cos 為正是正面、為負是反面 */
    private static class CoinView extends View {

        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float angle;
        private float lift;
        private float shaderRadius = -1f;

        CoinView(Context context) {
            super(context);
            rim.setStyle(Paint.Style.STROKE);
            rim.setColor(0xFFB07A0E);
            textPaint.setColor(0xFF7A5200);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setFakeBoldText(true);
            shadow.setColor(Color.BLACK);
        }

        void setFace(boolean heads) {
            setPose(heads ? 0f : 180f, 0f);
        }

        void setPose(float newAngle, float newLift) {
            angle = newAngle;
            lift = newLift;
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float r = Math.min(w * 0.36f, h * 0.24f);
            float cx = w / 2f;
            float groundY = h * 0.62f;
            float cy = groundY - h * 0.3f * lift;

            // 地上的影子：硬幣越高，影子越小越淡
            shadow.setAlpha((int) (90 * (1f - 0.6f * lift)));
            float shadowW = r * (1f - 0.35f * lift);
            canvas.drawOval(cx - shadowW, groundY + r * 0.95f - r * 0.12f,
                    cx + shadowW, groundY + r * 0.95f + r * 0.12f, shadow);

            if (shaderRadius != r) {
                shaderRadius = r;
                fill.setShader(new RadialGradient(0f, 0f, r,
                        new int[]{0xFFFFE08A, 0xFFF4B73A, 0xFFC98A12},
                        new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
                rim.setStrokeWidth(r * 0.08f);
                textPaint.setTextSize(r * 0.95f);
            }

            float c = (float) Math.cos(Math.toRadians(angle));
            boolean heads = c >= 0f;
            float squash = Math.max(Math.abs(c), 0.04f);
            float scale = 1f + 0.25f * lift;

            canvas.save();
            canvas.translate(cx, cy);
            canvas.scale(scale, scale * squash);
            canvas.drawCircle(0f, 0f, r, fill);
            canvas.drawCircle(0f, 0f, r * 0.9f, rim);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            canvas.drawText(heads ? "正" : "反", 0f, -(fm.ascent + fm.descent) / 2f, textPaint);
            canvas.restore();
        }
    }
}
