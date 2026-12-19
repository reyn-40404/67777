package com.yangdai.calc.main.toolbox.functions.random;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.yangdai.calc.R;
import com.yangdai.calc.main.toolbox.functions.BaseFunctionActivity;


/**
 * @author 30415
 */
public class RandomNumberActivity extends BaseFunctionActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        super.onCreate(savedInstanceState);
        applyGlass(R.drawable.my_random , 0x26000000);

        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f,
                                                      @NonNull View v, @Nullable Bundle state) {
                        darkStyle(v);
                    }
                }, true);

        initView();
    }

    private void darkStyle(View view) {
        if (view instanceof MaterialCardView card) {
            card.setCardBackgroundColor(0x66000000);
            card.setCardElevation(0f);
        }
        if (view instanceof TextInputLayout input) {
            input.setBoxBackgroundColor(0x80000000);
            input.setBoxCornerRadii(32f, 32f, 32f, 32f);
            input.setDefaultHintTextColor(android.content.res.ColorStateList.valueOf(Color.WHITE));
        }
        if (view instanceof TextView text && !(view instanceof Button)) {
            text.setTextColor(Color.WHITE);
            text.setHintTextColor(0xB3FFFFFF);
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                darkStyle(group.getChildAt(i));
            }
        }
    }

    @Override
    protected void setRootView() {
        setContentView(R.layout.activity_random_number);
    }

    private void initView() {
        ViewPager2 mViewPager = findViewById(R.id.view_pager_main);
        TabLayout mTabLayout = findViewById(R.id.tab_view);

        final String[] tabs = new String[]{getString(R.string.generator), getString(R.string.draw), "輪盤", "擲硬幣"};
        final int[] icons = new int[]{R.drawable.random_dice, R.drawable.random_card, R.drawable.random_dice, R.drawable.random_coin};

        mViewPager.setAdapter(new FragmentStateAdapter(getSupportFragmentManager(), getLifecycle()) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                if (position == 0) {
                    return GeneratorFragment.newInstance();
                } else if (position == 1) {
                    return PickerFragment.newInstance();
                } else if (position == 2) {
                    return WheelFragment.newInstance();
                } else {
                    return CoinFragment.newInstance();
                }
            }

            @Override
            public int getItemCount() {
                return tabs.length;
            }
        });

        mTabLayout.setBackgroundColor(Color.TRANSPARENT);
        mTabLayout.setSelectedTabIndicator((Drawable) null);

        new TabLayoutMediator(mTabLayout, mViewPager,
                (tab, position) -> {
                    tab.setText(tabs[position]);
                    tab.setIcon(icons[position]);
                    float dp = getResources().getDisplayMetrics().density;
                    GradientDrawable shape = new GradientDrawable();
                    shape.setColor(0x66000000);
                    shape.setCornerRadius(16 * dp);
                    tab.view.setBackground(new InsetDrawable(
                            shape, (int) (6 * dp), 0, (int) (6 * dp), 0));
                }).attach();

        // 分頁寬度：寬螢幕平分；窄螢幕每個至少 100dp，放不下的部分可橫向捲動，選中的分頁會自動捲進畫面
        float density = getResources().getDisplayMetrics().density;
        int minTabWidth = Math.max(getResources().getDisplayMetrics().widthPixels / tabs.length,
                (int) (100 * density));
        for (int i = 0; i < tabs.length; i++) {
            TabLayout.Tab t = mTabLayout.getTabAt(i);
            if (t != null) {
                t.view.setMinimumWidth(minTabWidth);
            }
        }
    }
}
