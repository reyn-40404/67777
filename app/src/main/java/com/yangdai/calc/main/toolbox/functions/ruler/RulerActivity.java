package com.yangdai.calc.main.toolbox.functions.ruler;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatDelegate;

import com.yangdai.calc.R;
import com.yangdai.calc.main.toolbox.functions.BaseFunctionActivity;

public class RulerActivity extends BaseFunctionActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        super.onCreate(savedInstanceState);
        applyGlass(R.drawable.my_ruler, 0x26000000);

        // 兩把尺的底板改半透明，數值 0~255，越小越透
        findViewById(R.id.card_layout_2).getBackground().mutate().setAlpha(100);
        findViewById(R.id.constraintLayout4).getBackground().mutate().setAlpha(100);
    }

    @Override
    protected void setRootView() {
        setContentView(R.layout.activity_ruler);
    }
}