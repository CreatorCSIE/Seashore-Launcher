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

package com.seashore.launcher.game.versioninfo

import com.google.gson.reflect.TypeToken
import com.seashore.launcher.game.versioninfo.models.VersionManifest
import com.seashore.launcher.path.PathManager
import com.seashore.launcher.utils.GSON
import com.seashore.launcher.utils.file.readString
import com.seashore.launcher.utils.logging.Logger
import com.seashore.launcher.utils.network.fetchStringFromUrl
import com.seashore.launcher.utils.network.fetchStringFromUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.io.FileUtils
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private const val TAG = "LegacyArchive"

/**
 * ★Seashore 批 C：Betacraft 归档通道数据层（案卷 zl2-rebase-delta.md §8.10/§8.11）。
 *
 * 消费路径唯一（查表），供源两个（内置烘焙表 + version_list 热更缓存）：
 *  - 烘焙表 `assets/game/legacy_version_archive.json`（tools/legacy_bake/bake.js 产物，
 *    launch-method 键控主类、appletClass 构建期 jar 探测已物化，安装期零探测）；
 *  - 热更：运行时直拉 files.betacraft.uk version_list.txt（用户拍板不经 Seashore-Info 中转），
 *    diff 出新 id 才拉 `.info`，经内置 LAUNCH_METHOD 表扩展本地缓存；
 *    未知 launch-method 显式报错不静默兜底（Attic 纪律）。
 */
object LegacyArchive {
    private const val BC_BASE = "https://files.betacraft.uk/launcher/assets"
    private const val VERSION_LIST_URL = "$BC_BASE/version_list.txt"

    /** 热更扩展缓存（进程外持久，cacheDir 被清则随内置表重建） */
    private val FILE_HOT_CACHE: File by lazy { File(PathManager.DIR_CACHE, "legacy_hot_versions.json") }

    /** 内置表进程内缓存 */
    @Volatile
    private var bakedTable: ArchiveTable? = null

    /** 已合并（内置+热更）的归档条目，按烘焙表源序 */
    @Volatile
    private var mergedEntries: List<LegacyEntry>? = null

    /** bcId → manifest 别名（搜索面扩展，§8.11-3） */
    @Volatile
    private var aliasByBcId: Map<String, List<String>>? = null

    data class LegacyJar(
        val url: String,
        val sha1: String? = null,
        val size: Long? = null
    )

    data class LegacyEntry(
        val id: String,
        val era: String,
        val launchMethod: String?,
        val mainClass: String,
        val jar: LegacyJar,
        val infoUrl: String,
        val otherName: String? = null,
        val appletClass: String? = null,
        val compileDate: Long? = null,
        val releaseDate: Long? = null,
        val protocol: String? = null,
        val proxyArgs: List<String>? = null,
        val manifestId: String? = null
    )

    data class ManifestAlias(
        val manifestId: String,
        val bcId: String
    )

    data class ArchiveTable(
        val source: String?,
        val count: Int?,
        val legacyfix: LegacyFixArtifact,
        val assetIndex: BakedAssetIndex,
        val manifestAliases: List<ManifestAlias>,
        val entries: List<LegacyEntry>
    )

    /** legacyfix 构件常量块（§8.11：Releases 端点为产品事实源） */
    data class LegacyFixArtifact(
        val name: String,
        val version: String,
        val url: String,
        val sha1: String?,
        val size: Long?
    )

    /** 全表钉 pre-1.6（★偏离 §8.7 per-entry 设计，案卷 §8.11-1 注） */
    data class BakedAssetIndex(
        val id: String,
        val sha1: String?,
        val size: Long?,
        val url: String
    )

    /**
     * manifest 现量已删 13w16a 前的周快照，且 1.0.0 官方 id 写作 "1.0"——
     * 同构建异形名让位表（与 bake.js MANIFEST_EQUIV 同源，改一处必改两处 ★）
     */
    private val MANIFEST_EQUIV = mapOf("1.0.0" to "1.0")

