package com.yangdai.calc.main.calculator;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.yangdai.calc.R;
import com.yangdai.calc.main.DepthPageTransformer;

/**
 * 進階模式的容器：跟基礎一樣，往下滑（或按工具列的時鐘圖示）看歷史紀錄頁，
 * 第 0 頁是歷史紀錄、第 1 頁是計算機。
 */
public class AdvancedHostFragment extends Fragment {

    public static AdvancedHostFragment newInstance() {
        return new AdvancedHostFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        ViewPager2 pager = new ViewPager2(requireContext());
        pager.setId(R.id.advanced_pager);
        pager.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        pager.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return position == 0
                        ? AdvancedHistoryFragment.newInstance()
                        : AdvancedCalculatorFragment.newInstance();
            }

            @Override
            public int getItemCount() {
                return 2;
            }
        });
        pager.setPageTransformer(new DepthPageTransformer());
        pager.setCurrentItem(1, false);

        // 子頁面傳來的訊息：切到計算機／切到歷史紀錄
        getChildFragmentManager().setFragmentResultListener("advancedShowCalculator",
                getViewLifecycleOwner(), (key, result) -> pager.setCurrentItem(1));
        getChildFragmentManager().setFragmentResultListener("advancedShowHistory",
                getViewLifecycleOwner(), (key, result) -> pager.setCurrentItem(0));
        return pager;
    }
}
