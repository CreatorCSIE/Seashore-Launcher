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

package com.seashore.launcher.utils.file

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jackhuang.hmcl.util.DigestUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import kotlin.io.path.createTempDirectory
import kotlin.random.Random

class FileTest {

    /** ★Seashore 红账收口：上游原版硬编码作者私机路径 `F:\Download\geckolib-*.jar`，fixture 化断外部依赖 */
    @Test
    fun testCalculateFileSha1() {
        val dir = createTempDirectory("file-sha1-test").toFile()
        try {
            // 已知向量：空文件 SHA-1
            val empty = File(dir, "empty.bin").apply { createNewFile() }
            assertEquals(
                "da39a3ee5e6b4b0d3255bfef95601890afd80709",
                runBlocking(Dispatchers.IO) { calculateFileSha1(empty) }
            )

            // 大块随机内容：两实现互证 + 对 JDK MessageDigest 直算对照
            val bytes = Random.nextBytes(100_003)
            val file = File(dir, "blob.bin")
            file.writeBytes(bytes)
            val expected = MessageDigest.getInstance("SHA-1").digest(bytes)
                .joinToString("") { "%02x".format(it) }
            runBlocking(Dispatchers.IO) {
                assertEquals(expected, calculateFileSha1(file))
                assertEquals(expected, DigestUtils.digestToString("SHA-1", file.toPath()))
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}