    /** 内置 launch-method → 主类映射（Attic info.ts 表照抄，热更消费） */
    private val LAUNCH_METHOD_MAIN_CLASS = mapOf(
        "preclassic" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "classic12a" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "classic" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "ClassicWithSaving" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "Classic15aWithSaving" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "ClassicMpWithSaving" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "4k" to "uk.betacraft.legacyfix.applet.AppletLauncher",
        "indev" to "net.minecraft.client.Minecraft"
    )

    private val ISO_FORMAT = DateTimeFormatter
        .ofPattern("yyyy-MM-dd'T'HH:mm:ss+00:00")
        .withZone(ZoneOffset.UTC)

    /**
     * 归档条目 → 下载列表用 [MinecraftVersion]。
     * ★排序/显示日期取 compileDate（BC 清单 release 栏对 rd 系等回填失真，Attic 同口径）；
     * version.url 存 infoUrl（QCL 参照同构：安装通道按来源分流后不会走官方 json 管线）。
     */
    private fun LegacyEntry.toMinecraftVersion(): MinecraftVersion {
        val date = compileDate ?: releaseDate ?: 0L
        val version = VersionManifest.Version(
            id = id,
            type = era,
            url = infoUrl,
            time = ISO_FORMAT.format(Instant.ofEpochMilli(date)),
            releaseTime = ISO_FORMAT.format(Instant.ofEpochMilli(date)),
            sha1 = jar.sha1
        )
        val search = buildList {
            otherName?.let { add(it) }
            aliasByBcId?.get(id)?.let { addAll(it) }
        }
        return MinecraftVersion(
            version = version,
            type = typeFor(this),
            summary = null,
            isLegacy = true,
            searchTerms = search
        )
    }

    /** era → 徽标档（案卷 §8.10 四拍-1；4k 并入 Classic、rc 系钉回 RC ★口径见案卷） */
    private fun typeFor(entry: LegacyEntry): MinecraftVersion.Type {
        if (allAprilFools.any { it.version.equals(entry.id, ignoreCase = true) }) {
            return MinecraftVersion.Type.AprilFools
        }
        return when {
            entry.era == "pre-classic" -> MinecraftVersion.Type.PreClassic
            entry.era == "classic" || entry.era == "4k" -> MinecraftVersion.Type.Classic
            entry.era == "indev" -> MinecraftVersion.Type.Indev
            entry.era == "infdev" -> MinecraftVersion.Type.Infdev
            entry.era == "alpha" -> MinecraftVersion.Type.OldAlpha
            entry.era == "release" -> MinecraftVersion.Type.RC
            entry.era == "beta" && entry.id.startsWith("1.0.0-rc") -> MinecraftVersion.Type.RC
            entry.era == "beta" -> MinecraftVersion.Type.OldBeta
            else -> MinecraftVersion.Type.Unknown
        }
    }

    /** 别名吸收表（manifest id → BC id），供搜索面与遮蔽对账 */
    suspend fun manifestAliases(): List<ManifestAlias> = loadBaked()?.manifestAliases.orEmpty()

    /** legacyfix 构件块（安装通道合成 json 用） */
    suspend fun legacyFixArtifact(): LegacyFixArtifact? = loadBaked()?.legacyfix

    /** 全表钉死的资产索引块（安装通道合成 json 用） */
    suspend fun assetIndexBlock(): BakedAssetIndex? = loadBaked()?.assetIndex

    /** 归档条目全集（内置表 + 已合并的热更缓存；不含 version_list 网络 diff） */
    suspend fun entries(): List<LegacyEntry> {
        val baked = loadBaked() ?: return emptyList()
        mergedEntries?.let { return it }
        val hot = readHotCache().filter { hot -> baked.entries.none { it.id == hot.id } }
        return (baked.entries + hot).also { mergedEntries = it }
    }

