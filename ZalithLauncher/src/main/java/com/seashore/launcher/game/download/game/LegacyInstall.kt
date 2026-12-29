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

package com.seashore.launcher.game.download.game

import com.seashore.launcher.game.version.download.parseTo
import com.seashore.launcher.game.versioninfo.LegacyArchive
import com.seashore.launcher.game.versioninfo.models.GameManifest
import com.seashore.launcher.utils.logging.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val TAG = "LegacyInstall"

/** b1.6 编译时刻：更早构建需钉 `-Djava.util.Arrays.useLegacyMergeSort=true`（案卷 §8.4） */
private const val B16_COMPILE_MS = 1306400258000L

/**
 * ★Seashore 批 F 件 2：BC 代理非直通白名单（数据对齐 Attic launch.ts L101，★注偏离上游模板=我方数据化）。
 * textures.minecraft.net 走 BC 代理返回 404（直连 200），皮肤主机必须直通；
 * api/files.betacraft.uk、checkip 亦须绕代理。
 */
private const val NON_PROXY_HOSTS = "api.betacraft.uk|files.betacraft.uk|checkip.amazonaws.com|textures.minecraft.net"

/** BC 代理监听端口（Attic info.ts L10-12 定罪：host-only 会落 :80 登录秒退，v1 遗留缺陷须补端口） */
private const val BC_PROXY_PORT_ARG = "-Dhttp.proxyPort=11702"

/**
 * ★Seashore 批 C：老版本安装通道合成器（案卷 §8.11-4）。
 * 模板 `assets/game/legacy_launch_template.json`（纯 legacyfix 变体）+ 烘焙表条目 →
 * 合成 `versions/<id>/<id>.json`，随后交给 [com.seashore.launcher.game.version.download.MinecraftDownloader]
 * 的标准下载管线（jar/libraries/assets 全消费 GameManifest，§8.11 接点实证）。
 */
object LegacyInstall {

