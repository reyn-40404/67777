package com.yangdai.calc.main;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.yangdai.calc.main.calculator.AdvancedHostFragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.yangdai.calc.R;
import com.yangdai.calc.main.calculator.CalculatorFragment;
import com.yangdai.calc.main.calculator.HistoryListFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * @author 30415
 */
public class MainFragment extends Fragment {
    private MyPagerAdapter myPagerAdapter;

    public MainFragment() {
    }

    public static MainFragment newInstance() {
        return new MainFragment();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        List<Fragment> fragments = new ArrayList<>();
        fragments.add(HistoryListFragment.newInstance());
        fragments.add(CalculatorFragment.newInstance());
        myPagerAdapter = new MyPagerAdapter(getChildFragmentManager(), getLifecycle(), fragments);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_main, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ViewPager2 viewPager2 = view.findViewById(R.id.view_pager);
        viewPager2.setAdapter(myPagerAdapter);
        viewPager2.setPageTransformer(new DepthPageTransformer());
        viewPager2.setCurrentItem(1, false);

        // ---------- 基礎／進階 切換 ----------
        View advancedContainer = view.findViewById(R.id.advanced_container);
        MaterialButtonToggleGroup modeGroup = view.findViewById(R.id.mode_group);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());

        if (getChildFragmentManager().findFragmentByTag("advanced") == null) {
            getChildFragmentManager().beginTransaction()
                    .add(R.id.advanced_container, AdvancedHostFragment.newInstance(), "advanced")
                    .commitNow();
        }

        boolean advanced = "advanced".equals(prefs.getString("calculator_mode", "basic"));
        modeGroup.check(advanced ? R.id.mode_advanced : R.id.mode_basic);
        viewPager2.setVisibility(advanced ? View.GONE : View.VISIBLE);
        advancedContainer.setVisibility(advanced ? View.VISIBLE : View.GONE);

        // 左滑 → 進階，右滑 → 基礎
        if (view instanceof SwipeLinearLayout) {
            ((SwipeLinearLayout) view).setOnHorizontalSwipeListener(toLeft ->
                    modeGroup.check(toLeft ? R.id.mode_advanced : R.id.mode_basic));
        }

        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            boolean toAdvanced = checkedId == R.id.mode_advanced;
            viewPager2.setVisibility(toAdvanced ? View.GONE : View.VISIBLE);
            advancedContainer.setVisibility(toAdvanced ? View.VISIBLE : View.GONE);
            prefs.edit().putString("calculator_mode", toAdvanced ? "advanced" : "basic").apply();
        });
    }

}