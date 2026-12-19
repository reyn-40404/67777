package com.yangdai.calc.main.calculator;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

/**
 * 進階計算機：科學函數、記憶鍵（MC MR M+ M− MS）、2nd 反函數、角度／弧度、歷史紀錄、
 * 可以直接輸入完整算式再按 =。
 */
public class AdvancedCalculatorFragment extends Fragment {

    private static final String PREFS = "advanced_calculator";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_HISTORY = 50;

    // 顏色（前兩碼是透明度）
    private static final int COLOR_DIGIT = 0x99000000;
    private static final int COLOR_FUNCTION = 0x80333344;
    private static final int COLOR_OPERATOR = 0xB3445B8C;
    private static final int COLOR_EQUAL = 0xE63F6DD9;
    private static final int COLOR_CLEAR = 0xCCFB7730;
    private static final int COLOR_ACTIVE = 0xE6FB7730;
    private static final int COLOR_DISPLAY = 0x80000000;

    private static class Key {
        final String label;
        final String alt;
        final int row;
        final int col;
        final int span;
        final int color;
        final int textSize;

        Key(String label, String alt, int row, int col, int span, int color, int textSize) {
            this.label = label;
            this.alt = alt;
            this.row = row;
            this.col = col;
            this.span = span;
            this.color = color;
            this.textSize = textSize;
        }
    }

    private final List<Key> keys = new ArrayList<>();
    private final List<MaterialButton> buttons = new ArrayList<>();

    private TextView statusView;
    private TextView expressionView;
    private TextView resultView;

    private final StringBuilder expression = new StringBuilder();
    private boolean degrees = true;
    private boolean second = false;
    private boolean justEvaluated = false;
    private boolean hasMemory = false;
    private double memory = 0;
    private double ans = 0;
    private String lastResult = "";
    private boolean lastError = false;

