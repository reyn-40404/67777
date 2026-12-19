package com.yangdai.calc.main.calculator;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

/** 進階計算機的歷史紀錄頁：點一筆會把結果放進算式並回到計算機 */
public class AdvancedHistoryFragment extends Fragment {

    private static final String PREFS = "advanced_calculator";
    private static final String KEY_HISTORY = "history";

    private LinearLayout list;
    private TextView empty;

    public static AdvancedHistoryFragment newInstance() {
        return new AdvancedHistoryFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context context = requireContext();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(8), dp(12), dp(8));

        // 標題列
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(context);
        title.setText("歷史紀錄");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setTextColor(Color.WHITE);
        title.setPadding(dp(12), dp(8), dp(12), dp(8));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        title.setBackground(rounded(0x80000000, 16));

        TextView clear = new TextView(context);
        clear.setText("清除全部");
        clear.setTextColor(Color.WHITE);
        clear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        clear.setPadding(dp(14), dp(8), dp(14), dp(8));
        clear.setBackground(rounded(0xB3FB7730, 16));
        clear.setOnClickListener(v -> {
            prefs().edit().remove(KEY_HISTORY).apply();
            refresh();
        });
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clearParams.setMarginStart(dp(8));
        header.addView(clear, clearParams);

        // 清單
        ScrollView scroll = new ScrollView(context);
        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollParams.topMargin = dp(8);
        root.addView(scroll, scrollParams);

        empty = new TextView(context);
        empty.setText("還沒有歷史紀錄\n算完按 = 就會記在這裡");
        empty.setGravity(Gravity.CENTER);
        empty.setTextColor(Color.WHITE);
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        empty.setPadding(dp(16), dp(16), dp(16), dp(16));
        empty.setBackground(rounded(0x80000000, 16));
        list.addView(empty);

        // 底部提示
        TextView hint = new TextView(context);
        hint.setText("⌃  往上滑回到計算機");
        hint.setGravity(Gravity.CENTER);
        hint.setTextColor(0xCCFFFFFF);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        hint.setPadding(dp(12), dp(8), dp(12), dp(4));
        root.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        refresh();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        if (list == null) return;
        Context context = list.getContext();
        list.removeAllViews();

        List<String[]> items = new ArrayList<>();
        String saved = prefs().getString(KEY_HISTORY, "");
        if (!saved.isEmpty()) {
            for (String line : saved.split("\n")) {
                String[] parts = line.split("\t");
                if (parts.length == 3) items.add(parts);
            }
        }
        if (items.isEmpty()) {
            list.addView(empty);
            return;
        }

        for (String[] item : items) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(Gravity.END);
            row.setPadding(dp(16), dp(10), dp(16), dp(10));
            row.setBackground(rounded(0x99000000, 16));

            TextView expression = new TextView(context);
            expression.setText(item[0]);
            expression.setTextColor(0xCCFFFFFF);
            expression.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            expression.setGravity(Gravity.END);
            row.addView(expression);

            TextView result = new TextView(context);
            result.setText("= " + item[1]);
            result.setTextColor(Color.WHITE);
            result.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
            result.setGravity(Gravity.END);
            row.addView(result);

            row.setOnClickListener(v -> {
                // 把結果放進計算機的算式，並切回計算機
                Bundle bundle = new Bundle();
                bundle.putString("value", item[2]);
                getParentFragmentManager().setFragmentResult("advancedInsert", bundle);
                getParentFragmentManager().setFragmentResult("advancedShowCalculator", new Bundle());
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(6);
            list.addView(row, params);
        }
    }

    private SharedPreferences prefs() {
        return requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
