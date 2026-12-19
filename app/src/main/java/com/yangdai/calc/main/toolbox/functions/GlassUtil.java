package com.yangdai.calc.main.toolbox.functions;

import android.app.Dialog;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.Window;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.MaterialDatePicker;

public class GlassUtil {

    private GlassUtil() {
    }

    /** 顯示日期選擇器，並把視窗背景改成半透明圓角 */
    public static void showDatePicker(MaterialDatePicker<?> picker, FragmentManager manager, String tag) {
        picker.show(manager, tag);
        manager.executePendingTransactions();
        Dialog dialog = picker.getDialog();
        if (dialog == null || dialog.getWindow() == null) return;

        Window window = dialog.getWindow();
        float dp = window.getContext().getResources().getDisplayMetrics().density;
        GradientDrawable shape = new GradientDrawable();
        // CC = 80% 不透明，想更透就改成 99
        shape.setColor(0xCC1C1B1F);
        shape.setCornerRadius(28 * dp);
        int inset = (int) (16 * dp);
        window.setBackgroundDrawable(new InsetDrawable(shape, inset));
    }
}
