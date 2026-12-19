    package com.yangdai.calc.main.toolbox.functions.fraction;

    import android.graphics.Color;
    import android.os.Bundle;
    import android.view.View;
    import android.view.ViewGroup;

    import androidx.annotation.NonNull;
    import androidx.annotation.Nullable;
    import androidx.appcompat.app.AppCompatDelegate;
    import androidx.fragment.app.Fragment;
    import androidx.fragment.app.FragmentManager;
    import androidx.viewpager2.adapter.FragmentStateAdapter;
    import androidx.viewpager2.widget.ViewPager2;

    import com.google.android.material.card.MaterialCardView;
    import com.google.android.material.tabs.TabLayout;
    import com.google.android.material.tabs.TabLayoutMediator;
    import com.yangdai.calc.R;
    import com.yangdai.calc.main.toolbox.functions.BaseFunctionActivity;


    /**
     * @author 30415
     */
    public class FractionActivity extends BaseFunctionActivity {

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            super.onCreate(savedInstanceState);
            applyGlass(R.drawable.my_fraction, 0x00000000);

            // 三個分頁是後來才建立的，建立時再把卡片改半透明
            getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                    new FragmentManager.FragmentLifecycleCallbacks() {
                        @Override
                        public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f,
                                                          @NonNull View v, @Nullable Bundle state) {
                            glassCards(v);
                        }
                    }, true);

            initView();
        }

        private void glassCards(View view) {
            if (view instanceof MaterialCardView card) {
                card.setCardBackgroundColor(0x46000000);
                card.setCardElevation(0f);
            }
            if (view instanceof android.widget.TextView text
                    && !(view instanceof android.widget.Button)) {
                // 文字和輸入的數字改白色
                text.setTextColor(Color.WHITE);
                text.setHintTextColor(0xB3FFFFFF);

                // 「(xx) 表示小數循環」加圓角灰底
                if (getString(R.string.xx).contentEquals(text.getText())) {
                    android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
                    shape.setColor(0x66000000);
                    shape.setCornerRadius(16 * getResources().getDisplayMetrics().density);
                    text.setBackground(shape);
                    text.setPadding(24, 8, 24, 8);
                }
            }
            if (view instanceof ViewGroup group) {
                for (int i = 0; i < group.getChildCount(); i++) {
                    glassCards(group.getChildAt(i));
                }
            }
        }

        @Override
        protected void setRootView() {
            setContentView(R.layout.activity_fraction);
        }

        private void initView() {
            ViewPager2 mViewPager = findViewById(R.id.view_pager_main);
            TabLayout mTabLayout = findViewById(R.id.tab_view);
            mTabLayout.setBackgroundColor(Color.TRANSPARENT);
            final String[] tabs = new String[]{getString(R.string.toDecimal), getString(R.string.toFraction), getString(R.string.factorization)};
            final int[] icons = new int[]{R.drawable.fraction_icon, R.drawable.decimal_icon, R.drawable.factor_icon};

            mViewPager.setAdapter(new FragmentStateAdapter(getSupportFragmentManager(), getLifecycle()) {
                @NonNull
                @Override
                public Fragment createFragment(int position) {
                    if (position == 0) {
                        return ToDecimalFragment.newInstance();
                    } else if (position == 1) {
                        return ToFractionFragment.newInstance();
                    } else {
                        return FractorizationFragment.newInstance();
                    }
                }

                @Override
                public int getItemCount() {
                    return tabs.length;
                }
            });

            new TabLayoutMediator(mTabLayout, mViewPager,
                    (tab, position) -> {
                        tab.setText(tabs[position]);
                        tab.setIcon(icons[position]);
                        tab.view.setMinimumWidth((int) (160 * getResources().getDisplayMetrics().density));

                        float dp = getResources().getDisplayMetrics().density;
                        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
                        shape.setColor(0x67000000);
                        shape.setCornerRadius(16 * dp);

                        // 左右各留 6dp，三塊才會分開
                        tab.view.setBackground(new android.graphics.drawable.InsetDrawable(
                                shape, (int) (6 * dp), 0, (int) (6 * dp), 0));
                    }).attach();
        }
    }