    public static AdvancedCalculatorFragment newInstance() {
        return new AdvancedCalculatorFragment();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildKeys();
        if (savedInstanceState != null) {
            expression.append(savedInstanceState.getString("expression", ""));
            degrees = savedInstanceState.getBoolean("degrees", true);
            second = savedInstanceState.getBoolean("second", false);
            justEvaluated = savedInstanceState.getBoolean("justEvaluated", false);
            hasMemory = savedInstanceState.getBoolean("hasMemory", false);
            memory = savedInstanceState.getDouble("memory", 0);
            ans = savedInstanceState.getDouble("ans", 0);
            lastResult = savedInstanceState.getString("lastResult", "");
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("expression", expression.toString());
        outState.putBoolean("degrees", degrees);
        outState.putBoolean("second", second);
        outState.putBoolean("justEvaluated", justEvaluated);
        outState.putBoolean("hasMemory", hasMemory);
        outState.putDouble("memory", memory);
        outState.putDouble("ans", ans);
        outState.putString("lastResult", lastResult);
    }

    private void buildKeys() {
        keys.clear();
        int f = 15; // 函數鍵字體
        int n = 20; // 數字鍵字體
        // 第 1 列
        keys.add(new Key("2nd", null, 0, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("DEG", null, 0, 1, 1, COLOR_FUNCTION, f));
        keys.add(new Key("MC", null, 0, 2, 1, COLOR_FUNCTION, f));
        keys.add(new Key("MR", null, 0, 3, 1, COLOR_FUNCTION, f));
        keys.add(new Key("M+", null, 0, 4, 1, COLOR_FUNCTION, f));
        keys.add(new Key("M−", null, 0, 5, 1, COLOR_FUNCTION, f));
        keys.add(new Key("MS", null, 0, 6, 1, COLOR_FUNCTION, f));
        // 第 2 列
        keys.add(new Key("sin", "sin⁻¹", 1, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("cos", "cos⁻¹", 1, 1, 1, COLOR_FUNCTION, f));
        keys.add(new Key("tan", "tan⁻¹", 1, 2, 1, COLOR_FUNCTION, f));
        keys.add(new Key("(", null, 1, 3, 1, COLOR_FUNCTION, f));
        keys.add(new Key(")", null, 1, 4, 1, COLOR_FUNCTION, f));
        keys.add(new Key("⌫", null, 1, 5, 1, COLOR_OPERATOR, f));
        keys.add(new Key("AC", null, 1, 6, 1, COLOR_CLEAR, f));
        // 第 3 列
        keys.add(new Key("ln", "eˣ", 2, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("log", "10ˣ", 2, 1, 1, COLOR_FUNCTION, f));
        keys.add(new Key("7", null, 2, 2, 1, COLOR_DIGIT, n));
        keys.add(new Key("8", null, 2, 3, 1, COLOR_DIGIT, n));
        keys.add(new Key("9", null, 2, 4, 1, COLOR_DIGIT, n));
        keys.add(new Key("÷", null, 2, 5, 1, COLOR_OPERATOR, n));
        keys.add(new Key("√", "∛", 2, 6, 1, COLOR_FUNCTION, f));
        // 第 4 列
        keys.add(new Key("n!", null, 3, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("|x|", null, 3, 1, 1, COLOR_FUNCTION, f));
        keys.add(new Key("4", null, 3, 2, 1, COLOR_DIGIT, n));
        keys.add(new Key("5", null, 3, 3, 1, COLOR_DIGIT, n));
        keys.add(new Key("6", null, 3, 4, 1, COLOR_DIGIT, n));
        keys.add(new Key("×", null, 3, 5, 1, COLOR_OPERATOR, n));
        keys.add(new Key("x²", "x³", 3, 6, 1, COLOR_FUNCTION, f));
        // 第 5 列
        keys.add(new Key("π", null, 4, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("e", null, 4, 1, 1, COLOR_FUNCTION, f));
        keys.add(new Key("1", null, 4, 2, 1, COLOR_DIGIT, n));
        keys.add(new Key("2", null, 4, 3, 1, COLOR_DIGIT, n));
        keys.add(new Key("3", null, 4, 4, 1, COLOR_DIGIT, n));
        keys.add(new Key("−", null, 4, 5, 1, COLOR_OPERATOR, n));
        keys.add(new Key("xʸ", null, 4, 6, 1, COLOR_FUNCTION, f));
        // 第 6 列
        keys.add(new Key("Ans", null, 5, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("%", null, 5, 1, 1, COLOR_FUNCTION, f));
        keys.add(new Key("±", null, 5, 2, 1, COLOR_DIGIT, f));
        keys.add(new Key("0", null, 5, 3, 1, COLOR_DIGIT, n));
        keys.add(new Key(".", null, 5, 4, 1, COLOR_DIGIT, n));
        keys.add(new Key("+", null, 5, 5, 1, COLOR_OPERATOR, n));
        keys.add(new Key("1/x", null, 5, 6, 1, COLOR_FUNCTION, f));
        // 第 7 列
        keys.add(new Key("mod", null, 6, 0, 1, COLOR_FUNCTION, f));
        keys.add(new Key("=", null, 6, 1, 6, COLOR_EQUAL, 26));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        buttons.clear();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(4), dp(8), dp(8));

        // ---------- 顯示區 ----------
        LinearLayout display = new LinearLayout(context);
        display.setOrientation(LinearLayout.VERTICAL);
        display.setPadding(dp(16), dp(8), dp(16), dp(8));
        GradientDrawable displayBg = new GradientDrawable();
        displayBg.setColor(COLOR_DISPLAY);
        displayBg.setCornerRadius(dp(20));
        display.setBackground(displayBg);
        root.addView(display, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 2f));

        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        display.addView(topRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        statusView = new TextView(context);
        statusView.setTextColor(0xCCFFFFFF);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        topRow.addView(statusView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView historyButton = new TextView(context);
        historyButton.setText("歷史紀錄");
        historyButton.setTextColor(Color.WHITE);
        historyButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        historyButton.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable chip = new GradientDrawable();
        chip.setColor(0x33FFFFFF);
        chip.setCornerRadius(dp(16));
        historyButton.setBackground(chip);
        historyButton.setOnClickListener(v ->
                getParentFragmentManager().setFragmentResult("advancedShowHistory", new Bundle()));
        topRow.addView(historyButton);

        expressionView = new TextView(context);
        expressionView.setTextColor(0xCCFFFFFF);
        expressionView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        expressionView.setMaxLines(2);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                expressionView, 14, 26, 1, TypedValue.COMPLEX_UNIT_SP);
        display.addView(expressionView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        resultView = new TextView(context);
        resultView.setTextColor(Color.WHITE);
        resultView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        resultView.setMaxLines(1);
        resultView.setTypeface(resultView.getTypeface(), android.graphics.Typeface.BOLD);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                resultView, 20, 48, 1, TypedValue.COMPLEX_UNIT_SP);
        display.addView(resultView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.2f));

        // ---------- 按鍵 ----------
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(7);
        grid.setRowCount(7);
        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 5f);
        gridParams.topMargin = dp(6);
        root.addView(grid, gridParams);

        for (Key key : keys) {
            MaterialButton button = new MaterialButton(context);
            button.setAllCaps(false);
            button.setInsetTop(0);
            button.setInsetBottom(0);
            button.setMinWidth(0);
            button.setMinHeight(0);
            button.setMinimumWidth(0);
            button.setMinimumHeight(0);
            button.setPadding(0, 0, 0, 0);
            button.setCornerRadius(dp(14));
            button.setTextColor(Color.WHITE);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, key.textSize);
            button.setBackgroundTintList(ColorStateList.valueOf(key.color));
            button.setOnClickListener(v -> press(key));

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(key.row, 1f), GridLayout.spec(key.col, key.span, 1f));
            lp.width = 0;
            lp.height = 0;
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            grid.addView(button, lp);
            buttons.add(button);
        }

        refreshKeys();
        updateDisplay();

        // 歷史紀錄頁點了某一筆，會把結果傳過來
        getParentFragmentManager().setFragmentResultListener("advancedInsert",
                getViewLifecycleOwner(), (requestKey, result) -> {
                    String value = result.getString("value", "");
                    if (value.isEmpty()) return;
                    startFresh();
                    expression.append(value.startsWith("-") ? "(" + value + ")" : value);
                    updateDisplay();
                });
        return root;
    }

    // ---------- 按鍵處理 ----------
    private void press(Key key) {
        String k = (second && key.alt != null) ? key.alt : key.label;

        if (k.length() == 1 && (Character.isDigit(k.charAt(0)) || k.equals("."))) {
            startFresh();
            expression.append(k);
            updateDisplay();
            return;
        }

        switch (k) {
            case "2nd":
                second = !second;
                refreshKeys();
                return;
            case "DEG":
                degrees = !degrees;
                refreshKeys();
                updateDisplay();
                return;
            case "MC":
                hasMemory = false;
                memory = 0;
                updateStatus();
                return;
            case "MR":
                if (!hasMemory) return;
                startFresh();
                String value = plain(memory);
                expression.append(memory < 0 ? "(" + value + ")" : value);
                break;
            case "M+":
            case "M−":
            case "MS": {
                Double current = currentValue();
                if (current == null) {
                    Toast.makeText(requireContext(), "目前沒有可以存的數字", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (k.equals("M+")) {
                    memory += current;
                } else if (k.equals("M−")) {
                    memory -= current;
                } else {
                    memory = current;
                }
                hasMemory = true;
                updateStatus();
                return;
            }
            case "AC":
                expression.setLength(0);
                justEvaluated = false;
                lastError = false;
                lastResult = "";
                break;
            case "⌫":
                backspace();
                break;
            case "=":
                evaluate();
                return;
            case "+":
            case "−":
            case "×":
            case "÷":
                binary(k);
                break;
            case "mod":
                continueFromAnswer();
                expression.append(" mod ");
                break;
            case "n!":
            case "%":
                continueFromAnswer();
                if (expression.length() == 0) return;
                expression.append(k.equals("n!") ? "!" : "%");
                break;
            case "x²":
                continueFromAnswer();
                if (expression.length() == 0) return;
                expression.append("^2");
                break;
            case "x³":
                continueFromAnswer();
                if (expression.length() == 0) return;
                expression.append("^3");
                break;
            case "xʸ":
                continueFromAnswer();
                if (expression.length() == 0) return;
                expression.append("^");
                break;
            case "1/x":
                continueFromAnswer();
                if (expression.length() == 0) return;
                expression.append("^(−1)");
                break;
            case "±":
                toggleSign();
                break;
            case "(":
                startFresh();
                expression.append("(");
                break;
            case ")":
                if (justEvaluated || openParentheses() <= 0) return;
                expression.append(")");
                break;
            case "π":
            case "e":
            case "Ans":
                startFresh();
                expression.append(k);
                break;
            case "eˣ":
                startFresh();
                expression.append("e^(");
                break;
            case "10ˣ":
                startFresh();
                if (endsWithNumber()) expression.append("×");
                expression.append("10^(");
                break;
            case "|x|":
                startFresh();
                expression.append("abs(");
                break;
            default:
                // sin cos tan sin⁻¹ cos⁻¹ tan⁻¹ ln log √ ∛
                startFresh();
                expression.append(k).append("(");
                break;
        }
        updateDisplay();
    }

    /** 剛算完又輸入數字／函數，就重新開始 */
    private void startFresh() {
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
            lastError = false;
        }
    }

    /** 剛算完又輸入運算符號，就接著上一個答案繼續算 */
    private void continueFromAnswer() {
        if (justEvaluated) {
            expression.setLength(0);
            expression.append("Ans");
            justEvaluated = false;
            lastError = false;
        }
    }

    private void binary(String op) {
        continueFromAnswer();
        if (expression.length() == 0) {
            if (op.equals("−")) {
                expression.append("−");
                return;
            }
            expression.append("Ans");
        }
        char last = expression.charAt(expression.length() - 1);
        if (last == '(' && !op.equals("−")) {
            return;
        }
        if ("+−×÷^".indexOf(last) >= 0) {
            if (op.equals("−") && "×÷^".indexOf(last) >= 0) {
                expression.append(op);
                return;
            }
            expression.setLength(expression.length() - 1);
        }
        expression.append(op);
    }

    private void backspace() {
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
            lastError = false;
            return;
        }
        String s = expression.toString();
        String[] tokens = {"sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "ln(", "log(",
                "√(", "∛(", "abs(", "Ans", " mod "};
        for (String token : tokens) {
            if (s.endsWith(token)) {
                expression.setLength(s.length() - token.length());
                return;
            }
        }
        if (s.length() > 0) {
            expression.setLength(s.length() - 1);
        }
    }

    private void toggleSign() {
        startFresh();
        String s = expression.toString();
        java.util.regex.Matcher negative = java.util.regex.Pattern.compile("\\(−([0-9.]+)\\)$").matcher(s);
        if (negative.find()) {
            expression.setLength(negative.start());
            expression.append(negative.group(1));
            return;
        }
        java.util.regex.Matcher number = java.util.regex.Pattern.compile("([0-9.]+)$").matcher(s);
        if (number.find()) {
            String digits = number.group(1);
            expression.setLength(number.start());
            expression.append("(−").append(digits).append(")");
        } else if (s.isEmpty()) {
            expression.append("−");
        }
    }

    private int openParentheses() {
        int open = 0;
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c == '(') open++;
            if (c == ')') open--;
        }
        return open;
    }

    private boolean endsWithNumber() {
        if (expression.length() == 0) return false;
        char last = expression.charAt(expression.length() - 1);
        return Character.isDigit(last) || last == '.';
    }

    // ---------- 計算 ----------
    private void evaluate() {
        if (expression.length() == 0 || justEvaluated) {
            return;
        }
        try {
            double value = AdvancedEvaluator.evaluate(expression.toString(), degrees, ans);
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new AdvancedEvaluator.MathError("數字太大");
            }
            ans = value;
            lastResult = AdvancedEvaluator.format(value);
            lastError = false;
            addHistory(expression.toString(), lastResult, plain(value));
        } catch (AdvancedEvaluator.MathError e) {
            lastResult = e.getMessage();
            lastError = true;
        }
        justEvaluated = true;
        updateDisplay();
    }

    /** 目前畫面上的數值（有算式就算算式，沒有就用上一個答案） */
    @Nullable
    private Double currentValue() {
        if (justEvaluated) {
            return lastError ? null : ans;
        }
        if (expression.length() == 0) {
            return ans;
        }
        try {
            return AdvancedEvaluator.evaluate(expression.toString(), degrees, ans);
        } catch (AdvancedEvaluator.MathError e) {
            return null;
        }
    }

    /** 不用科學記號的數字文字，可以放回算式裡 */
    private static String plain(double value) {
        if (Math.abs(value) < 1e-12) return "0";
        return new BigDecimal(value).round(new MathContext(12)).stripTrailingZeros().toPlainString();
    }

    // ---------- 畫面 ----------
    private void updateDisplay() {
        if (expressionView == null) return;
        String shown = expression.toString();
        expressionView.setText(justEvaluated ? shown + " =" : shown);

        if (justEvaluated) {
            resultView.setText(lastResult);
            resultView.setTextColor(lastError ? 0xFFFF8A80 : Color.WHITE);
        } else if (expression.length() == 0) {
            resultView.setText("0");
            resultView.setTextColor(Color.WHITE);
        } else {
            // 即時預覽：算得出來就顯示淡淡的結果
            String preview = "";
            try {
                double value = AdvancedEvaluator.evaluate(shown, degrees, ans);
                if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                    preview = AdvancedEvaluator.format(value);
                }
            } catch (AdvancedEvaluator.MathError ignored) {
            }
            resultView.setText(preview);
            resultView.setTextColor(0xB3FFFFFF);
        }
        updateStatus();
    }

