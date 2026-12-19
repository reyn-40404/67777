package com.yangdai.calc.main.toolbox.functions.currency;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.android.material.chip.ChipGroup;
import com.yangdai.calc.R;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 貨幣匯率頁的「匯率走勢」卡片：範圍選擇、折線圖、最高／最低／漲跌。
 * 資料由 {@link CurrencyViewModel#loadHistory} 取得；CurrencyActivity 只要在幣別變動時呼叫 {@link #setPair}。
 */
public class CurrencyHistoryController {

    private static final int[] DAYS = {30, 90, 180, 365, 1825};
    private static final int[] CHIP_IDS = {R.id.ch_range_1m, R.id.ch_range_3m, R.id.ch_range_6m,
            R.id.ch_range_1y, R.id.ch_range_5y};
    private static final String PREF_RANGE = "currency_history_range";
    private static final int LINE_COLOR = 0xFF39C5BB;
    private static final int TEXT_COLOR = 0xCCFFFFFF;
    private static final long DEBOUNCE_MS = 200;

    private final CurrencyViewModel viewModel;
    private final SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AppCompatActivity activity;

    private final LineChart chart;
    private final ProgressBar progress;
    private final TextView message, pairView, selectedView, statsView;

    private final Runnable refreshRunnable = this::refresh;

    private String from, to;
    private int rangeIndex = 1;
    private String requestedKey = "";
    private boolean canRetry;
    private RateHistory shown;
    private String[] axisLabels = new String[0];

    public CurrencyHistoryController(AppCompatActivity activity, CurrencyViewModel viewModel) {
        this.activity = activity;
        this.viewModel = viewModel;
        this.prefs = PreferenceManager.getDefaultSharedPreferences(activity);

        chart = activity.findViewById(R.id.history_chart);
        progress = activity.findViewById(R.id.history_progress);
        message = activity.findViewById(R.id.history_message);
        pairView = activity.findViewById(R.id.history_pair);
        selectedView = activity.findViewById(R.id.history_selected);
        statsView = activity.findViewById(R.id.history_stats);
        ChipGroup chipGroup = activity.findViewById(R.id.history_range_group);

        rangeIndex = Math.max(0, Math.min(DAYS.length - 1, prefs.getInt(PREF_RANGE, 1)));
        chipGroup.check(CHIP_IDS[rangeIndex]);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            for (int i = 0; i < CHIP_IDS.length; i++) {
                if (CHIP_IDS[i] == checkedIds.get(0)) {
                    rangeIndex = i;
                    prefs.edit().putInt(PREF_RANGE, i).apply();
                    refresh();
                    return;
                }
            }
        });

        message.setOnClickListener(v -> {
            if (canRetry) {
                refresh();
            }
        });

        configureChart();
        viewModel.getHistory().observe(activity, this::onHistory);
        activity.getLifecycle().addObserver((androidx.lifecycle.LifecycleEventObserver) (source, event) -> {
            if (event == Lifecycle.Event.ON_DESTROY) {
                handler.removeCallbacksAndMessages(null);
            }
        });
    }

    /** 幣別有變時呼叫；同一組重複呼叫不會重新載入，連續變動只會送出最後一次 */
    public void setPair(String newFrom, String newTo) {
        if (java.util.Objects.equals(newFrom, from) && java.util.Objects.equals(newTo, to)) {
            return;
        }
        from = newFrom;
        to = newTo;
        handler.removeCallbacks(refreshRunnable);
        handler.postDelayed(refreshRunnable, DEBOUNCE_MS);
    }

    private void refresh() {
        handler.removeCallbacks(refreshRunnable);
        if (from == null || to == null || "N/A".equals(from) || "N/A".equals(to) || from.equals(to)) {
            pairView.setText("");
            showMessage(R.string.ch_pick, false);
            return;
        }
        pairView.setText(from + " → " + to);
        int days = DAYS[rangeIndex];
        requestedKey = from + "|" + to + "|" + days;
        showLoading();
        viewModel.loadHistory(from, to, days);
    }

    private void onHistory(RateHistory result) {
        // 結果可能是上一組幣別／範圍的，不是現在要看的就略過
        if (result == null || !result.key().equals(requestedKey)) {
            return;
        }
        if (result.failed()) {
            showMessage(R.string.ch_error, true);
        } else if (result.dates().length < 2) {
            showMessage(R.string.ch_empty, false);
        } else {
            showChart(result);
        }
    }

    private void showLoading() {
        canRetry = false;
        message.setVisibility(View.GONE);
        chart.setVisibility(View.INVISIBLE);
        progress.setVisibility(View.VISIBLE);
        selectedView.setText("");
        statsView.setText("");
    }

    private void showMessage(@StringRes int resId, boolean retry) {
        canRetry = retry;
        shown = null;
        chart.setVisibility(View.INVISIBLE);
        progress.setVisibility(View.GONE);
        message.setText(resId);
        message.setVisibility(View.VISIBLE);
        selectedView.setText("");
        statsView.setText("");
    }

    private void showChart(RateHistory result) {
        shown = result;
        canRetry = false;
        int n = result.dates().length;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(result.days() <= 180 ? "MM/dd" : "yyyy/MM");
        axisLabels = new String[n];
        List<Entry> entries = new ArrayList<>(n);
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double rate = result.rates()[i];
            entries.add(new Entry(i, (float) rate));
            min = Math.min(min, rate);
            max = Math.max(max, rate);
            try {
                axisLabels[i] = LocalDate.parse(result.dates()[i]).format(formatter);
            } catch (Exception e) {
                axisLabels[i] = result.dates()[i];
            }
        }

        LineDataSet set = new LineDataSet(entries, "");
        set.setColor(LINE_COLOR);
        set.setLineWidth(2f);
        set.setDrawCircles(false);
        set.setDrawValues(false);
        set.setDrawFilled(true);
        set.setFillColor(LINE_COLOR);
        set.setFillAlpha(50);
        set.setHighLightColor(Color.WHITE);
        set.setDrawHorizontalHighlightIndicator(false);

        chart.highlightValues(null);
        chart.setData(new LineData(set));
        chart.setVisibility(View.VISIBLE);
        chart.invalidate();
        progress.setVisibility(View.GONE);
        message.setVisibility(View.GONE);

        double first = result.rates()[0];
        double last = result.rates()[n - 1];
        String change = String.format(Locale.getDefault(), "%+.2f%%", (last - first) / first * 100);
        statsView.setText(activity.getString(R.string.ch_stats, formatRate(max), formatRate(min), change));
        showPoint(n - 1);
    }

    /** 上方那行：被點到（或最新）那一天的匯率 */
    private void showPoint(int index) {
        if (shown == null || index < 0 || index >= shown.dates().length) {
            return;
        }
        selectedView.setText(activity.getString(R.string.ch_point, shown.dates()[index], shown.from(),
                formatRate(shown.rates()[index]), shown.to()));
    }

    private void configureChart() {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setNoDataText("");
        chart.setBackgroundColor(Color.TRANSPARENT);
        // 圖表放在可上下捲動的頁面裡：關掉拖曳與縮放，手指在圖上左右滑動只用來查看每一天的數值
        chart.setDragEnabled(false);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDoubleTapToZoomEnabled(false);
        chart.setHighlightPerDragEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.getAxisRight().setEnabled(false);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(TEXT_COLOR);
        x.setAxisLineColor(0x55FFFFFF);
        x.setDrawGridLines(false);
        x.setLabelCount(4, false);
        x.setAvoidFirstLastClipping(true);
        x.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int i = Math.round(value);
                if (i < 0 || i >= axisLabels.length) {
                    return "";
                }
                return axisLabels[i];
            }
        });

        YAxis y = chart.getAxisLeft();
        y.setTextColor(TEXT_COLOR);
        y.setGridColor(0x22FFFFFF);
        y.setAxisLineColor(Color.TRANSPARENT);
        y.setLabelCount(5, false);

        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                showPoint(Math.round(e.getX()));
            }

            @Override
            public void onNothingSelected() {
                if (shown != null) {
                    showPoint(shown.dates().length - 1);
                }
            }
        });
    }

    /** 匯率數值越大，小數位越少 */
    static String formatRate(double value) {
        String pattern = value >= 100 ? "%.2f" : value >= 1 ? "%.4f" : "%.6f";
        return String.format(Locale.getDefault(), pattern, value);
    }
}
