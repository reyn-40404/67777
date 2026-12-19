package com.yangdai.calc.main.toolbox.functions.shopping;

import static com.yangdai.calc.utils.Utils.closeKeyboard;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.yangdai.calc.R;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** 小費分攤：帳單 + 小費比例，再平分給 N 個人 */
public class TipFragment extends Fragment implements TextWatcher {

    private static final String STATE_PEOPLE = "people";
    private static final int[] RATES = {10, 15, 18, 20};
    private static final int[] CHIP_IDS = {R.id.chip10, R.id.chip15, R.id.chip18, R.id.chip20};
    private static final int MAX_PEOPLE = 99;

    private TextInputEditText etBill, etRate;
    private TextView tvPeople, tvPerPerson, tvTip, tvTotal, tvTipPerPerson, tvEffective, tvNote;
    private CheckBox cbRoundUp;
    private ChipGroup chipGroup;
    private View resultBlock;

    private int people = 2;

    public TipFragment() {
    }

    public static TipFragment newInstance() {
        return new TipFragment();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            people = Math.max(1, Math.min(MAX_PEOPLE, savedInstanceState.getInt(STATE_PEOPLE, 2)));
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PEOPLE, people);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tip, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        etBill = view.findViewById(R.id.etBill);
        etRate = view.findViewById(R.id.etRate);
        tvPeople = view.findViewById(R.id.tvPeople);
        tvPerPerson = view.findViewById(R.id.tvPerPerson);
        tvTip = view.findViewById(R.id.tvTip);
        tvTotal = view.findViewById(R.id.tvTotal);
        tvTipPerPerson = view.findViewById(R.id.tvTipPerPerson);
        tvEffective = view.findViewById(R.id.tvEffective);
        tvNote = view.findViewById(R.id.tvNote);
        cbRoundUp = view.findViewById(R.id.cbRoundUp);
        chipGroup = view.findViewById(R.id.chipGroupTip);
        resultBlock = view.findViewById(R.id.resultBlock);

        // 預設 15%（如果之前輸入過，系統稍後會把使用者的內容還原回來）
        etRate.setText(String.valueOf(RATES[1]));
        tvPeople.setText(String.valueOf(people));

        for (int i = 0; i < CHIP_IDS.length; i++) {
            final int rate = RATES[i];
            view.findViewById(CHIP_IDS[i]).setOnClickListener(v -> {
                etRate.setText(String.valueOf(rate));
                etRate.setSelection(etRate.length());
            });
        }

        etBill.addTextChangedListener(this);
        etRate.addTextChangedListener(this);
        etRate.setOnEditorActionListener((textView, actionId, keyEvent) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                closeKeyboard(requireActivity());
                etRate.clearFocus();
                return true;
            }
            return false;
        });

        view.findViewById(R.id.btnMinus).setOnClickListener(v -> {
            if (people > 1) {
                people--;
                tvPeople.setText(String.valueOf(people));
                calculate();
            }
        });
        view.findViewById(R.id.btnPlus).setOnClickListener(v -> {
            if (people < MAX_PEOPLE) {
                people++;
                tvPeople.setText(String.valueOf(people));
                calculate();
            }
        });
        cbRoundUp.setOnCheckedChangeListener((button, checked) -> calculate());

        syncChips();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // 輸入框、核取方塊的內容還原後，再同步一次畫面
        syncChips();
        calculate();
    }

    /** 比例框的數字剛好等於某個快捷選項時，把那個選項標成選取 */
    private void syncChips() {
        if (chipGroup == null || etRate == null) {
            return;
        }
        double current = -1;
        try {
            current = Double.parseDouble(String.valueOf(etRate.getText()).trim());
        } catch (NumberFormatException ignored) {
            // 空白或還沒輸入完整，全部取消選取
        }
        for (int i = 0; i < CHIP_IDS.length; i++) {
            Chip chip = chipGroup.findViewById(CHIP_IDS[i]);
            if (chip != null) {
                chip.setChecked(Math.abs(current - RATES[i]) < 1e-9);
            }
        }
    }

    private void calculate() {
        if (etBill == null || resultBlock == null) {
            return;
        }
        BigDecimal bill;
        try {
            bill = new BigDecimal(String.valueOf(etBill.getText()).trim());
        } catch (NumberFormatException e) {
            // 還沒輸入或輸入到一半（例如只有小數點），先隱藏結果
            resultBlock.setVisibility(View.GONE);
            return;
        }
        if (bill.signum() <= 0) {
            resultBlock.setVisibility(View.GONE);
            return;
        }

        BigDecimal rate;
        try {
            rate = new BigDecimal(String.valueOf(etRate.getText()).trim());
        } catch (NumberFormatException e) {
            rate = BigDecimal.ZERO;
        }

        BigDecimal count = BigDecimal.valueOf(people);
        BigDecimal hundred = BigDecimal.valueOf(100);
        boolean roundUp = cbRoundUp.isChecked();

        BigDecimal tip = bill.multiply(rate).divide(hundred, 2, RoundingMode.HALF_UP);
        BigDecimal total = bill.add(tip);
        BigDecimal perPerson;
        if (roundUp) {
            // 每人付整數（進位），總額跟著變，多出來的部分算進小費
            perPerson = total.divide(count, 0, RoundingMode.CEILING);
            total = perPerson.multiply(count);
            tip = total.subtract(bill);
        } else {
            perPerson = total.divide(count, 2, RoundingMode.HALF_UP);
        }
        BigDecimal tipPerPerson = tip.divide(count, 2, RoundingMode.HALF_UP);

        tvPerPerson.setText(getString(R.string.tip_result_per_person, money(perPerson)));
        tvTip.setText(getString(R.string.tip_result_tip, money(tip)));
        tvTotal.setText(getString(R.string.tip_result_total, money(total)));
        tvTipPerPerson.setText(getString(R.string.tip_result_tip_per_person, money(tipPerPerson)));

        if (roundUp) {
            BigDecimal effective = tip.multiply(hundred).divide(bill, 2, RoundingMode.HALF_UP);
            tvEffective.setText(getString(R.string.tip_result_effective, money(effective)));
            tvEffective.setVisibility(View.VISIBLE);
        } else {
            tvEffective.setVisibility(View.GONE);
        }

        // 四捨五入到分之後，每人金額 × 人數 可能跟總額差一點點，如實告訴使用者
        BigDecimal diff = total.subtract(perPerson.multiply(count));
        if (!roundUp && diff.signum() != 0) {
            tvNote.setText(getString(R.string.tip_rounding_note, money(diff.abs())));
            tvNote.setVisibility(View.VISIBLE);
        } else {
            tvNote.setVisibility(View.GONE);
        }

        resultBlock.setVisibility(View.VISIBLE);
    }

    private static String money(BigDecimal value) {
        return String.format(Locale.getDefault(), "%,.2f", value);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (etBill != null) {
            etBill.removeTextChangedListener(this);
        }
        if (etRate != null) {
            etRate.removeTextChangedListener(this);
        }
        etBill = null;
        etRate = null;
        tvPeople = null;
        tvPerPerson = null;
        tvTip = null;
        tvTotal = null;
        tvTipPerPerson = null;
        tvEffective = null;
        tvNote = null;
        cbRoundUp = null;
        chipGroup = null;
        resultBlock = null;
    }

    @Override
    public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

    }

    @Override
    public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

    }

    @Override
    public void afterTextChanged(Editable editable) {
        if (etRate != null && editable == etRate.getText()) {
            syncChips();
        }
        calculate();
    }
}
