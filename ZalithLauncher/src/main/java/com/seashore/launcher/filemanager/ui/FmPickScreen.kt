/*
 * Seashore Launcher
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.seashore.launcher.filemanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.seashore.launcher.R
import com.seashore.launcher.filemanager.ui.theme.fmSecondaryTextColor
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.Properties
import kotlin.io.extension
import kotlin.io.nameWithoutExtension

/**
 * 挑选请求（批 D 信箱协议，案卷 §8.9）。
 * 由 [com.seashore.launcher.game.launch.PickWatcher] 经 Intent 送达。
 */
data class PickRequest(
    /** 信箱目录（filesDir/pick） */
    val box: File,
    /** 本次请求 id（对应 req-<id>.properties） */
    val reqId: String,
    /** true=保存（选目录+主名）；false=读取（选存档文件） */
    val save: Boolean,
    /** 起始目录（游戏 FileDialog 的目录） */
    val startDir: File,
    /** 可浏览上限目录（游戏目录） */
    val rootDir: File,
    /** 匹配后缀（不含点），空=不过滤 */
    val exts: List<String>
)

/**
 * ★Seashore 批 D：存读档挑选面。
 *
 * 独立轻量 Compose 屏（不并入主 VM 的 MVI 面）：浏览目录 →
 * 读取=点选存档文件确认；保存=停在目标目录+输入主名（★主名=扩展名前名称，
 * 游戏自己补后缀）。作答经响应件 `resp-<id>.properties` 写回信箱后关闭；
 * 取消/返回/进程销毁一律写 cancel，peer 侧回退自动作答。
 */
@Composable
fun FmPickScreen(req: PickRequest, onExit: () -> Unit) {
    var currentDir by remember { mutableStateOf(req.startDir) }
    var dirs by remember { mutableStateOf<List<File>>(emptyList()) }
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var selected by remember { mutableStateOf<File?>(null) }
    var nameInput by remember { mutableStateOf(DEFAULT_WORLD_NAME) }
    val answered = remember { booleanArrayOf(false) }

    fun writeResp(
        cancel: Boolean,
        dir: String? = null,
        name: String? = null,
        file: String? = null,
        ext: String? = null
    ) {
        if (answered[0]) return
        answered[0] = true
        runCatching {
            val p = Properties()
            p.setProperty("req", req.reqId)
            if (cancel) {
                p.setProperty("cancel", "1")
            } else {
                dir?.let { p.setProperty("dir", it) }
                name?.let { p.setProperty("name", it) }
                file?.let { p.setProperty("file", it) }
                ext?.let { p.setProperty("ext", it) }
            }
            val tmp = File(req.box, "resp-${req.reqId}.properties.tmp")
            OutputStreamWriter(FileOutputStream(tmp), Charsets.UTF_8).use { p.store(it, "seashore pick response") }
            val target = File(req.box, "resp-${req.reqId}.properties")
            if (!tmp.renameTo(target)) tmp.delete()
        }
        onExit()
    }

    // 任务被杀 / 未作答退出：一律 cancel，让 peer 尽快回退
    DisposableEffect(Unit) {
        onDispose { writeResp(cancel = true) }
    }
    BackHandler { writeResp(cancel = true) }

    LaunchedEffect(currentDir) {
        val listing = currentDir.listFiles()?.toList() ?: emptyList()
        dirs = listing.filter { it.isDirectory }.sortedBy { it.name.lowercase() }
        files = if (req.save) {
            emptyList()
        } else {
            listing.filter { it.isFile }
                .filter { req.exts.isEmpty() || it.extension.lowercase() in req.exts }
                .sortedByDescending { it.lastModified() }
        }
        selected = null
    }

    val canGoUp = currentDir.absolutePath != req.rootDir.absolutePath &&
        currentDir.absolutePath != req.rootDir.parent

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(if (req.save) R.string.fm_pick_title_save else R.string.fm_pick_title_load)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (canGoUp) {
                            currentDir = currentDir.parentFile ?: req.rootDir
                        } else {
                            writeResp(cancel = true)
                        }
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { writeResp(cancel = true) }) {
                        Text(stringResource(R.string.generic_cancel))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = currentDir.absolutePath,
                style = MaterialTheme.typography.bodySmall,
                color = fmSecondaryTextColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(dirs, key = { "d:" + it.absolutePath }) { dir ->
                    PickEntryRow(
                        iconRes = R.drawable.ic_folder_filled,
                        name = dir.name,
                        subtitle = null,
                        selected = false,
                        onClick = { currentDir = dir }
                    )
                }
                items(files, key = { "f:" + it.absolutePath }) { file ->
                    PickEntryRow(
                        iconRes = R.drawable.ic_description_outlined,
                        name = file.name,
                        subtitle = formatPickSize(file.length()),
                        selected = selected?.absolutePath == file.absolutePath,
                        onClick = { selected = file }
                    )
                }
                if (dirs.isEmpty() && files.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.fm_pick_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = fmSecondaryTextColor(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (req.save) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(stringResource(R.string.fm_pick_name_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = nameInput.isNotBlank() &&
                            !nameInput.contains('/') && !nameInput.contains('\\'),
                        onClick = {
                            var main = nameInput.trim()
                            // 玩家连后缀一起输入时剥掉，避免游戏补后缀后变成 xx.mclevel.mclevel
                            req.exts.firstOrNull()?.let { e ->
                                if (main.endsWith(".$e", ignoreCase = true)) {
                                    main = main.dropLast(e.length + 1)
                                }
                            }
                            if (main.isNotEmpty()) {
                                writeResp(
                                    cancel = false,
                                    dir = currentDir.absolutePath,
                                    name = main
                                )
                            }
                        }
                    ) {
                        Text(stringResource(R.string.fm_pick_confirm_save))
                    }
                } else {
                    Button(
                        enabled = selected != null,
                        onClick = {
                            val f = selected ?: return@Button
                            writeResp(
                                cancel = false,
                                dir = f.parentFile?.absolutePath ?: currentDir.absolutePath,
                                name = f.nameWithoutExtension,
                                file = f.name,
                                ext = f.extension.lowercase()
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.fm_pick_confirm_load))
                    }
                }
            }
        }
    }
}

@Composable
private fun PickEntryRow(
    iconRes: Int,
    name: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .let {
                if (selected) {
                    it.background(MaterialTheme.colorScheme.secondaryContainer)
                } else {
                    it
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = fmSecondaryTextColor()
            )
        }
    }
}

private fun formatPickSize(size: Long): String {
    return when {
        size >= 1024 * 1024 -> String.format("%.1f MB", size / 1048576.0)
        size >= 1024 -> String.format("%.1f KB", size / 1024.0)
        else -> "$size B"
    }
}

private const val DEFAULT_WORLD_NAME = "世界"
