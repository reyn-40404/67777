package com.yangdai.calc.main.toolbox.functions;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceManager;

import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.divider.MaterialDivider;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.elevation.SurfaceColors;
import com.yangdai.calc.R;

public abstract class BaseFunctionActivity extends AppCompatActivity implements SharedPreferences.OnSharedPreferenceChangeListener {

    protected SharedPreferences defaultSp;

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** 子類別回傳 true，就會自動套用背景圖和半透明深色風格 */
    protected boolean useGlass() {
        return false;
    }

    /** 背景圖和遮罩亮度（00 = 不加遮罩，越大越暗） */
    protected int glassImage() {
        return R.drawable.my_home;
    }

    protected int glassDim() {
        return 0x26000000;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (useGlass()) {
            getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        }
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        setRootView();

        applyWindowInsets(findViewById(R.id.parent));

        if (getSupportActionBar() != null) {
            getSupportActionBar().setBackgroundDrawable(new ColorDrawable(SurfaceColors.SURFACE_0.getColor(this)));
            getSupportActionBar().setElevation(0f);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        defaultSp = PreferenceManager.getDefaultSharedPreferences(this);
        defaultSp.registerOnSharedPreferenceChangeListener(this);

        if (defaultSp.getBoolean("screen", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        if (useGlass()) {
            applyGlass(glassImage(), glassDim());
            glassStyle(findViewById(R.id.parent));
            // 分頁內容是後來才建立的，建立時再套樣式
            getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                    new FragmentManager.FragmentLifecycleCallbacks() {
                        @Override
                        public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f,
                                                          @NonNull View v, @Nullable Bundle state) {
                            glassStyle(v);
                        }
                    }, true);
        }
    }

    /** 卡片、輸入框半透明黑底，文字白色（按鈕文字不動） */
    protected void glassStyle(View view) {
        if (view instanceof MaterialCardView card) {
            card.setCardBackgroundColor(0x66000000);
            card.setCardElevation(0f);
        }
        if (view instanceof TextInputLayout input) {
            input.setBoxBackgroundColor(0x80000000);
            input.setBoxCornerRadii(32f, 32f, 32f, 32f);
            input.setDefaultHintTextColor(ColorStateList.valueOf(Color.WHITE));
        }
        if (view instanceof TextView text && !(view instanceof Button)) {
            text.setTextColor(Color.WHITE);
            text.setHintTextColor(0xB3FFFFFF);
        }
        if (view instanceof ViewGroup group) {
            boolean afterDivider = false;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof MaterialDivider) {
                    afterDivider = true;
                } else if (afterDivider && child instanceof LinearLayout && child.getBackground() == null) {
                    // 分隔線下面的結果區塊（收益、收益率……）加黑底
                    float dp = getResources().getDisplayMetrics().density;
                    GradientDrawable box = new GradientDrawable();
                    box.setColor(0x66000000);
                    box.setCornerRadius(16 * dp);
                    child.setBackground(box);
                    child.setPadding((int) (16 * dp), (int) (10 * dp), (int) (16 * dp), (int) (10 * dp));
                }
                glassStyle(child);
            }
        }
    }

    /** 上方分頁列：背景透明、拿掉底線 */
    protected void glassTabLayout(TabLayout layout) {
        if (!useGlass()) return;
        layout.setBackgroundColor(Color.TRANSPARENT);
        layout.setSelectedTabIndicator((Drawable) null);
    }

    /** 每個分頁標籤各自一塊圓角黑底 */
    protected void glassTab(TabLayout.Tab tab) {
        glassTab(tab, 160);
    }

    protected void glassTab(TabLayout.Tab tab, int minWidthDp) {
        if (!useGlass()) return;
        float dp = getResources().getDisplayMetrics().density;
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0x66000000);
        shape.setCornerRadius(16 * dp);
        tab.view.setBackground(new InsetDrawable(shape, (int) (6 * dp), 0, (int) (6 * dp), 0));
        tab.view.setMinimumWidth((int) (minWidthDp * dp));
    }

    protected abstract void setRootView();

    /** 套用背景圖和半透明樣式 */
    protected void applyGlass(int imageRes, int dimColor) {
        ImageView background = new ImageView(this);
        background.setImageResource(imageRes);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        background.setColorFilter(dimColor, PorterDuff.Mode.SRC_ATOP);
        ((ViewGroup) getWindow().getDecorView()).addView(background, 0,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));

        if (getSupportActionBar() != null) {
            float dp = getResources().getDisplayMetrics().density;

            android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
            shape.setColor(0x80000000);
            shape.setCornerRadius(16 * dp);

            // 只在左上角「返回箭頭＋標題」後面畫黑底
            android.graphics.drawable.LayerDrawable titleBg =
                    new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{shape});
            titleBg.setLayerGravity(0, android.view.Gravity.BOTTOM | android.view.Gravity.LEFT);
            // 寬度 = 返回箭頭 80dp + 每個字約 22dp
            int titleWidth = (int) ((80 + getTitle().length() * 22) * dp);
            titleBg.setLayerSize(0, titleWidth, (int) (48 * dp));
            titleBg.setLayerInset(0, (int) (8 * dp), 0, 0, (int) (9.54 * dp));

            getSupportActionBar().setBackgroundDrawable(titleBg);
        }

        styleViews(findViewById(R.id.parent));
    }

    private void styleViews(View view) {
        if (view instanceof MaterialCardView card) {
            card.setCardBackgroundColor(0x46000000);
            card.setCardElevation(0f);
        }
        if (view instanceof Button button && view.getId() != R.id.clean) {
            button.setTextColor(new ColorStateList(
                    new int[][]{{-android.R.attr.state_enabled}, {}},
                    new int[]{0x55FFFFFF, Color.WHITE}));
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                styleViews(group.getChildAt(i));
            }
        }
    }

    protected void applyWindowInsets(View view) {
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String key) {

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        defaultSp.unregisterOnSharedPreferenceChangeListener(this);
    }
}