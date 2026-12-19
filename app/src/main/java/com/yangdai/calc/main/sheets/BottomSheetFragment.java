package com.yangdai.calc.main.sheets;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.yangdai.calc.R;
import com.yangdai.calc.databinding.FragmentBottomSheetDialogBinding;

import java.util.Objects;

/**
 * <p>A fragment that shows a list of items as a modal bottom sheet.</p>
 * <p>You can show this modal bottom sheet from your activity like this:</p>
 * <pre>
 *     BottomSheetFragment.newInstance().show(getSupportFragmentManager(), "dialog");
 * </pre>
 */
public class BottomSheetFragment extends BottomSheetDialogFragment {

    private FragmentBottomSheetDialogBinding binding;
    private final AboutFragment aboutFragment;

    public BottomSheetFragment() {
        aboutFragment = AboutFragment.newInstance();
    }

    public static BottomSheetFragment newInstance() {
        return new BottomSheetFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentBottomSheetDialogBinding.inflate(inflater, container, false);
        return binding.getRoot();

    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {

        // Replace the container view with the PreferenceFragmentCompat
        getChildFragmentManager().beginTransaction()
                .replace(binding.settings.getId(), SettingsFragment.newInstance())
                .commit();

        binding.closeButton.setOnClickListener(v -> BottomSheetFragment.this.dismiss());
        binding.chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.get(0) == R.id.chip1) {
                getChildFragmentManager().beginTransaction()
                        .replace(binding.settings.getId(), SettingsFragment.newInstance())
                        .commit();
            } else {
                getChildFragmentManager().beginTransaction()
                        .replace(binding.settings.getId(), aboutFragment)
                        .commit();
            }
        });

        Objects.requireNonNull(getDialog()).setOnShowListener(dialog1 -> {
            BottomSheetDialog d = (BottomSheetDialog) dialog1;

            FrameLayout bottomSheet = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);

            if (bottomSheet == null) return;

            // 等面板排版完成後再換背景，避免被預設背景蓋掉
            bottomSheet.post(() -> applyBackground(bottomSheet));
            // 获取屏幕高度
            DisplayMetrics displayMetrics = new DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenHeight = displayMetrics.heightPixels;
            // 计算设置的 peekHeight
            int peekHeight = screenHeight * 10 / 21;
            BottomSheetBehavior.from(bottomSheet).setPeekHeight(peekHeight);
            BottomSheetBehavior.from(bottomSheet).addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
                @Override
                public void onStateChanged(@NonNull View bottomSheet, int newState) {
                    if (newState == BottomSheetBehavior.STATE_EXPANDED) {
                        binding.closeButton.setVisibility(View.VISIBLE);
                    } else {
                        binding.closeButton.setVisibility(View.INVISIBLE);
                    }
                }

                @Override
                public void onSlide(@NonNull View bottomSheet, float slideOffset) {

                }
            });
        });
    }

    /** 背景圖 + 半透明遮罩 */
    private void applyBackground(View sheet) {
        if (binding == null) return;

        // 讓設定卡片變透明，才看得到背景
        ((MaterialCardView) binding.settings.getParent()).setCardBackgroundColor(Color.TRANSPARENT);

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2; // 縮小載入，節省記憶體
        Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.drawable.my_sheet, options);

        // 遮罩用主題底色，淺色、深色模式的文字都看得清楚。B3 = 70%
        int surface = MaterialColors.getColor(sheet, com.google.android.material.R.attr.colorSurface);
        int scrim = ColorUtils.setAlphaComponent(surface, 0x40);
        float radius = 28 * getResources().getDisplayMetrics().density;

        sheet.setBackgroundTintList(null);
        sheet.setBackground(new Drawable() {
            private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(@NonNull Canvas canvas) {
                int width = getBounds().width();
                int height = getBounds().height();
                // 等比例放大並置中裁切，圖片不會變形
                float scale = Math.max((float) width / bitmap.getWidth(), (float) height / bitmap.getHeight());
                Matrix matrix = new Matrix();
                matrix.setScale(scale, scale);
                matrix.postTranslate((width - bitmap.getWidth() * scale) / 2,
                        (height - bitmap.getHeight() * scale) / 2);
                BitmapShader shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                shader.setLocalMatrix(matrix);
                imagePaint.setShader(shader);
                scrimPaint.setColor(scrim);
                // 底部多畫一段，只讓上方兩角是圓角
                canvas.drawRoundRect(0, 0, width, height + radius, radius, radius, imagePaint);
                canvas.drawRoundRect(0, 0, width, height + radius, radius, radius, scrimPaint);
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(ColorFilter colorFilter) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}