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

package com.seashore.launcher.game.version.download

import android.content.Context
import com.seashore.launcher.R
import com.seashore.launcher.components.jre.ensureJnaNative
import com.seashore.launcher.coroutine.Task
import com.seashore.launcher.game.path.getGameHome
import com.seashore.launcher.game.versioninfo.LegacyArchive
import com.seashore.launcher.game.versioninfo.LmcGate
import com.seashore.launcher.game.versioninfo.models.GameManifest
import com.seashore.launcher.game.versioninfo.models.VersionManifest
import com.seashore.launcher.ui.androidText
import com.seashore.launcher.utils.file.formatFileSize
import com.seashore.launcher.utils.logging.Logger
import com.seashore.launcher.utils.string.getMessageOrToString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

private const val TAG = "MinecraftDownloader"

/** 单个安装流程的最大并发下载连接数 */
const val DEFAULT_DOWNLOAD_THREADS = 64

/**
 * Minecraft 安装器：装配版本 JSON、client jar、assets 与 libraries 的下载任务，
 * 并交由批量下载引擎执行
 * 分块并发、自动换源、失败整轮重试
 */
class MinecraftDownloader(
    private val context: Context,
    private val version: String,
    private val customName: String = version,
    private val gameHome: String = getGameHome(),
    private val downloader: BaseMinecraftDownloader = BaseMinecraftDownloader(gameHome),
    private val mode: DownloadMode = DownloadMode.DOWNLOAD,
    private val onCompletion: suspend (Task) -> Unit = {},
    private val onError: (message: String) -> Unit = {},
    private val onThrowable: ((throwable: Throwable) -> Unit)? = null,
    private val maxDownloadThreads: Int = DEFAULT_DOWNLOAD_THREADS,
    private val jnaManifestProvider: (() -> GameManifest)? = null
) {
    private var allDownloadTasks = mutableListOf<DownloadTask>()
    private val gameManifests = mutableListOf<GameManifest>()

    private fun <R> getTaskMessage(
        download: R,
        verify: R
    ): R =
        when (mode) {
            DownloadMode.DOWNLOAD -> download
            DownloadMode.VERIFY_AND_REPAIR -> verify
        }

    /**
     * 自定义 client 目录 ->client<-/versions/..
     */
    fun getDownloadTask(
        clientName: String = this.customName,
        clientVersionsDir: File = downloader.versionsTarget
    ): Task {
        return Task.runTask(
            id = DOWNLOADER_TAG,
            dispatcher = Dispatchers.Default,
            task = { task ->
                task.updateProgress(-1f)
                task.updateMessage(
                    getTaskMessage(androidText(R.string.minecraft_download_stat_download_task), null)
                )
                if (mode == DownloadMode.DOWNLOAD) {
                    progressNewDownloadTasks(clientName, clientVersionsDir)
                } else {
                    val jsonFile = downloader.getVersionJsonPath(customName).takeIf { it.canRead() } ?: throw IOException("Version $customName JSON file is unreadable.")
                    val jsonText = jsonFile.readText()
                    val gameManifest = jsonText.parseTo(GameManifest::class.java)
                    progressDownloadTasks(gameManifest, clientName)
                }

                if (allDownloadTasks.isNotEmpty()) {
                    task.runBatchDownloads(
                        tasks = allDownloadTasks,
                        maxConnections = maxDownloadThreads,
                        retryRounds = 1,
                        acceptFailure = ::acceptLmcFailure,
                        onSnapshot = { snapshot ->
                            task.updateSpeed(snapshot.speedBytesPerSec)
                            task.updateMessage(androidText(
                                getTaskMessage(R.string.minecraft_download_downloading_game_files, R.string.minecraft_download_verifying_and_repairing_files),
                                snapshot.downloadedFiles, snapshot.totalFiles,
                                formatFileSize(snapshot.downloadedBytes), formatFileSize(snapshot.totalBytes)
                            ))
                        }
                    )
                }
                task.updateMessage(androidText(R.string.launch_check_environment))
                val jnaManifests = jnaManifestProvider?.invoke()?.let(::listOf) ?: gameManifests
                try {
                    ensureJnaNative(jnaManifests)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.warning(TAG, "Failed to prepare JNA native, continuing without it", e)
                }
                //清除任务信息
                task.updateProgress(1f)
                task.updateMessage(null)

                onCompletion(task)
            },
            onError = { e ->
                Logger.error(TAG, "Failed to download Minecraft!", e)
                if (onThrowable != null) {
                    onThrowable(e)
                } else {
                    val message = when(e) {
                        is CancellationException -> return@runTask
                        is FileNotFoundException -> context.getString(R.string.minecraft_download_failed_notfound)
                        else -> e.getMessageOrToString()
                    }
                    onError(message)
                }
            }
        )
    }

    /**
     * ★Seashore 批 C：预合成 GameManifest 的直接下载入口（老版本安装通道，案卷 §8.11-4 小重构注）。
     * 与 [getDownloadTask] 共享批量下载面，但跳过 manifest 查询/json 落盘——
     * json 由调用方在清理临时目录之后（即 provider 执行时）合成写入，manifest 经 provider 传入。
     */
    fun getDownloadTaskForManifest(
        gameManifestProvider: suspend () -> GameManifest,
        clientName: String,
        clientVersionsDir: File
    ): Task {
        return Task.runTask(
            id = DOWNLOADER_TAG,
            dispatcher = Dispatchers.Default,
            task = { task ->
                task.updateProgress(-1f)
                task.updateMessage(androidText(R.string.minecraft_download_stat_download_task))
                progressDownloadTasks(gameManifestProvider(), clientName, clientVersionsDir)
                appendJarSchemeCandidates(clientName, clientVersionsDir)

                if (allDownloadTasks.isNotEmpty()) {
                    task.runBatchDownloads(
                        tasks = allDownloadTasks,
                        maxConnections = maxDownloadThreads,
                        retryRounds = 1,
                        acceptFailure = ::acceptLmcFailure,
                        onSnapshot = { snapshot ->
                            task.updateSpeed(snapshot.speedBytesPerSec)
                            task.updateMessage(androidText(
                                R.string.minecraft_download_downloading_game_files,
                                snapshot.downloadedFiles, snapshot.totalFiles,
                                formatFileSize(snapshot.downloadedBytes), formatFileSize(snapshot.totalBytes)
                            ))
                        }
                    )
                }
                task.updateProgress(1f)
                task.updateMessage(null)

                onCompletion(task)
            },
            onError = { e ->
                Logger.error(TAG, "Failed to download legacy Minecraft!", e)
                if (onThrowable != null) {
                    onThrowable(e)
                } else {
                    val message = when (e) {
                        is CancellationException -> return@runTask
                        is FileNotFoundException -> context.getString(R.string.minecraft_download_failed_notfound)
                        else -> e.getMessageOrToString()
                    }
                    onError(message)
                }
            }
        )
    }

    /**
     * ★QCL 过程纪律移植（案卷 §8.11）：Betacraft 自有 jar 常为 http 直链且海外站点可达性不稳，
     * 给客户端 jar 下载任务补 http/https 双候选源轮转（ZL2 批量引擎按候选序自动换源）。
     */
    private fun appendJarSchemeCandidates(clientName: String, clientVersionsDir: File) {
        val jarPath = downloader.getVersionJarPath(clientName, clientVersionsDir).absolutePath
        val index = allDownloadTasks.indexOfFirst { it.targetFile.absolutePath == jarPath }
        if (index < 0) return

        val task = allDownloadTasks[index]
        val extra = task.urls.flatMap { url ->
            when {
                url.startsWith("https://") -> listOf(url.replaceFirst("https://", "http://"))
                url.startsWith("http://") -> listOf(url.replaceFirst("http://", "https://"))
                else -> emptyList()
            }
        }
        allDownloadTasks[index] = DownloadTask(
            urls = (task.urls + extra).distinct(),
            verifyIntegrity = true,
            targetFile = task.targetFile,
            sha1 = task.sha1,
            size = task.size,
            isDownloadable = task.isDownloadable
        )
    }

    /**
     * 仅将 Jar、Json 文件安装到自定义版本目录中
     */
    private suspend fun progressNewDownloadTasks(
        clientName: String,
        clientVersionsDir: File
    ) {
        val gameManifest = downloader.findVersion(this.version)?.let {
            downloader.createVersionJson(it, clientName, clientVersionsDir)
        } ?: throw IllegalArgumentException("Version not found: $version")

        commonScheduleDownloads(gameManifest, null, clientName, clientVersionsDir)
    }

    private suspend fun progressDownloadTasks(
        gameManifest: GameManifest,
        clientName: String,
        clientVersionsDir: File = downloader.versionsTarget
    ) {
        val inheritsFrom = downloader.takeIf {
            gameManifest.inheritsFrom != null
        }?.findVersion(gameManifest.inheritsFrom)

        //优先尝试解析原版
        inheritsFrom?.let {
            downloader.createVersionJson(it)
        }?.let { gameManifest1 ->
            progressDownloadTasks(gameManifest1, gameManifest.inheritsFrom)
        }

        commonScheduleDownloads(
            gameManifest = gameManifest,
            inheritsFrom = inheritsFrom,
            clientName = clientName,
            clientVersionsDir = clientVersionsDir
        )
    }

    private suspend fun commonScheduleDownloads(
        gameManifest: GameManifest,
        inheritsFrom: VersionManifest.Version? = null,
        clientName: String,
        clientVersionsDir: File
    ) {
        val assetsIndex = downloader.createAssetIndex(downloader.assetIndexTarget, gameManifest)

        downloader.loadClientJarDownload(
            gameManifest = gameManifest,
            clientName = clientName,
            mcFolder = clientVersionsDir,
            scheduleDownload = { urls, hash, targetFile, size ->
                scheduleDownload(urls, hash, targetFile, size)
            },
            scheduleCopy = { targetFile ->
                inheritsFrom?.let { inheritsFrom ->
                    val inheritsJar = downloader.getVersionJarPath(inheritsFrom.id)

                    allDownloadTasks.find {
                        it.targetFile.absolutePath == inheritsJar.absolutePath
                    }?.let { task ->
                        task.fileDownloadedTask = {
                            if (!targetFile.exists() && inheritsJar.exists()) {
                                inheritsJar.copyTo(targetFile, overwrite = true)
                                Logger.info(TAG, "Copied ${inheritsJar.absolutePath} to ${targetFile.absolutePath}")
                            }
                        }
                    }
                }
            }
        )
        downloader.loadAssetsDownload(assetsIndex) { urls, hash, targetFile, size ->
            scheduleDownload(urls, hash, targetFile, size)
        }
        // ★Seashore 批 E 五轮（案 F）：LMC json 豁免注入须在库枚举之前——
        // 条目进 gameManifest 后由 loadLibraryDownloads 走标准枚举下载
        ensureLmcEntry(gameManifest, clientName, clientVersionsDir)
        downloader.loadLibraryDownloads(gameManifest) { urls, hash, targetFile, size, isDownloadable ->
            scheduleDownload(urls, hash, targetFile, size, isDownloadable)
        }
        gameManifests += gameManifest
    }

    /**
     * ★Seashore 批 E 五轮（案卷 §8.9，方案 F=legacyfix 豁免同构）：lmc 构件注入版本 json。
     *
     * 取代四轮前的自建下载任务：条目落盘 json 后，安装枚举与启动 VERIFY_AND_REPAIR 校验链
     * 天然覆盖 → 缺件自愈免重装（旧 json 下次校验期自动补条目）。classpath 卫生改由
     * filterLibrary 按坐标剔除保证；下载失败经 acceptFailure 宽容，不阻断启动（fail-open）。
     * ★不再按设置档位门控：json 是装机期静态事实，OFF 语义收窄为「启动参数零痕迹」。
     */
    private suspend fun ensureLmcEntry(
        gameManifest: GameManifest,
        clientName: String,
        clientVersionsDir: File
    ) {
        // 附加产品 json（Forge 等）只继承不注入，基版本 json 自带条目
        if (gameManifest.inheritsFrom != null) return
        if (!LmcGate.supports(gameManifest.id, gameManifest.type)) return
        val lmc = LegacyArchive.lmcArtifact() ?: return
        val relPath = LmcGate.poolPathOf(lmc) ?: run {
            Logger.warning(TAG, "LMC artifact name malformed: ${lmc.name}")
            return
        }

        val libs = gameManifest.libraries
        if (libs == null) {
            gameManifest.libraries = mutableListOf(newLmcLibrary(lmc, relPath))
        } else if (libs.none { it.name == lmc.name }) {
            @Suppress("UNCHECKED_CAST")
            val mutable = libs as? MutableList<GameManifest.Library>
            if (mutable != null) {
                mutable.add(newLmcLibrary(lmc, relPath))
            } else {
                gameManifest.libraries = libs + newLmcLibrary(lmc, relPath)
            }
        }

        val jsonFile = downloader.getVersionJsonPath(clientName, clientVersionsDir)
        if (!jsonFile.isFile) return
        val text = jsonFile.readText()
        if (text.contains(lmc.name)) return
        // 字符串级注入（非 Gson 回写）：getAssetIndex 是合成 getter，回写会污染资产面
        val entryJson = "{\"downloads\":{\"artifact\":{\"path\":\"$relPath\"," +
            "\"sha1\":\"${lmc.sha1.orEmpty()}\",\"size\":${lmc.size ?: 0L}," +
            "\"url\":\"${lmc.url}\"}},\"name\":\"${lmc.name}\"},"
        val match = Regex("(\"libraries\"\\s*:\\s*\\[)").find(text) ?: return
        val replaced = text.replaceRange(match.range.last + 1, match.range.last + 1, entryJson)
        if (replaced != text) {
            jsonFile.writeText(replaced)
            Logger.info(TAG, "LMC library entry injected into ${jsonFile.name}")
        }
    }

    private fun newLmcLibrary(
        lmc: LegacyArchive.LegacyFixArtifact,
        relPath: String
    ): GameManifest.Library = GameManifest.Library().apply {
        name = lmc.name
        downloads = GameManifest.DownloadsX().apply {
            artifact = GameManifest.Artifact().apply {
                path = relPath
                sha1 = lmc.sha1
                size = lmc.size ?: 0L
                url = lmc.url
            }
        }
    }

    /**
     * ★五轮（案 F）：LMC 构件下载失败宽容——汉化缺失不阻断安装/启动（fail-open），
     * 下次校验链自动重试；路径特征匹配（不依赖烘焙表加载态）。
     */
    private fun acceptLmcFailure(task: DownloadTask, error: Throwable): Boolean {
        if (!task.targetFile.invariantSeparatorsPath.contains("/com/legacymc/l10n-agent/")) return false
        Logger.warning(TAG, "LMC agent download failed; localization stays off until next repair pass", error)
        return true
    }

    /**
     * 提交计划下载
     */
    private fun scheduleDownload(urls: List<String>, sha1: String?, targetFile: File, size: Long, isDownloadable: Boolean = true) {
        allDownloadTasks.add(
            DownloadTask(
                urls = urls,
                verifyIntegrity = true,
                targetFile = targetFile,
                sha1 = sha1,
                size = size,
                isDownloadable = isDownloadable
            )
        )
    }
}
