package com.yangdai.calc.main.toolbox.functions.currency;

import static com.yangdai.calc.utils.Utils.closeKeyboard;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.icu.util.Calendar;
import android.icu.util.TimeZone;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.imageview.ShapeableImageView;
import com.yangdai.calc.R;
import com.yangdai.calc.main.toolbox.functions.BaseFunctionActivity;
import com.yangdai.calc.utils.TouchAnimation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * @author 30415
 */
public class CurrencyActivity extends BaseFunctionActivity {
    private Spinner fromCurrencySpinner;
    private Spinner toCurrencySpinner;
    private EditText amountEditText, resultEditText;
    private TextView textView, nameFrom, nameTo;
    // 目前是在哪一欄輸入：true = 上面（from）那欄，false = 下面（to）那欄。走勢圖也跟著這個方向
    private boolean activeIsFrom = true;
    // 程式自己改欄位文字時，不要觸發 TextWatcher
    private boolean updatingFields;
    private CurrencyViewModel currencyViewModel;
    private ShapeableImageView imageViewFrom, imageViewTo;
    private boolean first = true, showEnglishName;
    // 匯率走勢圖
    private CurrencyHistoryController history;
    // 卡片半透明黑底，文字白色
    private void darkStyle(View view) {
        if (view instanceof com.google.android.material.card.MaterialCardView card) {
            card.setCardBackgroundColor(0x80000000);
            card.setCardElevation(0f);
        }
        if (view instanceof TextView text && view.getId() != R.id.clean) {
            text.setTextColor(android.graphics.Color.WHITE);
            text.setHintTextColor(0xB3FFFFFF);
        }
        if (view instanceof android.view.ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                darkStyle(group.getChildAt(i));
            }
        }
    }

    private static final List<Currency> CURRENCIES = new ArrayList<>(Arrays.asList(
            new Currency(R.drawable.australia, "AUD", "澳幣", "Australian Dollar"),
            new Currency(R.drawable.bulgaria, "BGN", "保加利亞列弗", "Bulgarian Lev"),
            new Currency(R.drawable.brazil, "BRL", "巴西雷亞爾", "Brazilian Real"),
            new Currency(R.drawable.canada, "CAD", "加拿大幣", "Canadian Dollar"),
            new Currency(R.drawable.switzerland, "CHF", "瑞士法郎", "Swiss Franc"),
            new Currency(R.drawable.china, "CNY", "人民幣", "Chinese Yuan"),
            new Currency(R.drawable.czechia, "CZK", "捷克克朗", "Czech Koruna"),
            new Currency(R.drawable.denmark, "DKK", "丹麥克朗", "Danish Krone"),
            new Currency(R.drawable.eu, "EUR", "歐元", "Euro"),
            new Currency(R.drawable.uk, "GBP", "英鎊", "British Pound"),
            new Currency(R.drawable.hongkongchina, "HKD", "港幣", "Hong Kong Dollar"),
            new Currency(R.drawable.hungary, "HUF", "匈牙利福林", "Hungarian Forint"),
            new Currency(R.drawable.indonesia, "IDR", "印尼盾", "Indonesian Rupiah"),
            new Currency(R.drawable.israel, "ILS", "以色列新謝克爾", "Israeli Shekel"),
            new Currency(R.drawable.india, "INR", "印度盧比", "Indian Rupee"),
            new Currency(R.drawable.iceland, "ISK", "冰島克朗", "Icelandic Króna"),
            new Currency(R.drawable.japan, "JPY", "日圓", "Japanese Yen"),
            new Currency(R.drawable.south_korea, "KRW", "韓元", "South Korean Won"),
            new Currency(R.drawable.mexico, "MXN", "墨西哥披索", "Mexican Peso"),
            new Currency(R.drawable.malaysia, "MYR", "馬來西亞令吉", "Malaysian Ringgit"),
            new Currency(R.drawable.norway, "NOK", "挪威克朗", "Norwegian Krone"),
            new Currency(R.drawable.new_zealand, "NZD", "紐西蘭幣", "New Zealand Dollar"),
            new Currency(R.drawable.philippines, "PHP", "菲律賓披索", "Philippine Peso"),
            new Currency(R.drawable.poland, "PLN", "波蘭茲羅提", "Polish Zloty"),
            new Currency(R.drawable.romania, "RON", "羅馬尼亞列伊", "Romanian Leu"),
            new Currency(R.drawable.sweden, "SEK", "瑞典克朗", "Swedish Krona"),
            new Currency(R.drawable.singapore, "SGD", "新加坡幣", "Singapore Dollar"),
            new Currency(R.drawable.thailand, "THB", "泰銖", "Thai Baht"),
            new Currency(R.drawable.turkey, "TRY", "土耳其里拉", "Turkish Lira"),
            new Currency(R.drawable.taiwan, "TWD", "新臺幣", "New Taiwan Dollar"),
            new Currency(R.drawable.us, "USD", "美元", "United States Dollar"),
            new Currency(R.drawable.south_africa, "ZAR", "南非蘭特", "South African Rand")
    ));

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.currency_info, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.tip) {
            boolean showed = findViewById(R.id.list_view_currency).getVisibility() == View.VISIBLE;
            findViewById(R.id.list_view_currency).setVisibility(showed ? View.GONE : View.VISIBLE);
            if (showed) {
                item.setIcon(R.drawable.tips_off);
            } else {
                item.setIcon(R.drawable.tips_on);
            }
        }
        return super.onOptionsItemSelected(item);
    }

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getDelegate().setLocalNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
        super.onCreate(savedInstanceState);
        applyGlass(R.drawable.my_currency   , 0x26000000);

        initUi();
        initKeypad();
        darkStyle(findViewById(R.id.parent));

        // 获取当前应用语言
        Configuration config = getResources().getConfiguration();
        Locale currentLocale = config.getLocales().get(0);
        showEnglishName = !currentLocale.getLanguage().equals("zh");

        List<String> currenciesList = new ArrayList<>();
        currenciesList.add("N/A");
        // 下拉選單每一列顯示國旗、代碼和名稱
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                currenciesList) {
            @Override
            public View getDropDownView(int position, View convertView, @NonNull android.view.ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.currency_layout, parent, false);
                    int side = (int) (12 * getResources().getDisplayMetrics().density);
                    convertView.setPadding(side, 0, side, 0);
                }
                String symbol = getItem(position);
                ShapeableImageView flag = convertView.findViewById(R.id.flag);
                TextView code = convertView.findViewById(R.id.symbol);
                TextView name = convertView.findViewById(R.id.name);
                flag.setImageDrawable(null);
                code.setText(symbol);
                name.setText("");
                for (Currency currency : CURRENCIES) {
                    if (currency.symbol().equals(symbol)) {
                        flag.setImageResource(currency.id());
                        name.setText(showEnglishName ? currency.englishName() : currency.chineseName());
                        break;
                    }
                }
                return convertView;
            }
        };
        int dropWidth = (int) (320 * getResources().getDisplayMetrics().density);
        fromCurrencySpinner.setDropDownWidth(dropWidth);
        toCurrencySpinner.setDropDownWidth(dropWidth);
        fromCurrencySpinner.setAdapter(adapter);
        fromCurrencySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedCurrency = parent.getItemAtPosition(position).toString();
                CURRENCIES.forEach(currency -> {
                    if (selectedCurrency.equals(currency.symbol())) {
                        imageViewFrom.setImageResource(currency.id());
                        nameFrom.setText(showEnglishName ? currency.englishName() : currency.chineseName());
                    }
                });
                calculateCurrency();
                if (!first) {
                    SharedPreferences.Editor editor = defaultSp.edit();
                    editor.putInt("from", position);
                    editor.apply();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
        toCurrencySpinner.setAdapter(adapter);
        toCurrencySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedCurrency = parent.getItemAtPosition(position).toString();
                CURRENCIES.forEach(currency -> {
                    if (selectedCurrency.equals(currency.symbol())) {
                        imageViewTo.setImageResource(currency.id());
                        nameTo.setText(showEnglishName ? currency.englishName() : currency.chineseName());
                    }
                });
                calculateCurrency();
                if (!first) {
                    SharedPreferences.Editor editor = defaultSp.edit();
                    editor.putInt("to", position);
                    editor.apply();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });

        // Create the CurrencyViewModel
        currencyViewModel = new ViewModelProvider(this).get(CurrencyViewModel.class);
        history = new CurrencyHistoryController(this, currencyViewModel);
        currencyViewModel.getExchangeRates().observe(this, exchangeRates -> {
            if (exchangeRates != null && !exchangeRates.isEmpty()) {
                String[] currencies = exchangeRates.keySet().toArray(new String[0]);
                Arrays.sort(currencies);
                adapter.clear();
                adapter.addAll(currencies);
                adapter.notifyDataSetChanged();

                if (first) {
                    first = false;
                    int from = defaultSp.getInt("from", 0);
                    int to = defaultSp.getInt("to", 0);
                    fromCurrencySpinner.setSelection(from);
                    toCurrencySpinner.setSelection(to);
                    imageViewFrom.setImageResource(CURRENCIES.get(from).id());
                    imageViewTo.setImageResource(CURRENCIES.get(to).id());
                    nameFrom.setText(showEnglishName ? CURRENCIES.get(from).englishName() : CURRENCIES.get(from).chineseName());
                    nameTo.setText(showEnglishName ? CURRENCIES.get(to).englishName() : CURRENCIES.get(to).chineseName());
                }

                String date;
                // 创建一个Calendar对象，并设置时区为中欧时区
                Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("Europe/Central"));
                // 获取当前时间的小时数
                int currentHour = calendar.get(Calendar.HOUR_OF_DAY);

                if (currentHour >= 15) {
                    // 当前时间大于等于15:00，输出当天日期
                    int currentDay = calendar.get(Calendar.DAY_OF_MONTH);
                    int currentMonth = calendar.get(Calendar.MONTH) + 1; // 月份从0开始，需要加1
                    int currentYear = calendar.get(Calendar.YEAR);

                    date = currentYear + "-" + currentMonth + "-" + currentDay;
                } else {
                    // 当前时间小于15:00，输出前一天日期
                    calendar.add(Calendar.DAY_OF_MONTH, -1); // 将日期减一天

                    int previousDay = calendar.get(Calendar.DAY_OF_MONTH);
                    int previousMonth = calendar.get(Calendar.MONTH) + 1; // 月份从0开始，需要加1
                    int previousYear = calendar.get(Calendar.YEAR);

                    date = previousYear + "-" + previousMonth + "-" + previousDay;
                }
                textView.setText(getString(R.string.ecb) + "\n" + getString(R.string.updateDate) + " " + date
                        + "\nTWD: Rates By Exchange Rate API (exchangerate-api.com)");
            }
        });

        currencyViewModel.loadExchangeRates();

        ListView listView = findViewById(R.id.list_view_currency);
        CurrencyAdapter adapter1 = new CurrencyAdapter(this, CURRENCIES, showEnglishName);
        listView.setAdapter(adapter1);
    }

    @Override
    protected void setRootView() {
        setContentView(R.layout.activity_exchange);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initUi() {
        resultEditText = findViewById(R.id.result_text_view);
        fromCurrencySpinner = findViewById(R.id.from_currency_spinner);
        toCurrencySpinner = findViewById(R.id.to_currency_spinner);
        amountEditText = findViewById(R.id.amount_edit_text);
        textView = findViewById(R.id.textView2);
        imageViewFrom = findViewById(R.id.flag_from);
        imageViewTo = findViewById(R.id.flag_to);
        nameFrom = findViewById(R.id.name_from);
        nameTo = findViewById(R.id.name_to);
        ImageView imageView = findViewById(R.id.switchCurrency);
        TouchAnimation touchAnimation = new TouchAnimation(imageView);
        imageView.setOnTouchListener(touchAnimation);
        imageView.setOnClickListener(v -> swapCurrencies());
        // 兩個欄位都可以輸入：改哪一欄，就用哪一欄當基準，另一欄自動換算
        TextWatcher fieldWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (updatingFields) {
                    return;
                }
                activeIsFrom = editable == amountEditText.getText();
                calculateCurrency();
            }
        };
        amountEditText.addTextChangedListener(fieldWatcher);
        resultEditText.addTextChangedListener(fieldWatcher);

        // 點到某一欄（取得焦點）：這欄自動變成 1（只是暫時的預設值，整串選取，直接打字就會取代），
        // 另一欄換算出對應的值，走勢圖也切到這一欄的幣別
        View.OnFocusChangeListener focusListener = (v, hasFocus) -> {
            if (!hasFocus) {
                return;
            }
            EditText field = (EditText) v;
            activeIsFrom = field == amountEditText;
            setFieldText(field, "1");
            field.post(field::selectAll);
            calculateCurrency();
        };
        amountEditText.setOnFocusChangeListener(focusListener);
        resultEditText.setOnFocusChangeListener(focusListener);
        TextView.OnEditorActionListener doneListener = (textView, i, keyEvent) -> {
            if (i == EditorInfo.IME_ACTION_DONE) {
                closeKeyboard(this);
                textView.clearFocus();
                return true;
            }
            return false;
        };
        amountEditText.setOnEditorActionListener(doneListener);
        resultEditText.setOnEditorActionListener(doneListener);
    }

    // ===================== 數字鍵盤（跟單位換算同一種）=====================

    private static final int[] KEY_IDS = {R.id.seven, R.id.eight,
            R.id.nine, R.id.four, R.id.five, R.id.six, R.id.three, R.id.clean,
            R.id.two, R.id.one, R.id.zero, R.id.switchUnit, R.id.delete, R.id.dot};

    @SuppressLint("ClickableViewAccessibility")
    private void initKeypad() {
        // 用畫面上的鍵盤輸入，不再彈出系統鍵盤（長按貼上等功能仍可用）
        amountEditText.setShowSoftInputOnFocus(false);
        resultEditText.setShowSoftInputOnFocus(false);
        for (int id : KEY_IDS) {
            View key = findViewById(id);
            key.setHapticFeedbackEnabled(defaultSp.getBoolean("vib", false));
            key.setOnClickListener(this::onKeyClick);
            key.setOnTouchListener(new TouchAnimation(key));
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String key) {
        if ("vib".equals(key)) {
            for (int id : KEY_IDS) {
                findViewById(id).setHapticFeedbackEnabled(defaultSp.getBoolean("vib", false));
            }
        }
    }

    /** 兩個幣別對調（⇅ 鍵和卡片上的交換按鈕共用） */
    private void swapCurrencies() {
        int fromPosition = fromCurrencySpinner.getSelectedItemPosition();
        int toPosition = toCurrencySpinner.getSelectedItemPosition();
        fromCurrencySpinner.setSelection(toPosition);
        toCurrencySpinner.setSelection(fromPosition);
    }

    private void onKeyClick(View v) {
        int id = v.getId();
        if (id == R.id.switchUnit) {
            swapCurrencies();
            return;
        }
        if (id == R.id.clean) {
            setFieldText(amountEditText, "");
            setFieldText(resultEditText, "");
            calculateCurrency();
            return;
        }

        // 鍵盤的按鍵送給「正在輸入的那一欄」；兩欄都還沒點過時，先點上面那一欄
        EditText field = activeIsFrom ? amountEditText : resultEditText;
        if (!field.hasFocus()) {
            field.requestFocus();   // 取得焦點時這欄會自動變成 1
            field.selectAll();      // 馬上整串選取，接著輸入的數字會取代它
        }
        Editable text = field.getText();
        int a = Math.max(0, field.getSelectionStart());
        int b = Math.max(0, field.getSelectionEnd());
        int start = Math.min(a, b);
        int end = Math.max(a, b);

        if (id == R.id.delete) {
            if (start != end) {
                text.delete(start, end);
            } else if (start > 0) {
                text.delete(start - 1, start);
            }
            return;
        }

        String insert = ((TextView) v).getText().toString();
        if (id == R.id.dot) {
            String rest = text.subSequence(0, start).toString() + text.subSequence(end, text.length());
            if (rest.contains(".")) {
                return;
            }
            insert = rest.isEmpty() ? "0." : ".";
        }
        text.replace(start, end, insert);
        field.setSelection(Math.min(start + insert.length(), text.length()));
    }

    // 幣別代碼 → 符號
    private static String symbolOf(String code) {
        return switch (code) {
            case "AUD" -> "A$";
            case "BGN" -> "лв";
            case "BRL" -> "R$";
            case "CAD" -> "C$";
            case "CNY", "JPY" -> "¥";
            case "CZK" -> "Kč";
            case "DKK", "ISK", "NOK", "SEK" -> "kr";
            case "EUR" -> "€";
            case "GBP" -> "£";
            case "HKD" -> "HK$";
            case "HUF" -> "Ft";
            case "IDR" -> "Rp";
            case "ILS" -> "₪";
            case "INR" -> "₹";
            case "KRW" -> "₩";
            case "MXN" -> "Mex$";
            case "MYR" -> "RM";
            case "NZD" -> "NZ$";
            case "PHP" -> "₱";
            case "PLN" -> "zł";
            case "RON" -> "lei";
            case "SGD" -> "S$";
            case "THB" -> "฿";
            case "TRY" -> "₺";
            case "TWD" -> "NT$";
            case "USD" -> "$";
            case "ZAR" -> "R";
            default -> code;
        };
    }

    // 在兩個金額欄的後面各顯示自己的幣別符號
    private void updateAmountSymbol() {
        applySymbol(amountEditText, fromCurrencySpinner.getSelectedItem());
        applySymbol(resultEditText, toCurrencySpinner.getSelectedItem());
    }

    private void applySymbol(EditText field, Object selected) {
        if (selected == null || "N/A".equals(selected.toString())) {
            field.setCompoundDrawablesRelative(null, null, null, null);
            return;
        }
        SymbolDrawable drawable = new SymbolDrawable(" " + symbolOf(selected.toString()),
                field.getTextSize(), field.getCurrentTextColor());
        drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        field.setCompoundDrawablesRelative(null, null, drawable, null);
    }

    /** 程式改欄位文字：不觸發 TextWatcher */
    private void setFieldText(EditText field, String text) {
        updatingFields = true;
        try {
            field.setText(text);
        } finally {
            updatingFields = false;
        }
    }

    /** 換算結果轉成可以再編輯的純數字：數字越大小數位越少，去掉尾巴的 0，不加千分位 */
    private static String plainNumber(double value, int maxLength) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "";
        }
        double abs = Math.abs(value);
        int scale = abs >= 100 ? 2 : abs >= 1 ? 4 : 6;
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros();
        String text = rounded.signum() == 0 ? "0" : rounded.toPlainString();
        if (text.length() > maxLength) {
            // 數字太長，欄位放不下：改用科學記號
            text = String.format(Locale.US, "%.6E", value);
        }
        return text;
    }

    private static class SymbolDrawable extends android.graphics.drawable.Drawable {
        private final String text;
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        SymbolDrawable(String text, float size, int color) {
            this.text = text;
            paint.setTextSize(size);
            paint.setColor(color);
        }

        @Override
        public int getIntrinsicWidth() {
            return (int) Math.ceil(paint.measureText(text));
        }

        @Override
        public int getIntrinsicHeight() {
            return (int) Math.ceil(paint.getTextSize() * 1.3f);
        }

        @Override
        public void draw(@NonNull android.graphics.Canvas canvas) {
            float y = getBounds().centerY() - (paint.ascent() + paint.descent()) / 2f;
            canvas.drawText(text, getBounds().left, y, paint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(@androidx.annotation.Nullable android.graphics.ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    public void calculateCurrency() {
        updateAmountSymbol();
        Object fromItem = fromCurrencySpinner.getSelectedItem();
        Object toItem = toCurrencySpinner.getSelectedItem();
        if (history != null) {
            // 走勢圖看的是「正在輸入的那一欄」的幣別：1 單位這個幣別 = 多少另一個幣別
            String fromCode = fromItem == null ? null : fromItem.toString();
            String toCode = toItem == null ? null : toItem.toString();
            if (activeIsFrom) {
                history.setPair(fromCode, toCode);
            } else {
                history.setPair(toCode, fromCode);
            }
        }
        HashMap<String, Double> exchangeRates = currencyViewModel.getExchangeRates().getValue();
        if (exchangeRates == null || exchangeRates.isEmpty() || fromItem == null || toItem == null) {
            // 检查问题
            return;
        }

        // 基準欄（使用者正在輸入的）→ 換算出另一欄
        EditText source = activeIsFrom ? amountEditText : resultEditText;
        EditText target = activeIsFrom ? resultEditText : amountEditText;
        String sourceCode = activeIsFrom ? fromItem.toString() : toItem.toString();
        String targetCode = activeIsFrom ? toItem.toString() : fromItem.toString();

        String amountStr = source.getText().toString();
        if (amountStr.isEmpty() || "N/A".equals(amountStr)) {
            setFieldText(target, "");
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            Double sourceRate = exchangeRates.get(sourceCode);
            Double targetRate = exchangeRates.get(targetCode);
            if (sourceRate != null && targetRate != null) {
                double result = (amount / sourceRate) * targetRate;
                setFieldText(target, plainNumber(result, 24));
            }
        } catch (Exception e) {
            setFieldText(target, "");
        }
    }
}