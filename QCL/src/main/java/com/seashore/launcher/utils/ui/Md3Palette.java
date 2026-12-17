package com.seashore.launcher.utils.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;

import com.materialkolor.dynamiccolor.MaterialDynamicColors;
import com.materialkolor.hct.Hct;
import com.materialkolor.scheme.SchemeTonalSpot;
import com.seashore.launcher.R;
import com.tungsten.fcllibrary.component.theme.ThemeEngine;

/**
 * ★ Phase 1.5 批 5a：MD3 种子色链（方案书 batch5-md3-reskin.md §3-5a）。
 *
 * <p>职责：把批 4 收口的唯一色源（ThemeEngine 主色）当作 MD3 种子，
 * 用 material-color-utilities（Google 官方算法，materialkolor 1.1.0 转发，
 * ★钉版说明见 build.gradle）推导 SchemeTonalSpot 全套 token，
 * **运行时覆盖 Activity 主题 attr**（Resources.Theme.setColor），
 * 让后续 inflate 的 Material 控件 / ?attr 引用吃到跟色后的 MD3 色板。
 *
 * <p>与静态默认值的关系：values(-night)/md3_colors.xml 是种子 = 斑驳森林
 * #865D58 的同一算法离线产物（DEFAULT 主题下两者恒等）；玩家改主题色后
 * 由本类推导值压过 XML 值。
 *
 * <p>挂载点（不新增色源，全部复用批 4 链）：
 * <ul>
 *   <li>ThemeRefreshUtils.ensureGlobalRecolorHook 链尾 —— FCL 改色/改亮暗即时重推导；</li>
 *   <li>MainActivity.onCreate —— 首帧后即应用当前色（覆盖 recreate 后的新 Theme 对象）。</li>
 * </ul>
 *
 * <p>★ 已知边界（5a 范围）：仅覆盖 Activity 主题对象；android.app.AlertDialog 是
 * 独立窗口、吃平台 QCLDialogTheme（1.5.0 教训），不受本类影响——这是务实设计，
 * 弹窗染色仍走 ThemeRefreshUtils.applyTo 命令式链。
 */
public final class Md3Palette {

    private Md3Palette() {
    }

    /** 上次推导用的（seed, dark）组合，避免同值重复推导（取色盘拖动每帧都回调）。 */
    private static int lastSeed = 0;
    private static boolean lastDark = false;
    private static int[] lastTokens = null;

    /** 上次「应用」的 (theme, seed, dark) 组合（derive 缓存是另一套，勿混）。 */
    private static int lastThemeStamp = 0;
    private static int lastAppliedSeed = 0;
    private static boolean lastAppliedDark = false;
    /** recreate 防抖时间戳（31+ 段种子变更重建用）。 */
    private static long lastRecreateMs = 0;

    /**
     * ★ 运行时 attr 覆盖机制（AVD API 34 实测后定案）：
     *   · Resources.Theme.setColor(int,int) 在 34 上属 hiddenapi **黑名单**——普通
     *     getMethod 抛 NoSuchMethodException，dereflection 旁路也被 Android 12+ 的
     *     caller 边界修复堵死（实测均失败，日志见 git 史）。
     *   · 故 31+ 走 material 官方 **DynamicColors 内容取色**：
     *     applyToActivityIfAvailable(activity, options.setContentBasedSource(seed))
     *     ——公开 API，内部同样是 SchemeTonalSpot(contrast 0) 推导 + 框架级资源表
     *     覆盖（Resources.ColorResources），覆盖全部 M3 attr，比我们手挑 attr 更全。
     *   · 26–30 段：DynamicColors 硬门禁 no-op、setColor 反射在部分旧 ROM 可用
     *     （unsupported 名单仅警告）——普通 getMethod 尽力而为；失败则不覆盖，
     *     吃 values(-night)/md3_colors.xml 静态默认板 + 批 4 命令式重染链兜底。
     *   ★ 决策 3 的「DynamicColors 开关（系统壁纸取色，默认关）」与本链不冲突：
     *     这里是 content-based（自定义种子），不是 wallpaper-based。
     */
    private static final boolean AT_LEAST_31 =
            android.os.Build.VERSION.SDK_INT >= 31;

