package com.yangdai.calc.main.toolbox.functions.currency;

/**
 * 一段歷史匯率：dates[i] 這天，1 單位 from = rates[i] 單位 to。
 * failed = true 表示連不上伺服器（可以重試）；dates 是空的但 failed = false 表示這組貨幣沒有資料。
 */
public record RateHistory(String from, String to, int days, String[] dates, double[] rates, boolean failed) {

    public String key() {
        return from + "|" + to + "|" + days;
    }
}