    /**
     * 下载列表注入点（[MinecraftVersions.refreshVersions] 消费，与 mergeUnlistVersions 同构第三注入）：
     *  - old 段（manifest old_alpha/old_beta）全剔，BC 清单遮蔽（双向让位-1，§8.10 四拍-4）；
     *  - BC 条目注入，撞 manifest 非 old 型同 id（含 1.0.0→1.0 异形）让位官方（双向让位-2）；
     *  - 烘焙表不可用时原样返回（官方 old 管线兜底，不留空洞）。
     */
    suspend fun mergeInto(manifestVersions: List<MinecraftVersion>): List<MinecraftVersion> {
        val legacy = runCatching { entries() }.getOrNull().orEmpty()
        if (legacy.isEmpty()) {
            Logger.warning(TAG, "Legacy archive table unavailable, manifest old entries kept as-is")
            return manifestVersions
        }

        val officialIds = manifestVersions
            .filter {
                it.type != MinecraftVersion.Type.OldAlpha &&
                        it.type != MinecraftVersion.Type.OldBeta
            }
            .map { it.version.id }
            .toSet()

        val aliasIds = manifestAliases().mapTo(HashSet()) { it.manifestId }

        val legacyVersions = legacy
            .filter { entry ->
                val collide = entry.id in officialIds ||
                        MANIFEST_EQUIV[entry.id] in officialIds
                !collide
            }
            .map { it.toMinecraftVersion() }

        // alias 吸收：manifest 侧 rd-*/c0.30_01c 等属 old 段已被全剔，此处仅防御性剔除
        val kept = manifestVersions.filterNot {
            it.type == MinecraftVersion.Type.OldAlpha ||
                    it.type == MinecraftVersion.Type.OldBeta ||
                    it.version.id in aliasIds
        }

        return (kept + legacyVersions).sortedByDescending { it.version.releaseTime }
    }

    /** 按 id 取归档条目（安装通道分派入口） */
    suspend fun findEntry(id: String): LegacyEntry? = entries().find { it.id == id }

    // ---------------------------------------------------------------- 供源

