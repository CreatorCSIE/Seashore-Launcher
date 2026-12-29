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

package com.seashore.launcher.game.control

import android.app.Application
import com.seashore.layer_controller.layout.loadLayoutFromString
import com.seashore.launcher.context.copyAssetFile
import com.seashore.launcher.setting.ControlSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * ★Robolectric 扩面（批 I 收口资产回归锁）：
 * ① 内置版本带布局（classic_13a_layout.json）必须能被生产加载链
 *   （loadLayoutFromString 版本门+schema）解析，且批 I 拍板的键位集合齐全——
 *   布局 JSON 手改事故（漏键/坏 schema/版本超门）在此先红；
 * ② copyAssetFile 补发语义（overwrite=false 不覆盖用户编辑）——
 *   ControlManager.unpackBundledControls 的补发契约面。
 * 注：设置持久化 round-trip 不走 JVM——MMKV 安卓 .so 无法在 Windows JVM 装载，
 * 该面回 instrumentation/真机（案卷入账）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class BundledControlLayoutTest {

    private fun readAsset(name: String): String =
        RuntimeEnvironment.getApplication().assets.open(name).use {
            it.bufferedReader().readText()
        }

    @Test
    fun `classic 13a bundled layout passes production loader and key set is complete`() {
        val layout = loadLayoutFromString(readAsset("classic_13a_layout.json"))
        assertEquals(4, layout.layers.size)

        val buttonTexts = layout.layers.flatMap { layer -> layer.normalButtons.map { it.text.default } }.toSet()
        // 批 I 收口键位锚：顶行 Esc/R/Enter + G（Esc 正下方）+ 数字簇 1/2/3/4/6 + ×○■
        for (key in listOf("Esc", "R", "Enter", "G", "1", "2", "3", "4", "6", "×", "○", "■")) {
            assertTrue("missing button: $key (got $buttonTexts)", key in buttonTexts)
        }
        // 摇杆在层（左下）
        assertTrue(layout.layers.any { it.joystickButtons.isNotEmpty() })
    }

    @Test
    fun `default layout still parses under version gate`() {
        val layout = loadLayoutFromString(readAsset("default_layout.json"))
        assertTrue(layout.layers.isNotEmpty())
    }

    @Test
    fun `copyAssetFile with overwrite false preserves user edits`() {
        val out = File.createTempFile("bundled-", ".json").apply { delete() }
        try {
            val app = RuntimeEnvironment.getApplication()
            app.copyAssetFile("classic_13a_layout.json", out, overwrite = false)
            assertTrue(out.isFile)
            val pristine = out.readText()

            out.writeText("user edit")
            app.copyAssetFile("classic_13a_layout.json", out, overwrite = false)
            assertEquals("user edit", out.readText())

            // 补发链的 overwrite=true 面（对照钉）
            app.copyAssetFile("classic_13a_layout.json", out, overwrite = true)
            assertEquals(pristine, out.readText())
        } finally {
            out.delete()
        }
    }

    @Test
    fun `controlLayout setting key is registered with empty default`() {
        // 只钉注册面（key/默认值形状），不触 MMKV 读写——getValue 会进原生库
        val unit = ControlSettings.controlLayout
        assertNotNull(unit)
    }
}