    /**
     * 合成版本 json 并落盘
     * @param entryId 归档条目 id（烘焙表键）
     * @param targetJsonFile 目标 json 文件（tempClientDir/<id>.json）
     * @return 解析后的 [GameManifest]，直接喂 getDownloadTaskForManifest
     */
    suspend fun composeVersionJson(
        entryId: String,
        targetJsonFile: File
    ): GameManifest = withContext(Dispatchers.IO) {
        val entry = LegacyArchive.findEntry(entryId)
            ?: throw IllegalStateException("Legacy archive entry not found: $entryId")
        val legacyfix = LegacyArchive.legacyFixArtifact()
            ?: throw IllegalStateException("Legacyfix artifact unavailable (baked table missing)")
        // ★§8.13：装机期资产预取（单一数据源=烘焙表顶层 assetIndex 块，全表钉 pre-1.6）
        val assetIndex = LegacyArchive.assetIndexBlock()
            ?: throw IllegalStateException("Baked asset index unavailable (baked table missing)")

        val template = (LegacyInstall::class.java
            .getResourceAsStream("/assets/game/legacy_launch_template.json")
            ?.use { it.bufferedReader().readText() }
            ?: throw IllegalStateException("Missing legacy_launch_template.json asset"))
            // ★先剥 _comment 行再做占位替换：注释若含占位符字面量，替换注入的引号会击穿 JSON
            // （★Robolectric 试点定罪：工作树 CRLF 检出时 `,\n` 尾锚不匹配=剥行失效，须 `\r?\n` 兼容）
            .replace(Regex("(?m)^\\s*\"_comment\":.*,\\r?\\n"), "")

        val timeIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'+00:00'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

        val applet = entry.appletClass?.let { " --appletClass $it" } ?: ""
        // ★装机实证（案卷 §8.12）：AppletLauncher 形态必须走 DeAWT——
        // deawt.disable 下 AWT 落 Cacio 离屏，游戏画面永不到达 Android surface（黑屏）；
        // Minecraft 主类形态无 AWT 依赖，维持 §8.1 拍板默认关。
        val deawtDisable = if (entry.mainClass.startsWith("uk.betacraft.legacyfix.applet.")) {
            ""
        } else {
            ",\n      \"-Dlf.deawt.disable\""
        }
        val mergeSort = if (needsLegacyMergeSort(entry)) {
            ",\n      \"-Djava.util.Arrays.useLegacyMergeSort=true\""
        } else {
            ""
        }
        // ★批 F 件 2：proxyArgs 消费（死字段转正，案卷 §8.4 残账收口）
        val proxy = buildProxyArgs(entry.proxyArgs)
        // ★era 细分档（2026-12-26 修「装机版 alpha 以下全地狱岩」）：
        //   旧口径把 beta 以下全压 old_alpha，装机侧徽标失焦；现与下载页同源。
        val manifestType = LegacyArchive.manifestTypeFor(entry)
        val lfPath = "uk/betacraft/legacyfix/${legacyfix.version}/legacyfix-${legacyfix.version}.jar"

        val json = template
            .replace("__ID__", entry.id)
            .replace("__TIME__", timeIso)
            .replace("__TYPE__", manifestType)
            .replace("__MAIN_CLASS__", entry.mainClass)
            .replace("__APPLET__", applet)
            .replace("__DEAWT__", deawtDisable)
            .replace("__MERGESORT__", mergeSort)
            .replace("__PROXY__", proxy)
            .replace("__CLIENT_SHA1__", entry.jar.sha1.orEmpty())
            .replace("__CLIENT_SIZE__", (entry.jar.size ?: -1L).toString())
            .replace("__CLIENT_URL__", entry.jar.url)
            // ★§8.13 翻案：资产面回到启动器（装机期 hash 布局预取，见 BaseMinecraftDownloader.loadAssetsDownload）
            .replace("__ASSET_ID__", assetIndex.id)
            .replace("__ASSET_SHA1__", assetIndex.sha1.orEmpty())
            .replace("__ASSET_SIZE__", (assetIndex.size ?: 0L).toString())
            .replace("__ASSET_URL__", assetIndex.url)
            .replace("__LF_VERSION__", legacyfix.version)
            .replace("__LF_PATH__", lfPath)
            .replace("__LF_SHA1__", legacyfix.sha1.orEmpty())
            .replace("__LF_SIZE__", (legacyfix.size ?: 0L).toString())
            .replace("__LF_URL__", legacyfix.url)

        targetJsonFile.parentFile?.mkdirs()
        targetJsonFile.writeText(json)
        Logger.info(TAG, "Composed legacy version json: ${entry.id} (main=${entry.mainClass}, applet=${entry.appletClass})")

        json.parseTo(GameManifest::class.java)
    }

    /** <b1.6 判据：编译日期优先（数据驱动），缺日期按 era 兜底 */
    private fun needsLegacyMergeSort(entry: LegacyArchive.LegacyEntry): Boolean {
        val date = entry.compileDate ?: entry.releaseDate
        if (date != null) return date < B16_COMPILE_MS
        return entry.era !in setOf("beta", "release")
    }

    /**
     * ★批 F 件 2：合成 jvm 面代理参数串（Attic launch.ts L301/L305 语义对齐）。
     * ① 烘焙表 284 条 proxyArgs 全为 host-only（v1 同款缺陷形状），缺端口补 11702；
     * ② 无 proxyArgs 条目（custom 系）回落 Attic DEFAULT_PROXY_ARGS 两件套（info.ts L12）；
     * ③ 恒附 nonProxyHosts 白名单（皮肤等主机直通）。
     * 返回带 `,` 前导的 jvm 数组片段（对齐 __DEAWT__/__MERGESORT__ 形状）。
     */
    private fun buildProxyArgs(proxyArgs: List<String>?): String {
        val args = proxyArgs?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
        if (args.none { it.startsWith("-Dhttp.proxyHost") }) {
            args.add(0, "-Dhttp.proxyHost=betacraft.uk")
        }
        if (args.none { it.startsWith("-Dhttp.proxyPort") }) {
            args += BC_PROXY_PORT_ARG
        }
        args += "-Dhttp.nonProxyHosts=$NON_PROXY_HOSTS"
        return args.joinToString("") { ",\n      \"$it\"" }
    }
}
