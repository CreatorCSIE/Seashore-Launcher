package com.seashore.launcher.launcher.uis.game.manager;

import android.content.Context;
import android.content.Intent;
import com.seashore.launcher.launcher.MainActivity;
import com.seashore.launcher.launcher.uis.game.manager.right.AutoInstallUI;
import com.seashore.launcher.launcher.uis.game.manager.right.ModManagerUI;
import com.seashore.launcher.launcher.uis.game.manager.right.VersionSettingUI;
import com.seashore.launcher.launcher.uis.game.manager.right.WorldManagerUI;
import com.seashore.launcher.launcher.uis.tools.BaseUI;

/* loaded from: classes2.dex */
public class GameManagerUIManager {
    public AutoInstallUI autoInstallUI;
    public BaseUI[] gameManagerUIs;
    public ModManagerUI modManagerUI;
    public VersionSettingUI versionSettingUI;
    public WorldManagerUI worldManagerUI;
    /**
     * ★ Phase 1.5 批 5d：顶栏前 4 个切页 tab（顺序与 gameManagerUIs 一一对应：
     * 版本设置 / 模组管理 / 自动安装 / 存档管理）。由 GameManagerUI.onCreate
     * 调 setTabs 注入；switchGameManagerUIs 切页时用 setActivated 点亮当前 tab，
     * 选中态样式（md3_tab_bg secondaryContainer 胶囊）全部交给布局 selector。
     */
    private android.view.View[] tabs;

    public GameManagerUIManager(Context context, MainActivity mainActivity) {
        this.versionSettingUI = new VersionSettingUI(context, mainActivity);
        this.modManagerUI = new ModManagerUI(context, mainActivity);
        this.autoInstallUI = new AutoInstallUI(context, mainActivity);
        this.worldManagerUI = new WorldManagerUI(context, mainActivity);
        this.versionSettingUI.onCreate();
        this.modManagerUI.onCreate();
        this.autoInstallUI.onCreate();
        this.worldManagerUI.onCreate();
        VersionSettingUI versionSettingUI = this.versionSettingUI;
        this.gameManagerUIs = new BaseUI[]{versionSettingUI, this.modManagerUI, this.autoInstallUI, this.worldManagerUI};
        switchGameManagerUIs(versionSettingUI);
    }

    /**
     * ★ Phase 1.5 批 5d：注册切页 tab 视图（可空安全——构造期第一次
     * switchGameManagerUIs 早于注册，此时只跳过点亮）。
     */
    public void setTabs(android.view.View[] tabs) {
        this.tabs = tabs;
    }

    public void switchGameManagerUIs(BaseUI baseUI) {
        int i = 0;
        while (true) {
            BaseUI[] baseUIArr = this.gameManagerUIs;
            if (i >= baseUIArr.length) {
                return;
            }
            boolean selected = baseUIArr[i] == baseUI;
            if (selected) {
                baseUIArr[i].onStart();
            } else {
                baseUIArr[i].onStop();
            }
            // ★ Phase 1.5 批 5d：tab 选中态与页面切换同源（旧版靠各子页 onStart/onStop
            //   命令式 setBackground(launcher_button_white/parent)，已随旧皮一并退役）
            if (this.tabs != null && i < this.tabs.length && this.tabs[i] != null) {
                this.tabs[i].setActivated(selected);
            }
            i++;
        }
    }

    public void onActivityResult(int i, int i2, Intent intent) {
        for (BaseUI baseUI : this.gameManagerUIs) {
            baseUI.onActivityResult(i, i2, intent);
        }
    }

    public void onPause() {
        for (BaseUI baseUI : this.gameManagerUIs) {
            baseUI.onPause();
        }
    }

    public void onResume() {
        for (BaseUI baseUI : this.gameManagerUIs) {
            baseUI.onResume();
        }
    }
}