    private void updateStatus() {
        if (statusView == null) return;
        String text = degrees ? "角度 DEG" : "弧度 RAD";
        if (hasMemory) {
            text += "    M = " + AdvancedEvaluator.format(memory);
        }
        statusView.setText(text);
    }

    private void refreshKeys() {
        for (int i = 0; i < keys.size(); i++) {
            Key key = keys.get(i);
            MaterialButton button = buttons.get(i);
            String label = (second && key.alt != null) ? key.alt : key.label;
            if (key.label.equals("DEG")) {
                label = degrees ? "DEG" : "RAD";
            }
            button.setText(label);
            int color = key.color;
            if (key.label.equals("2nd") && second) {
                color = COLOR_ACTIVE;
            } else if (second && key.alt != null) {
                color = 0xB3665533;
            }
            button.setBackgroundTintList(ColorStateList.valueOf(color));
        }
        updateStatus();
    }

    // ---------- 歷史紀錄 ----------
    private SharedPreferences prefs() {
        return requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private List<String[]> readHistory() {
        List<String[]> list = new ArrayList<>();
        String saved = prefs().getString(KEY_HISTORY, "");
        if (saved.isEmpty()) return list;
        for (String line : saved.split("\n")) {
            String[] parts = line.split("\t");
            if (parts.length == 3) list.add(parts);
        }
        return list;
    }

    private void addHistory(String expr, String display, String plainValue) {
        List<String[]> list = readHistory();
        list.add(0, new String[]{expr, display, plainValue});
        while (list.size() > MAX_HISTORY) {
            list.remove(list.size() - 1);
        }
        StringBuilder builder = new StringBuilder();
        for (String[] item : list) {
            if (builder.length() > 0) builder.append("\n");
            builder.append(item[0]).append("\t").append(item[1]).append("\t").append(item[2]);
        }
        prefs().edit().putString(KEY_HISTORY, builder.toString()).apply();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
