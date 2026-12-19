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
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 隨機抽籤輪盤 */
public class WheelFragment extends Fragment {

    private static final String KEY = "wheel_items";
    private static final int MAX_ITEMS = 100;

    private final Random random = new Random();
    private ValueAnimator animator;
    private EditText input;
    private WheelView wheel;

    public static WheelFragment newInstance() {
        return new WheelFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        boolean wide = getResources().getDisplayMetrics().widthPixels
                > getResources().getDisplayMetrics().heightPixels;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(16), dp(24), dp(16));

        wheel = new WheelView(context);
        root.addView(wheel, wide
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 3)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        root.addView(panel, wide
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 2)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 2));

        input = new EditText(context);
        input.setHint("一行輸入一個項目");
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(0xB3FFFFFF);
        input.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable box = new GradientDrawable();
        box.setColor(0x66000000);
        box.setCornerRadius(dp(16));
        input.setBackground(box);
        input.setText(prefs.getString(KEY, "選項 1\n選項 2\n選項 3\n選項 4\n選項 5\n選項 6"));
        panel.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        MaterialCheckBox remove = new MaterialCheckBox(context);
        remove.setText("抽中後移除");
        remove.setTextColor(Color.WHITE);
        remove.setButtonTintList(ColorStateList.valueOf(Color.WHITE));
        panel.addView(remove);

        MaterialButton spin = new MaterialButton(context);
        spin.setText("開始旋轉");
        spin.setTextSize(20);
        panel.addView(spin, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        // 左右（或上下）留一點間距
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) panel.getLayoutParams();
        params.setMargins(wide ? dp(24) : 0, wide ? 0 : dp(16), 0, 0);

        wheel.setItems(readItems());
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                prefs.edit().putString(KEY, s.toString()).apply();
                wheel.setItems(readItems());
            }
        });

        View.OnClickListener start = v -> spin(spin, remove);
        spin.setOnClickListener(start);
        wheel.setOnClickListener(v -> {
            if (spin.isEnabled()) {
                spin(spin, remove);
            }
        });
        return root;
    }

    private void spin(MaterialButton spin, MaterialCheckBox remove) {
        List<String> items = readItems();
        if (items.size() < 2) {
            input.setError("至少要兩個項目");
            return;
        }
        spin.setEnabled(false);
        input.setEnabled(false);

        float from = wheel.rotation;
        // 轉 6 圈，再停在隨機角度，每個項目機率相同
        float to = from + 360f * 6 + random.nextFloat() * 360f;
        animator = ValueAnimator.ofFloat(from, to);
        animator.setDuration(5000);
        animator.setInterpolator(new DecelerateInterpolator(2f));
        animator.addUpdateListener(a -> wheel.setAngle((float) a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (cancelled || getContext() == null) return;
                wheel.setAngle(to % 360f);
                spin.setEnabled(true);
                input.setEnabled(true);

                // 指針在正上方（270 度）
                float sweep = 360f / items.size();
                float pointer = ((270f - wheel.rotation) % 360f + 360f) % 360f;
                int index = Math.min((int) (pointer / sweep), items.size() - 1);

                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("抽中了")
                        .setMessage(items.get(index))
                        .setPositiveButton(android.R.string.ok, null)
                        .setOnDismissListener(d -> {
                            if (remove.isChecked() && input != null) {
                                List<String> left = new ArrayList<>(items);
                                left.remove(index);
                                input.setText(TextUtils.join("\n", left));
                            }
                        })
                        .show();
            }
        });
        animator.start();
    }

    private List<String> readItems() {
        List<String> items = new ArrayList<>();
        for (String line : input.getText().toString().split("\n")) {
            if (!line.trim().isEmpty() && items.size() < MAX_ITEMS) {
                items.add(line.trim());
            }
        }
        return items;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (animator != null) animator.cancel();
        input = null;
        wheel = null;
    }

    /** 輪盤繪製 */
    private static class WheelView extends View {

        private static final int[] COLORS = {0xCC39C5BB, 0xCC4A90D9, 0xCC8E7CC3, 0xCCE57FA6, 0xCCF2A65A, 0xCC6BBF8A};

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path pointer = new Path();
        private final RectF oval = new RectF();
        private List<String> items = new ArrayList<>();
        float rotation;

        WheelView(Context context) {
            super(context);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextAlign(Paint.Align.RIGHT);
        }

        void setItems(List<String> list) {
            items = list;
            invalidate();
        }

        void setAngle(float angle) {
            rotation = angle;
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(cx, cy) * 0.9f;
            oval.set(cx - r, cy - r, cx + r, cy + r);

            int count = items.size();
            if (count == 0) {
                paint.setColor(0x66000000);
                canvas.drawCircle(cx, cy, r, paint);
            }
            float sweep = count == 0 ? 0 : 360f / count;
            textPaint.setTextSize(Math.min(r * 0.09f, (float) (r * Math.PI * 1.1 / Math.max(count, 1))));
            for (int i = 0; i < count; i++) {
                int color = i % COLORS.length;
                // 避免頭尾兩格同色
                if (i == count - 1 && color == 0 && count > 1) color = 1;
                paint.setColor(COLORS[color]);
                float start = rotation + i * sweep;
                canvas.drawArc(oval, start, sweep, true, paint);

                canvas.save();
                canvas.rotate(start + sweep / 2, cx, cy);
                CharSequence label = TextUtils.ellipsize(items.get(i), textPaint, r * 0.65f, TextUtils.TruncateAt.END);
                canvas.drawText(label, 0, label.length(), cx + r * 0.92f, cy + textPaint.getTextSize() / 3, textPaint);
                canvas.restore();
            }

            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, r * 0.1f, paint);

            // 上方指針
            pointer.reset();
            pointer.moveTo(cx - r * 0.07f, cy - r * 1.08f);
            pointer.lineTo(cx + r * 0.07f, cy - r * 1.08f);
            pointer.lineTo(cx, cy - r * 0.9f);
            pointer.close();
            canvas.drawPath(pointer, paint);
        }
    }
}
