/*
 * Seashore Launcher
 * Copyright (C) 2026 CreatorCSIE and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.seashore.launcher.setting.enums

import com.seashore.launcher.game.version.installed.SettingState
import com.seashore.launcher.game.version.installed.VersionConfig
import com.seashore.launcher.setting.GameSettings
import com.seashore.launcher.setting.LauncherSettings
import java.util.Locale

/**
 * ★Seashore 批 E：LMC 汉化档位（案卷 §8.9，方案书 §6 决策 3；UI 拍板 2026-12-26）。
 * 三档圆选择：关闭 / 跟随启动器语言 / 自定义语言（自定义档语言键恒非空，默认简体中文）。
 */
enum class LmcMode {
    OFF,
    FOLLOW_LAUNCHER,
    CUSTOM,
}

/**
 * LMC 汉化语言（agent `lang=` 参数码，LMC 词典面 /dicts/en-<tag>.tsv，v0.3.0 共 26 语，
 * 枚举与 LMC 仓 dicts 清单同源，改一处必改两处 ★）。
 * 显示名取语言本体名（autonym），免三语资源扩张——语言名用母语书写是通行惯例。
 * ★无 OFF/跟随系统档位——档位语义在 [LmcMode]，本枚举只在 CUSTOM 档消费（恒非空）。
 */
enum class LmcLanguage(val tag: String, val autonym: String) {
    BULGARIAN("bg_BG", "Български"),
    CZECH("cs_CZ", "Čeština"),
    DANISH("da_DK", "Dansk"),
    GERMAN("de_DE", "Deutsch"),
    GREEK("el_GR", "Ελληνικά"),
    SPANISH("es_ES", "Español"),
    FINNISH("fi_FI", "Suomi"),
    FRENCH("fr_FR", "Français"),
    HUNGARIAN("hu_HU", "Magyar"),
    INDONESIAN("id_ID", "Bahasa Indonesia"),
    ITALIAN("it_IT", "Italiano"),
    JAPANESE("ja_JP", "日本語"),
    KOREAN("ko_KR", "한국어"),
    LITERARY_CHINESE("lzh", "文言文"),
    DUTCH("nl_NL", "Nederlands"),
    POLISH("pl_PL", "Polski"),
    PORTUGUESE_BRAZIL("pt_BR", "Português (Brasil)"),
    PORTUGUESE_PORTUGAL("pt_PT", "Português (Portugal)"),
    RUSSIAN("ru_RU", "Русский"),
    SWEDISH("sv_SE", "Svenska"),
    THAI("th_TH", "ไทย"),
    TURKISH("tr_TR", "Türkçe"),
    UKRAINIAN("uk_UA", "Українська"),
    VIETNAMESE("vi_VN", "Tiếng Việt"),
    SIMPLIFIED_CHINESE("zh_CN", "简体中文"),
    TRADITIONAL_CHINESE("zh_TW", "繁體中文"),
    ;

    internal companion object {
        /** 启动器语言 tag（BCP47 形）→ LMC 码的归一查表键（tag 小写形） */
        fun byLowerTag(tag: String): LmcLanguage? = entries.firstOrNull { it.tag.lowercase() == tag }
    }
}

/**
 * ★批 E：agent `lang=` 实参解析（null=本次启动不挂 LMC，零痕迹）。
 *
 * FOLLOW_LAUNCHER 映射面：启动器语言=用户自我认同的阅读语言，比系统 locale 更准
 * （UI 拍板 2026-12-26）；启动器自身跟随系统时才落 [mapLocale] 兜底。
 * en 即词典源语言、ar/fil/ug 等 LMC 无词典语言 → null（不挂=纯英文零痕迹）。
 */
object LmcLangs {
    /**
     * ★批 E 三轮：[config] 非空时先吃版本级覆盖（档位/语言各自独立回退全局），
     * 无版本上下文（如下载判档兜底）时纯全局。
     */
    fun resolve(config: VersionConfig? = null): String? {
        val mode = config?.getLmcModeOverride() ?: GameSettings.lmcMode.getValue()
        return when (mode) {
            LmcMode.OFF -> null
            LmcMode.FOLLOW_LAUNCHER -> mapAppLanguage(LauncherSettings.launcherLanguage.getValue())
            LmcMode.CUSTOM -> config?.getLmcLanguageOverride()?.tag
                ?: GameSettings.lmcLanguage.getValue().tag
        }
    }

    /**
     * ★批 E 四轮：agent `uni=` 实参（null=不传，agent 按语面自动裁决：拉丁开、非拉丁走系统字体）。
     * 版本三态优先（ENABLE=force / DISABLE=off），FOLLOW_GLOBAL 落全局强制 Unicode 开关。
     */
    fun resolveUni(config: VersionConfig?): String? =
        when (config?.lmcUnicode) {
            SettingState.ENABLE -> "force"
            SettingState.DISABLE -> "off"
            else -> if (GameSettings.lmcForceUnicode.getValue()) "force" else null
        }

    private fun mapAppLanguage(app: AppLanguage): String? = when (app) {
        AppLanguage.FOLLOW_SYSTEM -> mapLocale(Locale.getDefault())
        AppLanguage.BRAZILIAN_PORTUGUESE -> "pt_BR"
        AppLanguage.PORTUGUESE -> "pt_PT"
        AppLanguage.SIMPLIFIED_CHINESE -> "zh_CN"
        AppLanguage.TRADITIONAL_CHINESE -> "zh_TW"
        // 显式选定语言=用户意图，语言段匹配 26 语；无词典（en/ar/fil/ug）不回退系统 locale
        else -> LmcLanguage.entries.firstOrNull {
            it.tag.lowercase().substringBefore('_') == app.tag.lowercase()
        }?.tag
    }

    /** 系统 locale → 26 语码兜底（zh/pt 异形分支；其余按语言段直查，未覆盖=null） */
    private fun mapLocale(locale: Locale): String? {
        val lang = locale.language.lowercase()
        val region = locale.country.uppercase()
        return when (lang) {
            "zh" -> if (region == "TW" || region == "HK" || region == "MO" ||
                locale.toLanguageTag().contains("Hant")
            ) "zh_TW" else "zh_CN"
            "pt" -> if (region == "BR") "pt_BR" else "pt_PT"
            else -> LmcLanguage.byLowerTag("${lang}_${region.lowercase()}")?.tag
                ?: LmcLanguage.entries.firstOrNull { it.tag.lowercase().startsWith("${lang}_") }?.tag
        }
    }
}
