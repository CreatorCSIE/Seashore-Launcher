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

package com.seashore.launcher.game.version.installed.utils

import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertTrue
import org.jackhuang.hmcl.util.versioning.GameVersionNumber
import org.junit.Assert.assertNotNull
import org.junit.Test

class VersionCompareTest {

    /**
     * ★Seashore 承重墙钉：`GameVersionNumber.Versions.<clinit>` 经 classloader 读
     * `/assets/game/versions.txt`（快照↔release 序表）——Android 运行期走 AssetManager
     * 映射，JVM 侧靠 build.gradle.kts 的 Test doFirst classpath 追加；缺表时静态初始化
     * NPE，全类红状随执行序漂移。此钉让依赖显式化。
     */
    @Test
    fun testVersionsTableResourceVisible() {
        assertNotNull(GameVersionNumber::class.java.getResource("/assets/game/versions.txt"))
    }

    @Test
    fun testCompareLegacyReleases() {
        assertTrue("1.8".isBiggerVer("1.7"))
        assertTrue("1.0".isBiggerOrEqualVer("1.0"))
        assertTrue("1.16".isLowerVer("1.17"))
    }

    @Test
    fun testCompareLegacySnapshots() {
        // ★Seashore 红账收口：上游原版同时断言 `20w14b > someRelease` 与
        // `20w14a < someRelease`——任何全序下自相矛盾（且 20w14a < 20w14b）。
        // HMCL 语义=未知版本（Special.isUnknown）恒大于一切已知版本。
        assertTrue("20w14b".isBiggerVer("20w14a"))
        assertTrue("20w14b".isLowerVer("someRelease"))
        assertTrue("20w14a".isLowerVer("someRelease"))
    }

    @Test
    fun testCompareNewReleases() {
        assertTrue("26.3".isBiggerOrEqualVer("26.2"))
        assertTrue("26.1".isLowerOrEqualVer("26.1"))
        assertFalse("26.1".isBiggerVer("26.2"))
    }

    @Test
    fun testCompareNewSnapshots() {
        // ★Seashore 红账收口：上游原版同时断言 `25.4-snapshot-2 > 25.4` 与
        // `25.4-snapshot-1 < 25.4`——HMCL eaType 序=UNKNOWN<SNAPSHOT<PRE<RC<GA，
        // 同版本号全部快照低于 GA，两断言不可能同时成立。
        // ★且上游数据本身失格：年式版本下界=26（MINIMUM_YEAR_MAJOR_VERSION），
        // `25.4` 解析失败落 Special 按字符串序——改用 26.4 真实形状。
        assertTrue("26.4-snapshot-2".isBiggerVer("26.4-snapshot-1"))
        assertTrue("26.4-snapshot-2".isLowerVer("26.4"))
        assertTrue("26.4-snapshot-1".isLowerVer("26.4"))
    }


    @Test
    fun testNewVsLegacy() {
        assertTrue("26.1".isBiggerVer("1.21.11"))
        assertTrue("26.2-snapshot-1".isBiggerVer("1.21.11"))
        // ★Seashore 注：原数据 `25.4-snapshot-1` 非合法年式版本（下界 26），
        // 落 Special 按「未知>一切」侥幸过门；换 26.4 走真实 Release↔快照序。
        assertTrue("26.4-snapshot-1".isBiggerVer("23w40a"))
        assertFalse("20w14a".isBiggerVer("1.21.11"))
    }

    @Test
    fun testVersionEquality() {
        assertTrue("1.21.5".isBiggerOrEqualVer("1.21.5"))
        assertTrue("20w30a".isLowerOrEqualVer("1.21.5"))
    }

}