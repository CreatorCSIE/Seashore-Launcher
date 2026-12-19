/*
 * Seashore Launcher PoC
 *
 * ★ PoC（老版本通道嫁接）：Seashore Renderer 注册件。
 * libss_gl4es.so = Krypton(NG-GL4ES) 基座 + C3F_V3F 步长修复的自家 fork，
 * 参数面与 NGGL4ESRenderer 全同（同源同 ABI），仅库名/名称/唯一标识不同。
 */

package com.movtery.zalithlauncher.game.renderer.renderers

import com.movtery.zalithlauncher.game.renderer.RendererInterface

object SSGL4ESRenderer : RendererInterface {
    // ★ 与 NGGL4ES 同走 opengles3 语义（POJAV_RENDERER 值决定原生侧 GL 路线，勿改）
    override fun getRendererId(): String = "opengles3"

    // ★ 唯一标识必须独立（配置持久化键）
    override fun getUniqueIdentifier(): String = "3f0a2b71-8c4d-4e9a-b6f2-71554ea01101"

    override fun getRendererName(): String = "Seashore Renderer"

    override fun getRendererSummary(): String? = "Krypton (NG-GL4ES) + C3F color fix"

    override fun getMaxMCVersion(): String = "26.3-snapshot-3"

    override fun getDisplayMaxMCVersion(): String = "26.2"

    override fun getRendererEnv(): Lazy<Map<String, String>> = lazy {
        buildMap {
            put("LIBGL_USE_MC_COLOR", "1")
            put("LIBGL_GL", "31")
            put("LIBGL_ES", "3")
            put("LIBGL_NORMALIZE", "1")
            put("LIBGL_NOERROR", "1")
        }
    }

    override fun getDlopenLibrary(): Lazy<List<String>> = lazy { emptyList() }

    override fun getRendererLibrary(): String = "libss_gl4es.so"
}
