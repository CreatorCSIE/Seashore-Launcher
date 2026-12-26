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

package com.seashore.launcher

import com.seashore.launcher.path.GLOBAL_CLIENT
import com.seashore.launcher.path.URL_PROJECT_INFO
import com.seashore.launcher.path.URL_PROJECT_INFO_GITEE
import com.seashore.launcher.path.URL_PROJECT_INFO_MIAWA
import com.seashore.launcher.upgrade.GithubContentApi
import com.seashore.launcher.utils.isChinaMainland
import com.seashore.launcher.utils.network.NamedTextSource
import com.seashore.launcher.utils.network.safeBodyAsJson
import com.seashore.launcher.utils.network.safeBodyAsText
import com.seashore.launcher.utils.network.withRetry
import com.seashore.launcher.utils.string.decodeBase64
import io.ktor.client.request.*

// ★ 品牌剥离（批 B）：显示名 "Seashore Launcher"（rebase 2.9.3 时上游字节数组曾整块覆盖回来）
private val encoded = byteArrayOf(83, 101, 97, 115, 104, 111, 114, 101, 32, 76, 97, 117, 110, 99, 104, 101, 114)
fun launcherName(): String = String(encoded, Charsets.UTF_8)

/** Seashore-Info 通道文件的数据源（GitHub contents / gitee / miawa 三源） */
fun projectInfoSources(
    path: String,
    mainland: Boolean = isChinaMainland()
): List<NamedTextSource> {
    // 镜像直接提供文件本体
    val mirrors = listOf(
        source("miawa") { GLOBAL_CLIENT.get("$URL_PROJECT_INFO_MIAWA/$path").safeBodyAsText() },
        source("gitee") { GLOBAL_CLIENT.get("$URL_PROJECT_INFO_GITEE/$path").safeBodyAsText() }
    )
    // GitHub 经 Contents API 取回，文件内容以 base64 包装
    val github = source("github") {
        val api = GLOBAL_CLIENT.get("$URL_PROJECT_INFO/$path").safeBodyAsJson<GithubContentApi>()
        decodeBase64(api.content)
    }
    return if (mainland) {
        mirrors + github
    } else {
        listOf(github) + mirrors.reversed()
    }
}

private fun source(name: String, fetch: suspend () -> String) = NamedTextSource(name) {
    withRetry(logTag = "ProjectInfo-$name", maxRetries = 2) { fetch() }
}
