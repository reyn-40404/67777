package com.yangdai.calc.main.toolbox.functions.converter;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.icu.math.BigDecimal;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.ListPopupWindow;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.button.MaterialButton;
import com.yangdai.calc.R;
import com.yangdai.calc.utils.Utils;

/**
 * 單位換算的其中一頁（長度、面積、體積……各一頁），由 UnitActivity 的 ViewPager2 管理，
 * 跟方程式的 LinearFragment / QuadraticFragment 是同一種做法。
 * 這一頁只有上方的輸入／結果卡片；數字鍵盤固定在 Activity，按鍵透過 handleKey() 傳進來。
 */
public class UnitFragment extends Fragment implements TextWatcher,
        SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String ARG_FLAG = "flag";
    private static final String STATE_INPUT = "input";
    private static final String STATE_INPUT_UNIT = "inputStr";
    private static final String STATE_OUTPUT_UNIT = "outputStr";

    /**
     * 1：长度换算；2：面积换算；
     * 3：体积转换 4: 质量 5: 温度 6: 容量 7: 压力 8: 热量 9: 速度 10: 时间 11: 角度 12: 功率
     */
    private int flag = 1;
    private TextView tvInput, tvOutput;
    private String inputStr = "", outputStr = "";
    private String input = "";
    private Button btInput, btOutput;
    private SharedPreferences defaultSp;

    private static final String[] ITEMS_DISTANCE = {"nm", "μm", "mm", "cm", "in", "dm", "ft", "yd", "m", "km", "mi", "NM"};
    private static final String[] ITEMS_AREA = {"mm²", "cm²", "in²", "dm²", "ft²", "m²", "坪", "a", "畝", "ha", "頃", "km²"};
    private static final String[] ITEMS_VOLUME = {"mL", "cc", "cm³", "公合", "pt", "qt", "L", "dm³", "gal", "公石", "m³"};
    private static final String[] ITEMS_MASS = {"mg", "g", "oz", "台兩", "兩", "lb", "斤", "台斤", "kg", "公擔", "t"};
    private static final String[] ITEMS_TEMPE = {"℃", "℉", "K"};
    private static final String[] ITEMS_STORAGE = {"bit", "B", "KB", "KiB", "MB", "MiB", "GB", "GiB", "TB", "TiB"};
    private static final String[] ITEMS_PRESSURE = {"Pa", "mmHg", "psi", "bar", "atm"};
    private static final String[] ITEMS_HEAT = {"J", "cal", "kcal"};
    private static final String[] ITEMS_SPEED = {"km/h", "mile/h", "knots", "m/s", "Mach", "km/s", "c"};
    private static final String[] ITEMS_TIME = {"μs", "ms", "s", "min", "h", "d", "wk", "年", "世紀"};
    private static final String[] ITEMS_ANGLE = {"″", "′", "grad", "°", "rad"};
    private static final String[] ITEMS_POWER = {"W", "J/s", "N•m/s", "ft•lb/s", "kg•m/s", "ps", "hp", "kW", "Btu/s", "kcal/s"};

    public UnitFragment() {
    }

    /** @param flag 1 = 長度、2 = 面積……12 = 功率（順序跟上方分頁一樣） */
    public static UnitFragment newInstance(int flag) {
        UnitFragment fragment = new UnitFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_FLAG, flag);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            flag = args.getInt(ARG_FLAG, 1);
        }
        // 分頁被回收後再滑回來，還原這頁輸入到一半的內容
        if (savedInstanceState != null) {
            input = savedInstanceState.getString(STATE_INPUT, "");
            inputStr = savedInstanceState.getString(STATE_INPUT_UNIT, "");
            outputStr = savedInstanceState.getString(STATE_OUTPUT_UNIT, "");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_unit, container, false);

        defaultSp = PreferenceManager.getDefaultSharedPreferences(requireContext());
        defaultSp.registerOnSharedPreferenceChangeListener(this);

        btInput = view.findViewById(R.id.input);
        btOutput = view.findViewById(R.id.output);
        tvInput = view.findViewById(R.id.change_1);
        tvOutput = view.findViewById(R.id.change_result);

        // 單位選擇按鈕文字白色，跟原本 UnitActivity 的樣式一樣
        ColorStateList white = new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{0x55FFFFFF, Color.WHITE});
        whitenButtons(view, white);

        // 原本在 xml 用 android:onClick 指到 Activity，Fragment 裡要自己綁
        btInput.setOnClickListener(v -> showOptions(v, itemsForFlag(), true));
        btOutput.setOnClickListener(v -> showOptions(v, itemsForFlag(), false));

        // 還原內容（先設文字，再掛監聽，最後手動算一次）
        if (!inputStr.isEmpty()) {
            btInput.setText(label(inputStr));
        }
        if (!outputStr.isEmpty()) {
            btOutput.setText(label(outputStr));
        }
        if (!input.isEmpty()) {
            tvInput.setText(Utils.formatNumber(input));
        }

        tvInput.addTextChangedListener(this);
        btInput.addTextChangedListener(this);
        btOutput.addTextChangedListener(this);
        refreshResult();

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_INPUT, input);
        outState.putString(STATE_INPUT_UNIT, inputStr);
        outState.putString(STATE_OUTPUT_UNIT, outputStr);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (tvInput != null) {
            tvInput.removeTextChangedListener(this);
        }
        if (btInput != null) {
            btInput.removeTextChangedListener(this);
        }
        if (btOutput != null) {
            btOutput.removeTextChangedListener(this);
        }
        if (defaultSp != null) {
            defaultSp.unregisterOnSharedPreferenceChangeListener(this);
        }
    }

    private void whitenButtons(View view, ColorStateList white) {
        if (view instanceof Button button && view.getId() != R.id.clean) {
            button.setTextColor(white);
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                whitenButtons(group.getChildAt(i), white);
            }
        }
    }

    /** 目前顯示的這一頁，才會收到 Activity 的數字鍵盤按鍵 */
    @Override
    public void onResume() {
        super.onResume();
        if (requireActivity() instanceof UnitActivity activity) {
            activity.setCurrentPage(this);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (requireActivity() instanceof UnitActivity activity) {
            activity.clearCurrentPage(this);
        }
    }

    /** 處理 Activity 數字鍵盤的按鍵：數字、小數點、刪除、清除、對調單位 */
    @SuppressLint("SetTextI18n")
    public void handleKey(View v) {
        if (v.getId() == R.id.delete) {
            if (!input.isEmpty()) {
                input = input.substring(0, input.length() - 1);
                tvInput.setText(Utils.formatNumber(input));
            }
        } else if (v.getId() == R.id.clean) {
            tvInput.setText("");
            tvOutput.setText("");
            input = "";
        } else if (v.getId() == R.id.switchUnit) {
            // 交换字符串的值
            String temp = inputStr;
            inputStr = outputStr;
            outputStr = temp;
            btInput.setText(label(inputStr));
            btOutput.setText(label(outputStr));
        } else {
            // 限制输入长度
            if (input.length() < 9) {
                String append = ((MaterialButton) v).getText().toString();
                if (".".equals(append)) {
                    if (input.isEmpty() || input.contains(".")) {
                        return;
                    }
                }
                input = input + append;
                tvInput.setText(Utils.formatNumber(input));
            }
        }
    }

    // 單位符號 → 中文名稱（頃、畝、坪本身就是中文，不需要）
    private static final java.util.Map<String, String> UNIT_NAMES = java.util.Map.ofEntries(
            java.util.Map.entry("nm", "奈米"),
            java.util.Map.entry("μm", "微米"),
            java.util.Map.entry("mm", "毫米"),
            java.util.Map.entry("cm", "公分"),
            java.util.Map.entry("in", "英吋"),
            java.util.Map.entry("dm", "公寸"),
            java.util.Map.entry("ft", "英尺"),
            java.util.Map.entry("yd", "碼"),
            java.util.Map.entry("m", "公尺"),
            java.util.Map.entry("km", "公里"),
            java.util.Map.entry("mi", "英里"),
            java.util.Map.entry("NM", "海里"),
            java.util.Map.entry("mm²", "平方毫米"),
            java.util.Map.entry("cm²", "平方公分"),
            java.util.Map.entry("in²", "平方英吋"),
            java.util.Map.entry("dm²", "平方公寸"),
            java.util.Map.entry("ft²", "平方英尺"),
            java.util.Map.entry("m²", "平方公尺"),
            java.util.Map.entry("a", "公畝"),
            java.util.Map.entry("ha", "公頃"),
            java.util.Map.entry("km²", "平方公里"),
            java.util.Map.entry("mL", "毫升"),
            java.util.Map.entry("cc", "立方公分"),
            java.util.Map.entry("cm³", "立方公分"),
            java.util.Map.entry("pt", "品脫（美制）"),
            java.util.Map.entry("qt", "夸脫（美制）"),
            java.util.Map.entry("L", "公升"),
            java.util.Map.entry("dm³", "立方公寸"),
            java.util.Map.entry("gal", "加侖（美制）"),
            java.util.Map.entry("m³", "立方公尺"),
            java.util.Map.entry("mg", "毫克"),
            java.util.Map.entry("g", "公克"),
            java.util.Map.entry("oz", "盎司"),
            java.util.Map.entry("兩", "市兩"),
            java.util.Map.entry("lb", "磅"),
            java.util.Map.entry("斤", "市斤"),
            java.util.Map.entry("kg", "公斤"),
            java.util.Map.entry("t", "公噸"),
            java.util.Map.entry("℃", "攝氏"),
            java.util.Map.entry("℉", "華氏"),
            java.util.Map.entry("K", "開氏"),
            java.util.Map.entry("bit", "位元"),
            java.util.Map.entry("B", "位元組"),
            java.util.Map.entry("KB", "千位元組"),
            java.util.Map.entry("KiB", "千位元組（二進位）"),
            java.util.Map.entry("MB", "百萬位元組"),
            java.util.Map.entry("MiB", "百萬位元組（二進位）"),
            java.util.Map.entry("GB", "十億位元組"),
            java.util.Map.entry("GiB", "十億位元組（二進位）"),
            java.util.Map.entry("TB", "兆位元組"),
            java.util.Map.entry("TiB", "兆位元組（二進位）"),
            java.util.Map.entry("Pa", "帕斯卡"),
            java.util.Map.entry("mmHg", "毫米汞柱"),
            java.util.Map.entry("psi", "磅力/平方英吋"),
            java.util.Map.entry("bar", "巴"),
            java.util.Map.entry("atm", "標準大氣壓"),
            java.util.Map.entry("J", "焦耳"),
            java.util.Map.entry("cal", "卡"),
            java.util.Map.entry("kcal", "大卡"),
            java.util.Map.entry("km/h", "公里/小時"),
            java.util.Map.entry("mile/h", "英里/小時"),
            java.util.Map.entry("knots", "節"),
            java.util.Map.entry("m/s", "公尺/秒"),
            java.util.Map.entry("Mach", "馬赫"),
            java.util.Map.entry("km/s", "公里/秒"),
            java.util.Map.entry("c", "光速"),
            java.util.Map.entry("μs", "微秒"),
            java.util.Map.entry("ms", "毫秒"),
            java.util.Map.entry("s", "秒"),
            java.util.Map.entry("min", "分鐘"),
            java.util.Map.entry("h", "小時"),
            java.util.Map.entry("d", "天"),
            java.util.Map.entry("wk", "週"),
            java.util.Map.entry("″", "角秒"),
            java.util.Map.entry("′", "角分"),
            java.util.Map.entry("grad", "梯度"),
            java.util.Map.entry("°", "度"),
            java.util.Map.entry("rad", "弧度"),
            java.util.Map.entry("W", "瓦"),
            java.util.Map.entry("J/s", "焦耳/秒"),
            java.util.Map.entry("N•m/s", "牛頓公尺/秒"),
            java.util.Map.entry("ft•lb/s", "英尺磅/秒"),
            java.util.Map.entry("kg•m/s", "公斤公尺/秒"),
            java.util.Map.entry("ps", "公制馬力"),
            java.util.Map.entry("hp", "馬力"),
            java.util.Map.entry("kW", "千瓦"),
            java.util.Map.entry("Btu/s", "英熱單位/秒"),
            java.util.Map.entry("kcal/s", "大卡/秒"));

    /** 顯示用文字：「km² 平方公里」 */
    private static String label(String symbol) {
        String name = UNIT_NAMES.get(symbol);
        return name == null ? symbol : symbol + " " + name;
    }

    private void showOptions(View view, String[] items, boolean isInput) {
        ListPopupWindow listPopupWindow = new ListPopupWindow(requireContext());
        listPopupWindow.setAnchorView(view);
        // 選單寬度依最長的項目決定，才能完整顯示
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setTextSize(16 * getResources().getDisplayMetrics().scaledDensity);
        float widest = 0;
        for (String item : items) {
            widest = Math.max(widest, paint.measureText(label(item)));
        }
        int padding = (int) (48 * getResources().getDisplayMetrics().density);
        listPopupWindow.setContentWidth(Math.max((int) widest + padding, view.getWidth()));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                com.google.android.material.R.layout.support_simple_spinner_dropdown_item, items) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                TextView text = (TextView) super.getView(position, convertView, parent);
                text.setText(label(getItem(position)));
                return text;
            }
        };
        listPopupWindow.setAdapter(adapter);
        listPopupWindow.setOnItemClickListener((parent, view1, position, id) -> {
            if (isInput) {
                inputStr = items[position];
                btInput.setText(label(inputStr));
            } else {
                outputStr = items[position];
                btOutput.setText(label(outputStr));
            }
            listPopupWindow.dismiss();
        });
        listPopupWindow.show();
    }

    private String[] itemsForFlag() {
        return switch (flag) {
            case 1 -> ITEMS_DISTANCE;
            case 2 -> ITEMS_AREA;
            case 3 -> ITEMS_VOLUME;
            case 4 -> ITEMS_MASS;
            case 5 -> ITEMS_TEMPE;
            case 6 -> ITEMS_STORAGE;
            case 7 -> ITEMS_PRESSURE;
            case 8 -> ITEMS_HEAT;
            case 9 -> ITEMS_SPEED;
            case 10 -> ITEMS_TIME;
            case 11 -> ITEMS_ANGLE;
            case 12 -> ITEMS_POWER;
            default -> new String[0];
        };
    }

    @SuppressLint("SetTextI18n")
    public void change() {
        String x = input;
        int scale = defaultSp.getInt("scale", 10);
        BigDecimal num;
        try {
            num = new BigDecimal(x);
        } catch (Exception e) {
            tvOutput.setText("");
            return;
        }

        UnitValue unitValue;
        switch (flag) {
            case 1 -> unitValue = convertUnit("a", inputStr, outputStr, num, scale);
            case 2 -> unitValue = convertUnit("b", inputStr, outputStr, num, scale);
            case 3 -> unitValue = convertUnit("c", inputStr, outputStr, num, scale);
            case 4 -> unitValue = convertUnit("e", inputStr, outputStr, num, scale);
            case 5 -> unitValue = convertTemperature(inputStr, outputStr, num, scale);
            case 6 -> unitValue = convertUnit("f", inputStr, outputStr, num, scale);
            case 7 -> unitValue = convertUnit("g", inputStr, outputStr, num, scale);
            case 8 -> unitValue = convertUnit("h", inputStr, outputStr, num, scale);
            case 9 -> unitValue = convertUnit("i", inputStr, outputStr, num, scale);
            case 10 -> unitValue = convertUnit("j", inputStr, outputStr, num, scale);
            case 11 -> unitValue = convertUnit("k", inputStr, outputStr, num, scale);
            case 12 -> unitValue = convertUnit("p", inputStr, outputStr, num, scale);
            default -> unitValue = null;
        }

        if (unitValue != null) {
            String res = unitValue.getValue().toBigDecimal().toPlainString();
            tvOutput.setText(Utils.formatNumber(res));
        } else {
            tvOutput.setText("");
        }
    }

    private UnitValue convertUnit(String unitType, String inputStr, String outputStr, BigDecimal num, int scale) {
        try {
            return UnitConverter.convert(unitType, inputStr, outputStr, num, scale);
        } catch (Exception e) {
            return null;
        }
    }

    private UnitValue convertTemperature(String inputStr, String outputStr, BigDecimal num, int scale) {
        // 先換成攝氏，再換成要的單位
        BigDecimal celsius = switch (inputStr) {
            case "℃" -> num;
            case "℉" -> num.subtract(BigDecimal.valueOf(32))
                    .divide(BigDecimal.valueOf(1.8), 10, BigDecimal.ROUND_HALF_UP);
            case "K" -> num.subtract(new BigDecimal("273.15"));
            default -> null;
        };
        if (celsius == null) {
            return new UnitValue(null, outputStr);
        }
        BigDecimal result = switch (outputStr) {
            case "℃" -> celsius;
            case "℉" -> celsius.multiply(BigDecimal.valueOf(1.8)).add(BigDecimal.valueOf(32));
            case "K" -> celsius.add(new BigDecimal("273.15"));
            default -> null;
        };
        if (result != null) {
            result = result.setScale(scale, BigDecimal.ROUND_HALF_UP);
        }
        return new UnitValue(result, outputStr);
    }


    /** 輸入、兩個單位都有了才換算，沒輸入就清空結果 */
    private void refreshResult() {
        if (!input.isEmpty()
                && !btInput.getText().toString().isEmpty() && !btOutput.getText().toString().isEmpty()) {
            change();
        }
        if (input.isEmpty()) {
            tvOutput.setText("");
        }
    }

    @Override
    public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

    }

    @Override
    public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

    }

    @Override
    public void afterTextChanged(Editable editable) {
        refreshResult();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String s) {
        if (getView() == null) {
            return;
        }
        if ("scale".equals(s)) {
            refreshResult();
        }
    }
}
