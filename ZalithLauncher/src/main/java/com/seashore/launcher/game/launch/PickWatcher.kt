/*
 * Seashore Launcher
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.seashore.launcher.game.launch

import android.app.Activity
import com.seashore.launcher.filemanager.FileManagerLauncher
import com.seashore.launcher.utils.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.Properties

/**
 * ★Seashore 批 D：存读档对话框信箱 watcher（案卷 §8.9）。
 *
 * 跑在游戏进程（VMActivity 宿主），与游戏 JVM 内的 cacio 补丁 peer 通过
 * 文件信箱（`filesDir/pick`）联动：
 * peer 写 `req-<id>.properties` → 本 watcher 发现后写 `ack-<id>.properties`
 * 并拉起 filemanager 挑选模式 → filemanager 回玩家进程写 `resp-<id>.properties`
 * → peer 轮询作答。watcher 缺席时 peer 4 秒内回退自动作答（fail-open），
 * 所以本协程任何异常都不允许外溢。
 */
class PickWatcher(
    private val activity: Activity,
    private val box: File,
    private val rootDir: File
) {
    companion object {
        private const val TAG = "PickWatcher"
        private const val SCAN_MS = 400L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val served = mutableSetOf<String>()

    fun start() {
        if (job != null) return
        cleanupStale()
        job = scope.launch {
            while (isActive) {
                runCatching { scanOnce() }
                    .onFailure { Logger.warning(TAG, "Pick scan failed: ${it.message}") }
                delay(SCAN_MS)
            }
        }
        Logger.info(TAG, "Pick watcher started: box=${box.absolutePath}, root=${rootDir.absolutePath}")
    }

    fun stop() {
        job?.cancel()
        job = null
        scope.cancel()
        cleanupStale()
    }

    /** 会话边界清理：上一局遗留的 req/ack/resp 一律删除，避免跨局串台。 */
    private fun cleanupStale() {
        box.listFiles()?.forEach { f ->
            val n = f.name
            if ((n.startsWith("req-") || n.startsWith("ack-") || n.startsWith("resp-")) &&
                (n.endsWith(".properties") || n.endsWith(".properties.tmp"))
            ) {
                f.delete()
            }
        }
    }

    private fun scanOnce() {
        val reqs = box.listFiles { f ->
            f.isFile && f.name.startsWith("req-") && f.name.endsWith(".properties")
        } ?: return
        for (req in reqs.sortedBy { it.lastModified() }) {
            val id = req.name.removePrefix("req-").removeSuffix(".properties")
            if (id in served) continue
            served += id
            val props = runCatching {
                Properties().also { p ->
                    FileInputStream(req).use { p.load(it) }
                }
            }.getOrNull() ?: continue
            writeAck(id, props.getProperty("mode", "load"))
            val dir = props.getProperty("dir")?.let(::File)?.takeIf { it.isDirectory } ?: rootDir
            FileManagerLauncher.launchPick(
                context = activity,
                rootPath = rootDir.absolutePath,
                currentPath = dir.absolutePath,
                boxPath = box.absolutePath,
                reqId = id,
                save = props.getProperty("mode") == "save",
                exts = props.getProperty("exts").orEmpty()
            )
            Logger.info(TAG, "Pick request $id (${props.getProperty("mode")}) -> $dir")
        }
    }

    /** ack 只作存在性信号（peer 侧 4 秒缺席判定），同样先 tmp 后改名。 */
    private fun writeAck(id: String, mode: String) {
        runCatching {
            val p = Properties()
            p.setProperty("mode", mode)
            val tmp = File(box, "ack-$id.properties.tmp")
            OutputStreamWriter(FileOutputStream(tmp), Charsets.UTF_8).use { p.store(it, "seashore pick ack") }
            val target = File(box, "ack-$id.properties")
            if (!tmp.renameTo(target)) tmp.delete()
        }
    }
}
