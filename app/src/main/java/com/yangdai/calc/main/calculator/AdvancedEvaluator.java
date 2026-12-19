package com.yangdai.calc.main.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

/**
 * 進階計算機的運算式計算器（純 Java，不依賴 Android）。
 * 支援：+ − × ÷ ^ mod ! % ( )、sin cos tan 與反函數、ln log √ ∛ abs、π e Ans，
 * 括號沒關也能算（自動補上），數字和括號、函數之間可以省略乘號（例如 2π、3(4)）。
 */
public class AdvancedEvaluator {

    public static class MathError extends Exception {
        public MathError(String message) {
            super(message);
        }
    }

    private static final String[] NAMES = {"sin⁻¹", "cos⁻¹", "tan⁻¹", "sin", "cos", "tan",
            "ln", "log", "√", "∛", "abs", "mod", "Ans", "π", "e"};
    private static final String[] FUNCTIONS = {"sin⁻¹", "cos⁻¹", "tan⁻¹", "sin", "cos", "tan",
            "ln", "log", "√", "∛", "abs"};

    private final List<String> tokens = new ArrayList<>();
    private int pos;
    private final boolean degrees;
    private final double ans;

    private AdvancedEvaluator(String expression, boolean degrees, double ans) throws MathError {
        this.degrees = degrees;
        this.ans = ans;
        tokenize(expression);
    }

    /** 計算算式，失敗時丟出 MathError */
    public static double evaluate(String expression, boolean degrees, double ans) throws MathError {
        AdvancedEvaluator e = new AdvancedEvaluator(expression, degrees, ans);
        if (e.tokens.isEmpty()) {
            throw new MathError("空");
        }
        double value = e.parseExpression();
        if (e.pos < e.tokens.size()) {
            throw new MathError("格式錯誤");
        }
        return value;
    }

