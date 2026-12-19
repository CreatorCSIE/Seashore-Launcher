package com.seashore.launcher.utils.animation;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LayoutAnimationController;
import android.widget.ListView;

import com.seashore.launcher.R;

/**
 * ★ Phase 1.5 批 5d：列表逐项入场级联动效（方案书 §3-5d）。
 *
 * <p>模拟 ZL2 SwapTimeline 的「位移+缩放+透明度、~30ms/项错峰」：
 * 给 ListView / LinearLayout 容器挂 {@code @anim/md3_list_layout} 一次性播放。
 *
 * <p>★ 播完自动摘除 layoutAnimation——ListView 会对滚动新挂载的子 view 重放
 * layoutAnimation，不摘除会导致「越滚越动」；ZL2 语义是入场动效，不是滚动动效。
 */
public final class Md3ListAnimations {

    /** 单项 260ms + 错峰余量（可见 ~10 项 × 31ms）≈ 900ms 后摘除。 */
    private static final long CLEAR_DELAY_MS = 900L;

    private Md3ListAnimations() {
    }

    /** 页面进入时对列表容器播放一次级联入场；非 ViewGroup / null 直接跳过。 */
    public static void enter(View view) {
        if (!(view instanceof ViewGroup)) {
            return;
        }
        final ViewGroup group = (ViewGroup) view;
        LayoutAnimationController controller =
                AnimationUtils.loadLayoutAnimation(group.getContext(), R.anim.md3_list_layout);
        group.setLayoutAnimation(controller);
        group.scheduleLayoutAnimation();
        group.postDelayed(new Runnable() {
            @Override
            public void run() {
                group.setLayoutAnimation(null);
            }
        }, CLEAR_DELAY_MS);
    }

    /**
     * ★ ListView 专用级联入场（数据就绪点调用）。
     *
     * <p>getView 回收容器上 layoutAnimation 时机不可靠（实测切页抓不到中间帧），
     * 改走与 DownloadResourceAdapter.animateList 同一套已验证机制：
     * OnPreDraw 等行布局完成 → 逐行 ViewPropertyAnimator（alpha+translationY+scale，
     * 260ms 减速，30ms/行错峰，封顶 20 行）。
     */
    public static void rowCascade(final ListView listView) {
        if (listView == null) {
            return;
        }
        try {
            final float density = listView.getContext().getResources().getDisplayMetrics().density;
            ViewTreeObserver vto = listView.getViewTreeObserver();
            if (!vto.isAlive()) {
                return;
            }
            vto.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override
                public boolean onPreDraw() {
                    try {
                        ViewTreeObserver cur = listView.getViewTreeObserver();
                        if (cur.isAlive()) {
                            cur.removeOnPreDrawListener(this);
                        }
                    } catch (Throwable ignored) {
                    }
                    try {
                        int count = listView.getChildCount();
                        for (int i = 0; i < count; i++) {
                            final View row = listView.getChildAt(i);
                            if (row == null) {
                                continue;
                            }
                            row.setAlpha(0f);
                            row.setTranslationY(12 * density);
                            row.setScaleX(0.94f);
                            row.setScaleY(0.94f);
                            listView.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        row.animate()
                                                .alpha(1f)
                                                .translationY(0f)
                                                .scaleX(1f)
                                                .scaleY(1f)
                                                .setDuration(260L)
                                                .setInterpolator(new DecelerateInterpolator(2f))
                                                .start();
                                    } catch (Throwable ignored) {
                                    }
                                }
                            }, Math.min(i, 20) * 30L);
                        }
                    } catch (Throwable ignored) {
                    }
                    return true;
                }
            });
        } catch (Throwable ignored) {
            // 动画失败就静态显示
        }
    }
}
