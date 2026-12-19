package com.yangdai.calc.main.toolbox.functions.currency;

import android.util.Log;
import android.util.Xml;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Iterator;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author 30415
 */
public class CurrencyViewModel extends ViewModel {

    private MutableLiveData<HashMap<String, Double>> exchangeRates;
    private static final String ECB_API_URL = "https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml";
    // 歐洲央行沒有新台幣，另外從 ExchangeRate-API 取得
    private static final String TWD_API_URL = "https://open.er-api.com/v6/latest/EUR";
    private ExecutorService executorService;

    public LiveData<HashMap<String, Double>> getExchangeRates() {
        if (exchangeRates == null) {
            exchangeRates = new MutableLiveData<>();
            loadExchangeRates();
        }
        return exchangeRates;
    }

    public void loadExchangeRates() {
        if (executorService == null) {
            executorService = Executors.newSingleThreadExecutor();
        }

        executorService.execute(() -> {
            try {
                URL url = new URL(ECB_API_URL);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setDoInput(true);

                InputStream inputStream = connection.getInputStream();

                XmlPullParser parser = Xml.newPullParser();
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
                parser.setInput(inputStream, null);

                HashMap<String, Double> exchangeRatesMap = parseXml(parser);

                inputStream.close();
                connection.disconnect();

                addTwd(exchangeRatesMap);

                exchangeRates.postValue(exchangeRatesMap);
            } catch (Exception e) {
                Log.e("CurrencyViewModel", "Error loading exchange rates", e);
                exchangeRates.postValue(null);
            }
        });
    }

