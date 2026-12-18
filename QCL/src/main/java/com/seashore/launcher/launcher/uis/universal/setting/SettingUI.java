package com.seashore.launcher.launcher.uis.universal.setting;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import com.seashore.launcher.launcher.MainActivity;
import com.seashore.launcher.launcher.uis.tools.BaseUI;
import com.seashore.launcher.utils.animation.CustomAnimationUtils;

import com.seashore.launcher.R;
/* loaded from: classes2.dex */
public class SettingUI extends BaseUI implements View.OnClickListener {
    public LinearLayout settingUI;
    public SettingUIManager settingUIManager;
    public LinearLayout startAboutUsUI;
    public LinearLayout startDonateUI;
    public LinearLayout startDownloadSettingUI;
    public LinearLayout startExteriorSettingUI;
    public LinearLayout startFeedbackUI;
    public LinearLayout startGlobalGameSettingUI;
    // ★ Phase 1.5 批 5b：设置页改 ZL2 式「左导航 + 右内容」骨架后，
    //   导航项需要选中态（md3_nav_item_bg/text/icon 三件套吃 state_activated），
    //   且顶栏标题按「设置 - 分组名」联动（照 ZL2「设置 - 渲染设置」）。
    private LinearLayout[] settingTabs;
    private int[] tabTitleRes;
    private int currentTabIndex = 0;

    public SettingUI(Context context, MainActivity mainActivity) {
        super(context, mainActivity);
    }

    @Override // com.seashore.launcher.launcher.uis.tools.BaseUI, com.seashore.launcher.launcher.uis.tools.UILifecycleCallbacks
    public void onCreate() {
        super.onCreate();
        this.settingUI = (LinearLayout) this.activity.findViewById(R.id.ui_setting);
        this.startGlobalGameSettingUI = (LinearLayout) this.activity.findViewById(R.id.start_global_game_setting_ui);
        this.startExteriorSettingUI = (LinearLayout) this.activity.findViewById(R.id.start_exterior_setting_ui);
        this.startDownloadSettingUI = (LinearLayout) this.activity.findViewById(R.id.start_download_setting_ui);
        this.startFeedbackUI = (LinearLayout) this.activity.findViewById(R.id.start_feedback_ui);
        this.startDonateUI = (LinearLayout) this.activity.findViewById(R.id.start_donate_ui);
        this.startAboutUsUI = (LinearLayout) this.activity.findViewById(R.id.start_about_ui);
        this.startGlobalGameSettingUI.setOnClickListener(this);
        this.startExteriorSettingUI.setOnClickListener(this);
        this.startDownloadSettingUI.setOnClickListener(this);
        this.startFeedbackUI.setOnClickListener(this);
        this.startDonateUI.setOnClickListener(this);
        this.startAboutUsUI.setOnClickListener(this);
        this.settingUIManager = new SettingUIManager(this.context, this.activity);
        // ★ 批 5b：导航项数组（顺序=布局从上到下）+ 标题资源；
        //   SettingUIManager 构造已默认切到「全局游戏设置」，这里同步选中态与标题。
        this.settingTabs = new LinearLayout[]{
                this.startGlobalGameSettingUI, this.startExteriorSettingUI,
                this.startDownloadSettingUI, this.startFeedbackUI,
                this.startDonateUI, this.startAboutUsUI};
        this.tabTitleRes = new int[]{
                R.string.setting_ui_public_game_setting, R.string.setting_ui_exterior,
                R.string.setting_ui_download, R.string.setting_ui_feedback,
                R.string.setting_ui_donate, R.string.setting_ui_about};
        selectTab(0);
    }

    /** ★ 批 5b：切导航选中态 + 顶栏标题「设置 - 分组名」（不触发页面切换）。 */
    private void selectTab(int index) {
        this.currentTabIndex = index;
        if (this.settingTabs == null) {
            return;
        }
        for (int i = 0; i < this.settingTabs.length; i++) {
            if (this.settingTabs[i] != null) {
                this.settingTabs[i].setActivated(i == index);
            }
        }
        this.activity.showBarTitle(
                this.context.getResources().getString(R.string.setting_ui_title)
                        + " - "
                        + this.context.getResources().getString(this.tabTitleRes[index]),
                canGoBackToLast(), true);
    }

    @Override // com.seashore.launcher.launcher.uis.tools.BaseUI, com.seashore.launcher.launcher.uis.tools.UILifecycleCallbacks
    public void onStart() {
        super.onStart();
        // ★ 批 5b：标题改按当前分组联动（selectTab 内部调 showBarTitle）。
        selectTab(this.currentTabIndex);
        CustomAnimationUtils.showViewFromLeft(this.settingUI, this.activity, this.context, true);
        init();
    }

    @Override // com.seashore.launcher.launcher.uis.tools.BaseUI, com.seashore.launcher.launcher.uis.tools.UILifecycleCallbacks
    public void onStop() {
        super.onStop();
        CustomAnimationUtils.hideViewToLeft(this.settingUI, this.activity, this.context, true);
    }

    @Override // com.seashore.launcher.launcher.uis.tools.BaseUI, com.seashore.launcher.launcher.uis.tools.UILifecycleCallbacks
    public void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        this.settingUIManager.onActivityResult(i, i2, intent);
    }

    @Override // com.seashore.launcher.launcher.uis.tools.BaseUI, com.seashore.launcher.launcher.uis.tools.UILifecycleCallbacks
    public void onPause() {
        super.onPause();
        this.settingUIManager.onPause();
    }

    @Override // com.seashore.launcher.launcher.uis.tools.BaseUI, com.seashore.launcher.launcher.uis.tools.UILifecycleCallbacks
    public void onResume() {
        super.onResume();
        this.settingUIManager.onResume();
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        // ★ 批 5b：每个分支追加 selectTab(i) —— 导航选中态 + 顶栏标题联动。
        if (view == this.startGlobalGameSettingUI) {
            SettingUIManager settingUIManager = this.settingUIManager;
            settingUIManager.switchSettingUIs(settingUIManager.universalGameSettingUI);
            selectTab(0);
        }
        if (view == this.startExteriorSettingUI) {
            SettingUIManager settingUIManager3 = this.settingUIManager;
            settingUIManager3.switchSettingUIs(settingUIManager3.exteriorSettingUI);
            selectTab(1);
        }
        if (view == this.startDownloadSettingUI) {
            SettingUIManager settingUIManager4 = this.settingUIManager;
            settingUIManager4.switchSettingUIs(settingUIManager4.downloadSettingUI);
            selectTab(2);
        }
        if (view == this.startFeedbackUI) {
            SettingUIManager settingUIManager6 = this.settingUIManager;
            settingUIManager6.switchSettingUIs(settingUIManager6.feedbackUI);
            selectTab(3);
        }
        if (view == this.startDonateUI) {
            SettingUIManager settingUIManager7 = this.settingUIManager;
            settingUIManager7.switchSettingUIs(settingUIManager7.donateUI);
            selectTab(4);
        }
        if (view == this.startAboutUsUI) {
            SettingUIManager settingUIManager8 = this.settingUIManager;
            settingUIManager8.switchSettingUIs(settingUIManager8.aboutUsUI);
            selectTab(5);
        }
    }

    private void init() {
        this.settingUIManager.universalGameSettingUI.refresh();
    }
}
