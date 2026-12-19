package com.seashore.launcher.launcher.uis.game.download;

import android.content.Context;
import android.content.Intent;
import com.seashore.launcher.launcher.MainActivity;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadMinecraftUI;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadFavoriteUI;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadModUI;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadPackageUI;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadResourcePackUI;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadShaderUI;
import com.seashore.launcher.launcher.uis.game.download.right.DownloadWorldUI;
import com.seashore.launcher.launcher.uis.tools.BaseUI;

/* loaded from: classes2.dex */
public class DownloadUIManager {
    public DownloadMinecraftUI downloadMinecraftUI;
    /** ★ 2026-10-09：收藏页 */
    public DownloadFavoriteUI downloadFavoriteUI;
    public DownloadModUI downloadModUI;
    public DownloadPackageUI downloadPackageUI;
    public DownloadResourcePackUI downloadResourcePackUI;
    public DownloadShaderUI downloadShaderUI;
    public BaseUI[] downloadUIs;
    public DownloadWorldUI downloadWorldUI;
    /**
     * ★ Phase 1.5 批 5d：顶栏 7 个 tab 条目（顺序与 {@link #downloadUIs} 一一对应）。
     * 由 DownloadUI.onCreate 调 {@link #setTabs} 传入；传之前可为 null（首次切页跳过）。
     */
    public android.view.View[] tabs;

    public DownloadUIManager(Context context, MainActivity mainActivity) {
        this.downloadMinecraftUI = new DownloadMinecraftUI(context, mainActivity);
        this.downloadModUI = new DownloadModUI(context, mainActivity);
        this.downloadPackageUI = new DownloadPackageUI(context, mainActivity);
        this.downloadResourcePackUI = new DownloadResourcePackUI(context, mainActivity);
        this.downloadWorldUI = new DownloadWorldUI(context, mainActivity);
        this.downloadShaderUI = new DownloadShaderUI(context, mainActivity);
        this.downloadFavoriteUI = new DownloadFavoriteUI(context, mainActivity);
        this.downloadMinecraftUI.onCreate();
        this.downloadModUI.onCreate();
        this.downloadPackageUI.onCreate();
        this.downloadResourcePackUI.onCreate();
        this.downloadWorldUI.onCreate();
        this.downloadShaderUI.onCreate();
        this.downloadFavoriteUI.onCreate();
        DownloadMinecraftUI downloadMinecraftUI = this.downloadMinecraftUI;
        this.downloadUIs = new BaseUI[]{downloadMinecraftUI, this.downloadModUI, this.downloadPackageUI, this.downloadResourcePackUI, this.downloadWorldUI, this.downloadShaderUI, this.downloadFavoriteUI};
        switchDownloadUI(downloadMinecraftUI);
    }

    /**
     * ★ Phase 1.5 批 5d：注入顶栏 tab 条目（顺序须与 downloadUIs 一致）。
     */
    public void setTabs(android.view.View[] tabs) {
        this.tabs = tabs;
    }

    public void switchDownloadUI(BaseUI baseUI) {
        int i = 0;
        while (true) {
            BaseUI[] baseUIArr = this.downloadUIs;
            if (i >= baseUIArr.length) {
                return;
            }
            if (baseUIArr[i] == baseUI) {
                baseUIArr[i].onStart();
            } else {
                baseUIArr[i].onStop();
            }
            // ★ Phase 1.5 批 5d：同步顶栏 tab 选中态（md3_tab_bg 吃 state_activated）。
            //   tabs 尚未注入（DownloadUI 构造末尾那次切页）时跳过，避免 NPE。
            android.view.View[] tabArr = this.tabs;
            if (tabArr != null && i < tabArr.length && tabArr[i] != null) {
                tabArr[i].setActivated(baseUIArr[i] == baseUI);
            }
            i++;
        }
    }

    public void onActivityResult(int i, int i2, Intent intent) {
        for (BaseUI baseUI : this.downloadUIs) {
            baseUI.onActivityResult(i, i2, intent);
        }
    }

    public void onPause() {
        for (BaseUI baseUI : this.downloadUIs) {
            baseUI.onPause();
        }
    }

    public void onResume() {
        for (BaseUI baseUI : this.downloadUIs) {
            baseUI.onResume();
        }
    }
}