    /** 加入新台幣；抓取失敗時不影響其他幣別 */
    private void addTwd(HashMap<String, Double> rates) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(TWD_API_URL).openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int length;
                while ((length = in.read(buffer)) != -1) {
                    out.write(buffer, 0, length);
                }
                JSONObject json = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
                rates.put("TWD", json.getJSONObject("rates").getDouble("TWD"));
            } finally {
                connection.disconnect();
            }
        } catch (Exception e) {
            Log.e("CurrencyViewModel", "Error loading TWD rate", e);
        }
    }

    private HashMap<String, Double> parseXml(XmlPullParser parser) throws IOException, XmlPullParserException {
        HashMap<String, Double> exchangeRates = new HashMap<>();
        int eventType = parser.getEventType();
        String currency = "";
        double rate = 0.0;

        while (eventType != XmlPullParser.END_DOCUMENT) {
            String tagName = parser.getName();
            switch (eventType) {
                case XmlPullParser.START_TAG -> {
                    if ("Cube".equals(tagName) && parser.getAttributeCount() == 2) {
                        currency = parser.getAttributeValue(null, "currency");
                        String rateString = parser.getAttributeValue(null, "rate");
                        rate = Double.parseDouble(rateString);
                    }
                }
                case XmlPullParser.END_TAG -> {
                    if ("Cube".equals(tagName) && !currency.isEmpty()) {
                        exchangeRates.put(currency, rate);
                        currency = "";
                    }
                }
                default -> {
                }
            }
            eventType = parser.next();
        }
        exchangeRates.put("EUR", 1.0);
        return exchangeRates;
    }

    // ===================== 歷史匯率（走勢圖用） =====================

    // Frankfurter：免費、不用 API key；v2 含新台幣，v1 只有歐洲央行的貨幣（備援用）
    private static final String FRANKFURTER_V2 = "https://api.frankfurter.dev/v2/rates";
    private static final String FRANKFURTER_V1 = "https://api.frankfurter.dev/v1/";
    private static final long HISTORY_CACHE_MS = 30 * 60 * 1000L;

    private final MutableLiveData<RateHistory> history = new MutableLiveData<>();
    private final AtomicInteger latestHistoryRequest = new AtomicInteger();
    private final HashMap<String, Object[]> historyCache = new HashMap<>();
    private ExecutorService historyExecutor;

    public LiveData<RateHistory> getHistory() {
        return history;
    }

    /**
     * 載入 from → to 最近 days 天的歷史匯率，結果從 {@link #getHistory()} 出來。
     * 連續多次呼叫時，只有最後一次會真的送出請求；30 分鐘內重複的組合直接用快取。
     */
    public void loadHistory(String from, String to, int days) {
        final int requestId = latestHistoryRequest.incrementAndGet();
        if (historyExecutor == null) {
            historyExecutor = Executors.newSingleThreadExecutor();
        }
        historyExecutor.execute(() -> {
            if (requestId != latestHistoryRequest.get()) {
                // 排隊的時候使用者已經換了組合，這個請求不用做了
                return;
            }
            String key = from + "|" + to + "|" + days;
            synchronized (historyCache) {
                Object[] hit = historyCache.get(key);
                if (hit != null && System.currentTimeMillis() - (Long) hit[1] < HISTORY_CACHE_MS) {
                    history.postValue((RateHistory) hit[0]);
                    return;
                }
                // 反方向（例如剛看過 TWD→CNY，現在要 CNY→TWD）：直接把每天的匯率取倒數，不用再下載
                Object[] reverse = historyCache.get(to + "|" + from + "|" + days);
                if (reverse != null && System.currentTimeMillis() - (Long) reverse[1] < HISTORY_CACHE_MS) {
                    RateHistory source = (RateHistory) reverse[0];
                    double[] inverted = new double[source.rates().length];
                    for (int i = 0; i < inverted.length; i++) {
                        inverted[i] = 1.0 / source.rates()[i];
                    }
                    RateHistory flipped = new RateHistory(from, to, days, source.dates(), inverted, false);
                    historyCache.put(key, new Object[]{flipped, (Long) reverse[1]});
                    history.postValue(flipped);
                    return;
                }
            }
            RateHistory result = fetchHistory(from, to, days);
            if (!result.failed() && result.dates().length >= 2) {
                synchronized (historyCache) {
                    historyCache.put(key, new Object[]{result, System.currentTimeMillis()});
                }
            }
            history.postValue(result);
        });
    }

    private RateHistory fetchHistory(String from, String to, int days) {
        if (!from.matches("[A-Z]{3}") || !to.matches("[A-Z]{3}")) {
            return new RateHistory(from, to, days, new String[0], new double[0], false);
        }
        LocalDate start = LocalDate.now().minusDays(days);
        boolean reachedServer = false;

        // 1) v2：回傳 [{date, base, quote, rate}, ...]；五年的資料改成每週一筆，點數比較少
        try {
            String url = FRANKFURTER_V2 + "?base=" + from + "&quotes=" + to + "&from=" + start
                    + (days > 400 ? "&group=week" : "");
            JSONArray array = new JSONArray(httpGet(url));
            reachedServer = true;
            TreeMap<String, Double> sorted = new TreeMap<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                if (to.equals(item.optString("quote")) && item.has("rate") && item.has("date")) {
                    sorted.put(item.getString("date"), item.getDouble("rate"));
                }
            }
            if (sorted.size() >= 2) {
                return toHistory(from, to, days, sorted);
            }
        } catch (HttpStatusException e) {
            // 404 / 422：伺服器有回應，只是這組貨幣查不到
            reachedServer = e.code == 404 || e.code == 422;
            Log.e("CurrencyViewModel", "History v2 HTTP " + e.code, e);
        } catch (Exception e) {
            Log.e("CurrencyViewModel", "Error loading history (v2)", e);
        }

        // 2) v1 備援：只有歐洲央行的貨幣（沒有新台幣）
        if (!"TWD".equals(from) && !"TWD".equals(to)) {
            try {
                String url = FRANKFURTER_V1 + start + "..?base=" + from + "&symbols=" + to;
                JSONObject rates = new JSONObject(httpGet(url)).getJSONObject("rates");
                reachedServer = true;
                TreeMap<String, Double> sorted = new TreeMap<>();
                Iterator<String> dates = rates.keys();
                while (dates.hasNext()) {
                    String date = dates.next();
                    JSONObject day = rates.getJSONObject(date);
                    if (day.has(to)) {
                        sorted.put(date, day.getDouble(to));
                    }
                }
                if (sorted.size() >= 2) {
                    return toHistory(from, to, days, sorted);
                }
            } catch (Exception e) {
                Log.e("CurrencyViewModel", "Error loading history (v1)", e);
            }
        }
        return new RateHistory(from, to, days, new String[0], new double[0], !reachedServer);
    }

    private static RateHistory toHistory(String from, String to, int days, TreeMap<String, Double> sorted) {
        String[] dates = new String[sorted.size()];
        double[] rates = new double[sorted.size()];
        int i = 0;
        for (java.util.Map.Entry<String, Double> entry : sorted.entrySet()) {
            dates[i] = entry.getKey();
            rates[i] = entry.getValue();
            i++;
        }
        return new RateHistory(from, to, days, dates, rates, false);
    }

    private static String httpGet(String urlString) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlString).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new HttpStatusException(code);
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int length;
                while ((length = in.read(buffer)) != -1) {
                    out.write(buffer, 0, length);
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static class HttpStatusException extends IOException {
        final int code;

        HttpStatusException(int code) {
            super("HTTP " + code);
            this.code = code;
        }
    }
}
