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

import com.seashore.launcher.game.versioninfo.models.checkVersionType
import org.jackhuang.hmcl.util.versioning.GameVersionNumber

/**
 * ★Seashore 批 E：LMC（LegacyMCLocalization）汉化通道闸门（案卷 §8.9）。
 *
 * 家族白名单单谓词，两消费点共用（MinecraftDownloader 库注入 + LaunchArgs 装配），
 * 与设置开关相与。判定输入=合成 json 的 id + type（[checkVersionType] 已认批 C 五新值），
 * 不做版本 id 字符串前缀比较（★1.0 桶走 [GameVersionNumber] 数值比较——官方 "1.0"
 * 与 BC "1.0.0" 异形名同构建，字符串比较必漏）。
 *
 * 白名单：pre-classic（pc-132011/rd 系，方案书 §4 验收面 LMC 独家场景）、classic（含 4k
 * 并档）、indev、infdev、alpha、beta、rc 系与 1.0/1.0.1 合并的「1.0 桶」。
 * 拒绝：愚人节档、Snapshot 徽标档（2.0 彩版等）、1.1+ 现代 Release。
 */
object LmcGate {
    fun supports(id: String, type: String?): Boolean = when (checkVersionType(id, type)) {
        MinecraftVersion.Type.PreClassic,
        MinecraftVersion.Type.Classic,
        MinecraftVersion.Type.Indev,
        MinecraftVersion.Type.Infdev,
        MinecraftVersion.Type.OldAlpha,
        MinecraftVersion.Type.OldBeta,
        MinecraftVersion.Type.RC -> true

        MinecraftVersion.Type.Release ->
            GameVersionNumber.compare(id, "1.0") >= 0 && GameVersionNumber.compare(id, "1.0.1") <= 0

        else -> false
    }

    /**
     * lmc 构件坐标 → libraries 池相对路径（g:a:v → g/g/a/v/a-v.jar，Maven 惯例同
     * artifactToPath 无 downloads 分支）。下载注入、json 豁免条目与启动装配共用（单一事实源）。
     */
    fun poolPathOf(artifact: LegacyArchive.LegacyFixArtifact): String? {
        val coords = artifact.name.split(":")
        if (coords.size < 3) return null
        val (groupId, artifactId, version) = coords
        return "${groupId.replace('.', '/')}/$artifactId/$version/$artifactId-$version.jar"
    }

    fun poolFileOf(artifact: LegacyArchive.LegacyFixArtifact, librariesHome: java.io.File): java.io.File? =
        poolPathOf(artifact)?.let { java.io.File(librariesHome, it) }
}
