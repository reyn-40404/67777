package com.yangdai.calc.main.toolbox.functions.converter;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.yangdai.calc.R;
import com.yangdai.calc.main.toolbox.functions.BaseFunctionActivity;
import com.yangdai.calc.utils.TouchAnimation;

import java.util.Objects;

/**
 * 單位換算：跟方程式頁面（EquationActivity）一樣，用 ViewPager2 + TabLayout 換頁，
 * 每個單位類別是一個 UnitFragment（上方輸入／結果卡片），手指拖動時卡片會跟著手移動；
 * 下方的數字鍵盤固定在這個 Activity，不會跟著換頁，按鍵轉給目前這一頁處理；
 * 在鍵盤上橫向滑動時，也會帶動上方的卡片換頁（見 dispatchTouchEvent）。
 *
 * @author 30415
 */
public class UnitActivity extends BaseFunctionActivity {

    private static final int[] KEY_IDS = {R.id.seven, R.id.eight,
            R.id.nine, R.id.four, R.id.five, R.id.six, R.id.three, R.id.clean,
            R.id.two, R.id.one, R.id.zero, R.id.switchUnit, R.id.delete, R.id.dot};

    /** 目前停留的那一頁，鍵盤按鍵就送給它 */
    private UnitFragment currentPage;

    private ViewPager2 pager;
    private View keypad;

    // 在鍵盤上橫向拖動 → 帶動 ViewPager2 的狀態
    private boolean keypadTouch;
    private boolean pagerDragging;
    private float downX, downY, lastX;

    void setCurrentPage(UnitFragment page) {
        currentPage = page;
    }

    void clearCurrentPage(UnitFragment page) {
        if (currentPage == page) {
            currentPage = null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        initView();
        initKeypad();
    }
    @Override
    protected int glassImage() {
        return R.drawable.my_converter;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initKeypad() {
        for (int id : KEY_IDS) {
            View key = findViewById(id);
            key.setHapticFeedbackEnabled(defaultSp.getBoolean("vib", false));
            key.setOnClickListener(v -> {
                if (currentPage != null) {
                    currentPage.handleKey(v);
                }
            });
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

    @Override
    protected boolean useGlass() {
        return true;
    }

    @Override
    protected void setRootView() {
        setContentView(R.layout.activity_unit);
    }

    private void initView() {
        ViewPager2 mViewPager = findViewById(R.id.view_pager_main);
        pager = mViewPager;
        keypad = findViewById(R.id.unit_keypad);
        TabLayout mTabLayout = findViewById(R.id.tab_view);

        final String[] tabs = {getString(R.string.length), getString(R.string.area), getString(R.string.volume), getString(R.string.mass), getString(R.string.tempe),
                getString(R.string.storage), getString(R.string.pressure), getString(R.string.heat), getString(R.string.speed), getString(R.string.time), getString(R.string.angle), getString(R.string.powerUnit)};

        final int[] icons = {R.drawable.length_icon, R.drawable.area_icon, R.drawable.volume_icon, R.drawable.mass_icon, R.drawable.tempe_icon,
                R.drawable.data_icon, R.drawable.pressure_icon, R.drawable.heat_icon, R.drawable.speed_icon, R.drawable.time_icon, R.drawable.angle_icon, R.drawable.power_icon};

        mViewPager.setAdapter(new FragmentStateAdapter(getSupportFragmentManager(), getLifecycle()) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                // flag 從 1 開始：1 = 長度 … 12 = 功率
                return UnitFragment.newInstance(position + 1);
            }

            @Override
            public int getItemCount() {
                return tabs.length;
            }
        });

        glassTabLayout(mTabLayout);

        new TabLayoutMediator(mTabLayout, mViewPager,
                (tab, position) -> {
                    tab.setText(tabs[position]);
                    tab.setIcon(icons[position]);
                    glassTab(tab, 0);
                }).attach();

        // 加完之後再縮，每個分頁只留文字和圖示的寬度
        for (int i = 0; i < tabs.length; i++) {
            Objects.requireNonNull(mTabLayout.getTabAt(i)).view.setMinimumWidth(0);
        }

        // 回到上次停留的分頁
        int tabNum = defaultSp.getInt("selectedTab", 0);
        mViewPager.setCurrentItem(tabNum >= 0 && tabNum < tabs.length ? tabNum : 0, false);

        mViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                defaultSp.edit().putInt("selectedTab", position).apply();
            }
        });
    }

    /**
     * 手指從數字鍵盤開始橫向拖動時，把拖動交給 ViewPager2（fake drag），
     * 這樣在鍵盤上滑也能讓上方卡片跟著手指換頁；一般點按、縱向動作不受影響。
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (pager == null || keypad == null) {
            return super.dispatchTouchEvent(ev);
        }
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                Rect bounds = new Rect();
                keypadTouch = keypad.getGlobalVisibleRect(bounds)
                        && bounds.contains((int) ev.getRawX(), (int) ev.getRawY());
                pagerDragging = false;
                downX = lastX = ev.getRawX();
                downY = ev.getRawY();
            }
            case MotionEvent.ACTION_MOVE -> {
                if (pagerDragging) {
                    pager.fakeDragBy(ev.getRawX() - lastX);
                    lastX = ev.getRawX();
                    return true;
                }
                if (keypadTouch) {
                    float dx = ev.getRawX() - downX;
                    float dy = ev.getRawY() - downY;
                    int slop = ViewConfiguration.get(this).getScaledTouchSlop();
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                        if (pager.beginFakeDrag()) {
                            // 取消正在按的那顆鍵，避免放開時又觸發點擊
                            MotionEvent cancel = MotionEvent.obtain(ev);
                            cancel.setAction(MotionEvent.ACTION_CANCEL);
                            super.dispatchTouchEvent(cancel);
                            cancel.recycle();
                            pagerDragging = true;
                            lastX = ev.getRawX();
                            return true;
                        }
                        // ViewPager2 正在被拖或在動畫，這次手勢不接手
                        keypadTouch = false;
                    }
                }
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                keypadTouch = false;
                if (pagerDragging) {
                    pagerDragging = false;
                    pager.endFakeDrag();
                    return true;
                }
            }
            default -> {
            }
        }
        return super.dispatchTouchEvent(ev);
    }
}
