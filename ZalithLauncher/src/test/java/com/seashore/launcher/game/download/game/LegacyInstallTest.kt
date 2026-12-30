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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.seashore.launcher.game.download.game

import android.app.Application
import com.seashore.launcher.game.versioninfo.models.GameManifest
import com.seashore.launcher.path.PathManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * ★Robolectric 试点（批 F 件 2 回归锁）：合成期逻辑重放——
 * proxyArgs 装配（host-only 补端口/显式端口保留/无值回落）、nonProxyHosts 恒附、
 * DeAWT 条件挂载、mergeSort 断代、占位符剥净、产物可被 [GameManifest] 解析。
 * 数据源=真实烘焙表（classpath 资源，见 build.gradle.kts test sourceSets 注），
 * 不触网、不落真机路径。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class LegacyInstallTest {

    @Before
    fun setUp() {
        // FILE_HOT_CACHE 懒读 PathManager.DIR_CACHE，须先按 Robolectric 假 FS 初始化路径。
        // Robolectric 裸 Application 的 applicationInfo.nativeLibraryDir 为 null，
        // refreshPaths 非空赋值会 NPE——先钉一个假目录再走生产初始化链。
        val app = RuntimeEnvironment.getApplication()
        app.applicationInfo.nativeLibraryDir =
            java.nio.file.Files.createTempDirectory("fake-nativelib").toFile().absolutePath
        PathManager.refreshPaths(app)
    }

    private fun compose(entryId: String): Pair<String, GameManifest> {
        val target = File.createTempFile("legacy-$entryId", ".json")
        target.deleteOnExit()
        val manifest = runBlocking { LegacyInstall.composeVersionJson(entryId, target) }
        val json = target.readText()
        // 落盘文本与返回值必须同源
        assertEquals(manifest.id, entryId)
        return json to manifest
    }

    private fun GameManifest.jvmArgs(): List<String> =
        arguments.jvm.map { it.toString() }

    /** 烘焙表条目 id → 其 proxyArgs 原值（经 entries() 现取，避免测试内复制数据） */
    private fun proxyArgsOf(entryId: String): List<String>? = runBlocking {
        com.seashore.launcher.game.versioninfo.LegacyArchive.entries()
            .find { it.id == entryId }?.proxyArgs
    }

    @Test
    fun `baked table and template visible on test classpath`() {
        // 资源可见性前提钉：build.gradle.kts 的 Test classpath 追加（doFirst）失效时，
        // 本条先红，避免其余用例退化为「找不到条目」的误导性失败
        assertNotNull(
            com.seashore.launcher.game.versioninfo.LegacyArchive::class.java
                .getResource("/assets/game/legacy_version_archive.json")
        )
        assertNotNull(
            LegacyInstall::class.java
                .getResource("/assets/game/legacy_launch_template.json")
        )
    }

    @Test
    fun `host-only proxyArgs backfill port 11702 and always append nonProxyHosts`() {
        val (json, manifest) = compose("pc-132011")
        // 前提钉：该条目确为 host-only 形状
        assertEquals(listOf("-Dhttp.proxyHost=betacraft.uk"), proxyArgsOf("pc-132011"))

        val jvm = manifest.jvmArgs()
        assertTrue(jvm.any { it == "-Dhttp.proxyHost=betacraft.uk" })
        assertTrue(jvm.any { it == "-Dhttp.proxyPort=11702" })
        assertTrue(
            jvm.any {
                it == "-Dhttp.nonProxyHosts=api.betacraft.uk|files.betacraft.uk|checkip.amazonaws.com|textures.minecraft.net"
            }
        )
        // nonProxyHosts 恒且仅一条（重复装配钉）
        assertEquals(1, jvm.count { it.startsWith("-Dhttp.nonProxyHosts") })
        // 每个代理参数是独立数组元素（片段形状钉，对齐 __DEAWT__/__MERGESORT__）
        assertTrue(json.contains(",\n      \"-Dhttp.proxyPort=11702\""))
    }

    @Test
    fun `explicit proxy port is preserved not overwritten`() {
        val (_, manifest) = compose("b1.7.3")
        // 前提钉：该条目带显式端口
        assertTrue(proxyArgsOf("b1.7.3").orEmpty().any { it.startsWith("-Dhttp.proxyPort") })

        val jvm = manifest.jvmArgs()
        assertTrue(jvm.any { it == "-Dhttp.proxyPort=11705" })
        assertFalse(jvm.any { it.contains("11702") })
    }

    @Test
    fun `entries without proxyArgs fall back to default BC proxy pair`() {
        val (_, manifest) = compose("1.4.6")
        assertTrue(proxyArgsOf("1.4.6").isNullOrEmpty())

        val jvm = manifest.jvmArgs()
        assertTrue(jvm.any { it == "-Dhttp.proxyHost=betacraft.uk" })
        assertTrue(jvm.any { it == "-Dhttp.proxyPort=11702" })
        assertTrue(jvm.any { it.startsWith("-Dhttp.nonProxyHosts=") })
    }

    @Test
    fun `applet form forbids deawt disable and pins appletClass arg`() {
        val (json, manifest) = compose("pc-132011")
        assertFalse(json.contains("-Dlf.deawt.disable"))
        assertTrue(manifest.minecraftArguments.contains("--appletClass"))
        assertTrue(manifest.mainClass.startsWith("uk.betacraft.legacyfix.applet."))
    }

    @Test
    fun `minecraft mainclass form keeps deawt disabled and b16 gate skips mergesort`() {
        val (json, manifest) = compose("b1.7.3")
        assertTrue(json.contains("-Dlf.deawt.disable"))
        // b1.7.3 编译时刻晚于 B16_COMPILE_MS → 不钉 useLegacyMergeSort
        assertFalse(json.contains("useLegacyMergeSort"))
        assertFalse(manifest.minecraftArguments.contains("--appletClass"))
    }

    @Test
    fun `pre-b16 classic entry pins legacy merge sort`() {
        val (json, _) = compose("pc-132011")
        assertTrue(json.contains("-Djava.util.Arrays.useLegacyMergeSort=true"))
    }

    @Test
    fun `composed json leaves no placeholders and strips template comment`() {
        val (json, _) = compose("pc-132011")
        assertFalse(json.contains("_comment"))
        for (ph in listOf(
            "__ID__", "__TIME__", "__TYPE__", "__MAIN_CLASS__", "__APPLET__",
            "__DEAWT__", "__MERGESORT__", "__PROXY__", "__CLIENT_SHA1__",
            "__CLIENT_SIZE__", "__CLIENT_URL__", "__ASSET_ID__", "__ASSET_SHA1__",
            "__ASSET_SIZE__", "__ASSET_URL__", "__LF_VERSION__", "__LF_PATH__",
            "__LF_SHA1__", "__LF_SIZE__", "__LF_URL__"
        )) {
            assertFalse("placeholder $ph leaked", json.contains(ph))
        }
    }

    @Test
    fun `arguments game stays empty array to dodge LaunchArgs NPE`() {
        val (_, manifest) = compose("pc-132011")
        assertTrue(manifest.arguments.game.isEmpty())
    }

    /** ★Bug12 回归锁：a1.0.6 前 alpha 无 Minecraft.main()，必须合成 AppletLauncher 容器 */
    @Test
    fun `early alpha below a106 composes as applet launcher container`() {
        val (json, manifest) = compose("a1.0.1_01")
        assertEquals("uk.betacraft.legacyfix.applet.AppletLauncher", manifest.mainClass)
        // 容器形态：禁 DeAWT disable（Applet 必走 DeAWT）+ 候选表命中，不注 --appletClass
        assertFalse(json.contains("-Dlf.deawt.disable"))
        assertFalse(manifest.minecraftArguments.contains("--appletClass"))
    }

    /** ★Bug12 断代对照钉：a1.0.6+ alpha 有 main，维持主类直启 */
    @Test
    fun `alpha a106 and later stays direct Minecraft mainclass`() {
        val (json, manifest) = compose("a1.2.6")
        assertEquals("net.minecraft.client.Minecraft", manifest.mainClass)
        assertTrue(json.contains("-Dlf.deawt.disable"))
    }
}
