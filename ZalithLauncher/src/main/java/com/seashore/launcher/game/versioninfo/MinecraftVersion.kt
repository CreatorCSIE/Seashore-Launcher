/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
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

import com.seashore.launcher.game.versioninfo.models.VersionManifest

/**
 * Minecraft version.
 * @param version The version string.
 * @param type The type of the version.
 * @param summary The summary of the version.
 * @param isLegacy ★来源标：Betacraft 归档烘焙条目，安装任务按此分流 LegacyInstall 通道
 * @param searchTerms ★搜索面附加词（归档 otherName / manifest 别名），列表条目本身不自显
 */
class MinecraftVersion(
    val version: VersionManifest.Version,
    val type: Type,
    val summary: Int?,
    val urlSuffix: String? = null,
    val isLegacy: Boolean = false,
    val searchTerms: List<String> = emptyList()
): Comparable<MinecraftVersion> {
    override fun compareTo(other: MinecraftVersion): Int {
        return version.releaseTime.compareTo(other.version.releaseTime)
    }

    enum class Type {
        /**
         * 正式版
         */
        Release,

        /**
         * 快照版
         */
        Snapshot,

        /**
         * 远古Beta版
         */
        OldBeta,

        /**
         * 远古Alpha版
         */
        OldAlpha,

        /**
         * 愚人节版
         */
        AprilFools,

        /**
         * 前古典版（rd/pre-classic 代，★Seashore 批 C 扩枚举）
         */
        PreClassic,

        /**
         * 古典版（classic 代，含 4k 变体，★Seashore 批 C 扩枚举）
         */
        Classic,

        /**
         * Indev 代（★Seashore 批 C 扩枚举）
         */
        Indev,

        /**
         * Infdev 代（★Seashore 批 C 扩枚举）
         */
        Infdev,

        /**
         * 1.0–1.5.2 变体（rc/pre/周快照长尾等，manifest 未收录段，★Seashore 批 C 扩枚举）
         */
        RC,

        Unknown
    }
}