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

package com.seashore.launcher.filemanager

import android.content.Context
import android.content.Intent
import com.seashore.launcher.filemanager.ui.FileManagerActivity

/**
 * 文件管理器启动接口
 */
object FileManagerLauncher {
    /**
     * “可访问范围目录”绝对路径
     */
    const val EXTRA_ROOT_PATH = "fm.extra.ROOT_PATH"
    /**
     * “当前访问目录”，需位于“可访问范围目录”之下
     */
    const val EXTRA_CURRENT_PATH = "fm.extra.CURRENT_PATH"
    /**
     * 日志根目录
     */
    const val EXTRA_LOGS_DIR = "fm.extra.LOGS_DIR"

    /* ★批 D：存读档挑选模式（信箱协议，见 PickWatcher / FmPickScreen） */
    /** 请求 id（对应信箱 req-<id>.properties）；存在即进入挑选模式 */
    const val EXTRA_PICK_REQ_ID = "fm.extra.PICK_REQ_ID"
    /** 信箱目录绝对路径 */
    const val EXTRA_PICK_BOX = "fm.extra.PICK_BOX"
    /** 是否保存模式（"1"=保存，"0"=读取） */
    const val EXTRA_PICK_SAVE = "fm.extra.PICK_SAVE"
    /** 匹配后缀，逗号分隔（不含点） */
    const val EXTRA_PICK_EXTS = "fm.extra.PICK_EXTS"

    /**
     * 启动文件管理器
     * @param rootPath “可访问范围目录”绝对路径
     * @param currentPath “当前访问目录”，非法时回退根目录
     * @param logsDir 日志根目录
     */
    fun launch(
        context: Context,
        rootPath: String,
        currentPath: String? = null,
        logsDir: String? = null
    ) {
        require(rootPath.isNotBlank()) { "rootPath must not be blank" }

        val intent = Intent(context, FileManagerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_ROOT_PATH, rootPath)
            currentPath?.let { putExtra(EXTRA_CURRENT_PATH, it) }
            logsDir?.let { putExtra(EXTRA_LOGS_DIR, it) }
        }
        context.startActivity(intent)
    }

    /**
     * ★批 D：以存读档挑选模式启动文件管理器
     * @param rootPath 可浏览上限目录（游戏目录）
     * @param currentPath 起始目录（游戏 FileDialog 的目录）
     * @param boxPath 信箱目录绝对路径
     * @param reqId 本次请求 id
     * @param save true=保存（选目录+主名）；false=读取（选存档文件）
     * @param exts 匹配后缀，逗号分隔（不含点），空=不过滤
     */
    fun launchPick(
        context: Context,
        rootPath: String,
        currentPath: String,
        boxPath: String,
        reqId: String,
        save: Boolean,
        exts: String
    ) {
        val intent = Intent(context, FileManagerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_ROOT_PATH, rootPath)
            putExtra(EXTRA_CURRENT_PATH, currentPath)
            putExtra(EXTRA_PICK_REQ_ID, reqId)
            putExtra(EXTRA_PICK_BOX, boxPath)
            putExtra(EXTRA_PICK_SAVE, if (save) "1" else "0")
            putExtra(EXTRA_PICK_EXTS, exts)
        }
        context.startActivity(intent)
    }
}