    /** 26–30 段的反射通道（31+ 用 DynamicColors，不碰反射）。 */
    private static final java.lang.reflect.Method THEME_SET_COLOR =
            AT_LEAST_31 ? null : findSetColor();

    private static java.lang.reflect.Method findSetColor() {
        try {
            return Resources.Theme.class.getMethod("setColor", int.class, int.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** token 顺序 = TOKEN_ATTRS。 */
    private static final int[] TOKEN_ATTRS = {
            R.attr.colorPrimary, R.attr.colorOnPrimary,
            R.attr.colorPrimaryContainer, R.attr.colorOnPrimaryContainer,
            R.attr.colorSecondary, R.attr.colorOnSecondary,
            R.attr.colorSecondaryContainer, R.attr.colorOnSecondaryContainer,
            R.attr.colorTertiary, R.attr.colorOnTertiary,
            R.attr.colorTertiaryContainer, R.attr.colorOnTertiaryContainer,
            R.attr.colorSurface, R.attr.colorOnSurface,
            R.attr.colorSurfaceVariant, R.attr.colorOnSurfaceVariant,
            R.attr.colorSurfaceContainerLowest, R.attr.colorSurfaceContainerLow,
            R.attr.colorSurfaceContainer, R.attr.colorSurfaceContainerHigh,
            R.attr.colorSurfaceContainerHighest,
            R.attr.colorSurfaceDim, R.attr.colorSurfaceBright,
            // ★ surfaceTint 无独立 attr（View 系走 elevationOverlayColor，且该 token
            //   恒等于 primary，已被 colorPrimary 覆盖），不在运行时段覆盖。
            R.attr.colorOutline, R.attr.colorOutlineVariant,
            R.attr.colorPrimaryInverse, R.attr.colorSurfaceInverse,
            R.attr.colorOnSurfaceInverse,
            // ★ android:colorBackground 不覆盖：夜间宿主主题钉的是自家面板灰
            //   qcl_panel_gray（存量 120+ 布局观感基线），MD3 化留给 5b 逐页对齐。
            R.attr.colorOnBackground,
    };

    /**
     * 对 context 的主题应用种子色推导的 MD3 色板。
     *
     * @param context 目标 Activity（其 Theme 对象被覆盖）
     * @param seed    种子色（ARGB）—— 唯一来源 ThemeRefreshUtils.currentThemeColor，勿传其它
     */
    public static void apply(Context context, int seed) {
        if (context == null || seed == 0) {
            return;
        }
        try {
            boolean dark = ThemeEngine.getInstance().isNightMode(context);
            int[] tokens;
            if (lastTokens != null && lastSeed == seed && lastDark == dark) {
                tokens = lastTokens;
            } else {
                tokens = derive(seed, dark);
                lastSeed = seed;
                lastDark = dark;
                lastTokens = tokens;
            }
            Resources.Theme theme = context.getTheme();
            // 同一 (theme, seed, dark) 组合只应用一次（取色盘拖动每帧回调防重）。
            int stamp = System.identityHashCode(theme);
            if (stamp != lastThemeStamp || lastAppliedSeed != seed || lastAppliedDark != dark) {
                if (AT_LEAST_31 && context instanceof Activity
                        && stamp == lastThemeStamp) {
                    // ★ 实测：material 的 ColorResourcesTableCreator 对同一 Theme
                    //   二次应用会抛 ArrayIndexOutOfBoundsException（官方设计=创建期
                    //   应用一次）。故同一 Activity 上种子变了 → recreate，让新
                    //   Theme 在 onCreate 重新走一次性应用。防抖 400ms：取色盘拖动
                    //   连续回调只重建一次。
                    long now = System.currentTimeMillis();
                    if (now - lastRecreateMs > 400) {
                        lastRecreateMs = now;
                        android.util.Log.i("Md3Palette", "seed changed → recreate");
                        ((Activity) context).recreate();
                    }
                    return;
                }
                lastThemeStamp = stamp;
                lastAppliedSeed = seed;
                lastAppliedDark = dark;
                if (AT_LEAST_31 && context instanceof Activity) {
                    // 31+ 官方内容取色通道（见上方注释块）。
                    com.google.android.material.color.DynamicColors
                            .applyToActivityIfAvailable((Activity) context,
                            new com.google.android.material.color.DynamicColorsOptions
                                    .Builder().setContentBasedSource(seed | 0xFF000000).build());
                    android.util.Log.i("Md3Palette", "DynamicColors content-based applied seed="
                            + Integer.toHexString(seed) + " dark=" + dark);
                    // 回读验证：?attr/colorPrimary 实际解析值应偏离静态默认板(#904A43)。
                    try {
                        android.util.TypedValue tv = new android.util.TypedValue();
                        if (theme.resolveAttribute(R.attr.colorPrimary, tv, true)) {
                            android.util.Log.i("Md3Palette", "resolved colorPrimary="
                                    + String.format("#%06X", tv.data));
                        }
                    } catch (Throwable ignored) {
                    }
                } else if (THEME_SET_COLOR != null) {
                    for (int i = 0; i < TOKEN_ATTRS.length; i++) {
                        try {
                            THEME_SET_COLOR.invoke(theme, TOKEN_ATTRS[i], tokens[i] | 0xFF000000);
                        } catch (Throwable ignored) {
                            // 单 attr 失败跳过（个别 attr 在特定 ROM 不可写），不影响其余。
                        }
                    }
                    android.util.Log.i("Md3Palette", "setColor attr override OK seed="
                            + Integer.toHexString(seed) + " dark=" + dark
                            + " primary=" + String.format("#%06X", tokens[0]));
                }
                // ★ 两通道都不可用（26–30 且 setColor 被 ROM 拦）→ 不覆盖，
                //   吃静态默认板 + 批 4 命令式重染链。
            }
            // error 系 token 与种子无关（MD3 基线红），XML 静态值已正确，不覆盖。
            if (context instanceof Activity) {
                Activity a = (Activity) context;
                if (a.getWindow() != null) {
                    // 主题 attr 覆盖只影响后续 inflate；状态栏是窗口态，直接刷。
                    a.getWindow().setStatusBarColor(tokens[0] | 0xFF000000);
                }
            }
        } catch (Throwable ignored) {
            // 色链兜底：推导失败保持 XML 静态默认板，不影响功能。
        }
    }

    /** SchemeTonalSpot（contrast 0.0）推导，与 md3_colors.xml 的离线生成同一算法。 */
    private static int[] derive(int seed, boolean dark) {
        SchemeTonalSpot scheme =
                new SchemeTonalSpot(Hct.Companion.fromInt(seed | 0xFF000000), dark, 0.0);
        MaterialDynamicColors mdc = new MaterialDynamicColors();
        // 顺序严格对应 TOKEN_ATTRS
        return new int[]{
                argb(mdc.primary(), scheme), argb(mdc.onPrimary(), scheme),
                argb(mdc.primaryContainer(), scheme), argb(mdc.onPrimaryContainer(), scheme),
                argb(mdc.secondary(), scheme), argb(mdc.onSecondary(), scheme),
                argb(mdc.secondaryContainer(), scheme), argb(mdc.onSecondaryContainer(), scheme),
                argb(mdc.tertiary(), scheme), argb(mdc.onTertiary(), scheme),
                argb(mdc.tertiaryContainer(), scheme), argb(mdc.onTertiaryContainer(), scheme),
                argb(mdc.surface(), scheme), argb(mdc.onSurface(), scheme),
                argb(mdc.surfaceVariant(), scheme), argb(mdc.onSurfaceVariant(), scheme),
                argb(mdc.surfaceContainerLowest(), scheme), argb(mdc.surfaceContainerLow(), scheme),
                argb(mdc.surfaceContainer(), scheme), argb(mdc.surfaceContainerHigh(), scheme),
                argb(mdc.surfaceContainerHighest(), scheme),
                argb(mdc.surfaceDim(), scheme), argb(mdc.surfaceBright(), scheme),
                argb(mdc.outline(), scheme), argb(mdc.outlineVariant(), scheme),
                argb(mdc.inversePrimary(), scheme), argb(mdc.inverseSurface(), scheme),
                argb(mdc.inverseOnSurface(), scheme),
                argb(mdc.onBackground(), scheme),
        };
    }

    private static int argb(com.materialkolor.dynamiccolor.DynamicColor c,
                            com.materialkolor.scheme.DynamicScheme s) {
        return c.getArgb(s) & 0xFFFFFF;
    }
}