    /** 把結果轉成顯示用文字（最多 12 位有效數字） */
    public static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "錯誤";
        }
        if (Math.abs(value) < 1e-12) {
            return "0";
        }
        BigDecimal decimal = new BigDecimal(value).round(new MathContext(12)).stripTrailingZeros();
        double abs = Math.abs(value);
        if (abs >= 1e15 || abs < 1e-9) {
            return decimal.toString().replace("E+", "E");
        }
        return decimal.toPlainString();
    }

    // ---------- 斷詞 ----------
    private void tokenize(String s) throws MathError {
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (Character.isDigit(c) || c == '.') {
                int start = i;
                boolean dot = false;
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                    if (s.charAt(i) == '.') {
                        if (dot) throw new MathError("格式錯誤");
                        dot = true;
                    }
                    i++;
                }
                String number = s.substring(start, i);
                if (number.equals(".")) throw new MathError("格式錯誤");
                tokens.add(number);
            } else {
                String matched = null;
                for (String name : NAMES) {
                    if (s.startsWith(name, i)) {
                        matched = name;
                        break;
                    }
                }
                if (matched != null) {
                    tokens.add(matched);
                    i += matched.length();
                } else if ("+−-×*÷/^!%()".indexOf(c) >= 0) {
                    String op = String.valueOf(c);
                    if (op.equals("-")) op = "−";
                    if (op.equals("*")) op = "×";
                    if (op.equals("/")) op = "÷";
                    tokens.add(op);
                    i++;
                } else {
                    throw new MathError("格式錯誤");
                }
            }
        }
    }

    private String peek() {
        return pos < tokens.size() ? tokens.get(pos) : null;
    }

    private static boolean isNumber(String t) {
        return t != null && (Character.isDigit(t.charAt(0)) || t.charAt(0) == '.');
    }

    private static boolean isFunction(String t) {
        for (String f : FUNCTIONS) {
            if (f.equals(t)) return true;
        }
        return false;
    }

    /** 下一個 token 是不是一個「項目的開頭」（用來判斷省略的乘號） */
    private boolean startsPrimary(String t) {
        return t != null && (isNumber(t) || isFunction(t) || t.equals("(")
                || t.equals("π") || t.equals("e") || t.equals("Ans"));
    }

    // ---------- 文法 ----------
    // expression = term { (+|−) term }
    private double parseExpression() throws MathError {
        int start = pos;
        double left = parseTerm();
        while (peek() != null && (peek().equals("+") || peek().equals("−"))) {
            String op = tokens.get(pos++);
            int termStart = pos;
            double right = parseTerm();
            // 200 + 10% = 220：百分比相對於左邊的數
            if (pos - termStart == 2 && tokens.get(pos - 1).equals("%") && isNumber(tokens.get(termStart))) {
                right = left * right;
            }
            left = op.equals("+") ? left + right : left - right;
        }
        return left;
    }

    // term = unary { (×|÷|mod|省略乘號) unary }
    private double parseTerm() throws MathError {
        double left = parseUnary();
        while (true) {
            String t = peek();
            if (t == null) break;
            if (t.equals("×")) {
                pos++;
                left *= parseUnary();
            } else if (t.equals("÷")) {
                pos++;
                double right = parseUnary();
                if (right == 0) throw new MathError("不能除以 0");
                left /= right;
            } else if (t.equals("mod")) {
                pos++;
                double right = parseUnary();
                if (right == 0) throw new MathError("不能除以 0");
                left = left % right;
            } else if (startsPrimary(t)) {
                left *= parseUnary();
            } else {
                break;
            }
        }
        return left;
    }

    // unary = (+|−) unary | power
    private double parseUnary() throws MathError {
        String t = peek();
        if (t != null && t.equals("−")) {
            pos++;
            return -parseUnary();
        }
        if (t != null && t.equals("+")) {
            pos++;
            return parseUnary();
        }
        return parsePower();
    }

    // power = postfix [ ^ unary ]
    private double parsePower() throws MathError {
        double base = parsePostfix();
        if (peek() != null && peek().equals("^")) {
            pos++;
            double exponent = parseUnary();
            double result = Math.pow(base, exponent);
            if (Double.isNaN(result)) throw new MathError("無法計算");
            return result;
        }
        return base;
    }

    // postfix = primary { ! | % }
    private double parsePostfix() throws MathError {
        double value = parsePrimary();
        while (peek() != null && (peek().equals("!") || peek().equals("%"))) {
            String op = tokens.get(pos++);
            if (op.equals("!")) {
                value = factorial(value);
            } else {
                value = value / 100.0;
            }
        }
        return value;
    }

    private double parsePrimary() throws MathError {
        String t = peek();
        if (t == null) throw new MathError("格式錯誤");
        pos++;
        if (isNumber(t)) {
            return Double.parseDouble(t);
        }
        switch (t) {
            case "π":
                return Math.PI;
            case "e":
                return Math.E;
            case "Ans":
                return ans;
            case "(": {
                double value = parseExpression();
                if (peek() != null && peek().equals(")")) {
                    pos++;
                }
                return value;
            }
            default:
                break;
        }
        if (isFunction(t)) {
            double arg;
            if (peek() != null && peek().equals("(")) {
                pos++;
                arg = parseExpression();
                if (peek() != null && peek().equals(")")) {
                    pos++;
                }
            } else {
                arg = parsePostfix();
            }
            return apply(t, arg);
        }
        throw new MathError("格式錯誤");
    }

    private double apply(String function, double x) throws MathError {
        double result;
        switch (function) {
            case "sin":
                result = Math.sin(degrees ? Math.toRadians(x) : x);
                break;
            case "cos":
                result = Math.cos(degrees ? Math.toRadians(x) : x);
                break;
            case "tan":
                if (degrees && Math.abs(x % 180) == 90) throw new MathError("tan 沒有定義");
                result = Math.tan(degrees ? Math.toRadians(x) : x);
                break;
            case "sin⁻¹":
                if (x < -1 || x > 1) throw new MathError("超出範圍");
                result = Math.asin(x);
                if (degrees) result = Math.toDegrees(result);
                break;
            case "cos⁻¹":
                if (x < -1 || x > 1) throw new MathError("超出範圍");
                result = Math.acos(x);
                if (degrees) result = Math.toDegrees(result);
                break;
            case "tan⁻¹":
                result = Math.atan(x);
                if (degrees) result = Math.toDegrees(result);
                break;
            case "ln":
                if (x <= 0) throw new MathError("超出範圍");
                result = Math.log(x);
                break;
            case "log":
                if (x <= 0) throw new MathError("超出範圍");
                result = Math.log10(x);
                break;
            case "√":
                if (x < 0) throw new MathError("負數不能開平方");
                result = Math.sqrt(x);
                break;
            case "∛":
                result = Math.cbrt(x);
                break;
            case "abs":
                result = Math.abs(x);
                break;
            default:
                throw new MathError("格式錯誤");
        }
        return result;
    }

    private static double factorial(double x) throws MathError {
        if (x < 0 || x != Math.floor(x) || x > 170) {
            throw new MathError("階乘只能算 0～170 的整數");
        }
        double result = 1;
        for (int i = 2; i <= (int) x; i++) {
            result *= i;
        }
        return result;
    }
}