    private suspend fun loadBaked(): ArchiveTable? {
        bakedTable?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val json = LegacyArchive::class.java
                    .getResourceAsStream("/assets/game/legacy_version_archive.json")
                    ?.use { it.readString() }
                    ?: error("legacy_version_archive.json asset missing")
                GSON.fromJson(json, ArchiveTable::class.java).also {
                    bakedTable = it
                    aliasByBcId = it.manifestAliases
                        .groupBy({ it.bcId }, { it.manifestId })
                }
            }.onFailure {
                Logger.error(TAG, "Failed to load baked legacy archive table", it)
            }.getOrNull()
        }
    }

    private fun readHotCache(): List<LegacyEntry> {
        if (!FILE_HOT_CACHE.isFile) return emptyList()
        return runCatching {
            GSON.fromJson<List<LegacyEntry>>(
                FILE_HOT_CACHE.readText(),
                object : TypeToken<List<LegacyEntry>>() {}.type
            ) ?: emptyList()
        }.onFailure {
            Logger.warning(TAG, "Hot cache unreadable, will rebuild", it)
            FileUtils.deleteQuietly(FILE_HOT_CACHE)
        }.getOrDefault(emptyList())
    }

    /**
     * version_list 热更（§8.7 钉板，best-effort）：拉清单 → diff 新 id → 仅新 id 拉 `.info` →
     * 经内置 LAUNCH_METHOD 表扩展缓存。任何网络失败只降级不抛（内置表兜底）。
     * ★热更条目不做 jar 探测：AppletLauncher 段缺省 --appletClass，由 legacyfix 运行期
     * 候选表自动试名（MinecraftApplet 双 FQCN）；rd 代/4k 新条目属数据意外，日志可见。
     */
    suspend fun hotUpdate() {
        val baked = loadBaked() ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                val listText = fetchStringFromUrls(
                    listOf(VERSION_LIST_URL, VERSION_LIST_URL.replace("https://", "http://"))
                )
                val known = (entries()).map { it.id }.toSet()
                val newIds = listText.lineSequence().mapNotNull { line ->
                    line.trim().takeIf { it.isNotEmpty() }?.substringBefore('`')
                }.filter { it !in known }.toList()
                if (newIds.isEmpty()) return@runCatching

                Logger.info(TAG, "version_list hot-update found ${newIds.size} new ids")
                val added = ArrayList<LegacyEntry>()
                for (id in newIds) {
                    val infoUrl = "$BC_BASE/jsons/$id.info"
                    val info = runCatching { fetchStringFromUrl(infoUrl) }.getOrNull()
                    if (info == null) {
                        Logger.error(TAG, "Hot-update entry $id: .info unavailable, skipped")
                        continue
                    }
                    val props = parseInfoProperties(info)
                    val method = props["launch-method"]
                    val mainClass = props["main-class"] ?: LAUNCH_METHOD_MAIN_CLASS[method]
                    if (mainClass == null) {
                        // 显式报错不静默兜底（Attic 纪律）
                        Logger.error(TAG, "Hot-update entry $id: unmapped launch-method \"$method\", skipped")
                        continue
                    }
                    val jarUrl = props["url"]
                    if (jarUrl == null) {
                        Logger.error(TAG, "Hot-update entry $id: no url in .info, skipped")
                        continue
                    }
                    added += LegacyEntry(
                        id = id,
                        era = eraForListEntry(id, props),
                        launchMethod = method,
                        mainClass = mainClass,
                        jar = LegacyJar(
                            url = jarUrl,
                            sha1 = props["sha1"] ?: objectsSha1(jarUrl)
                        ),
                        infoUrl = infoUrl,
                        otherName = props["other-name"]?.takeIf { it.isNotBlank() },
                        compileDate = props["compile-date"]?.toLongOrNull()?.takeIf { it > 0 },
                        releaseDate = props["release-date"]?.toLongOrNull()?.takeIf { it > 0 },
                        proxyArgs = props["proxy-args"]?.split(" ")?.filter { it.isNotBlank() }
                    )
                }
                if (added.isEmpty()) return@runCatching

                mergedEntries = entries() + added
                runCatching {
                    FILE_HOT_CACHE.writeText(GSON.toJson(readHotCache() + added))
                }.onFailure {
                    Logger.warning(TAG, "Failed to persist hot cache", it)
                }
            }.onFailure {
                Logger.warning(TAG, "version_list hot-update failed (offline?), baked table stands")
            }
        }
    }

    /** 热更条目的 era 归档：优先 id 前缀（清单表在 .info 内不可得），日期仅辅助 */
    private fun eraForListEntry(id: String, props: Map<String, String>): String {
        val compile = props["compile-date"]?.toLongOrNull()?.takeIf { it > 0 }
        return when {
            id.startsWith("pc-") || id.startsWith("rd-") -> "pre-classic"
            id.startsWith("4k-") -> "4k"
            id.startsWith("c0.") -> "classic"
            id.startsWith("in-") -> "indev"
            id.startsWith("inf-") -> "infdev"
            id.startsWith("a1.") -> "alpha"
            id.startsWith("b1.") -> "beta"
            compile != null && compile < 1280000000000L -> "alpha"
            compile != null && compile < 1321228800000L -> "beta"
            else -> "release"
        }
    }

    private fun parseInfoProperties(text: String): Map<String, String> {
        val props = HashMap<String, String>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val sep = line.indexOfAny(charArrayOf(':', '='))
            if (sep > 0) {
                props[line.substring(0, sep).trim()] = line.substring(sep + 1).trim()
            }
        }
        return props
    }

    /** Mojang objects url 路径段即 jar 本体 sha1（§8.11「免费内嵌」） */
    private fun objectsSha1(url: String): String? =
        Regex("/objects/([0-9a-f]{40})/").find(url)?.groupValues?.get(1)
}
