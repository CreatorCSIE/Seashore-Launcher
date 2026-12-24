# 工单：Bug10 内置 MobileGlues × 0618 = GPU 对象泄漏 OOM（2026-12-24 立案）

- **状态**：[OPEN]（根因审计待开工：自编译插桩件路线）
- **来源**：原立于 `workorder-bug6-9-batch.md` 第二线盘查卷（2026-12-24），2026-12-25 移出成独立卷；渲染器矩阵/仓库版图/开线判据诸段仍留原卷。
- **取证件**：`research/renderer-matrix/meminfo-monitor.txt`、`rss-abtest.txt`、`logcat-mg0618`

## 立案与取证（2026-12-24 实机三轮）

- **表象纠偏**：用户报「native 级崩溃、启动器一同死、无日志」——实为 **lowmemorykiller SIGKILL**（无 hs_err/tombstone 的原因；SIGKILL 不走 JVM handler）。桌面重启=miui.home 同轮被 LMK 收割。证据：`22:34:04.9 lmkd Kill ':game' oom_adj 0 free 11938728kB`；
- **归因（dumpsys meminfo 三轮采样）**：失控科目=**GL mtrack**（2.8→4.6→9.8GB，+1.7GB/s），Native Heap/Java Heap/EGL mtrack 全平稳 ⇒ **GPU 侧对象（VBO/纹理/FBO）只借不还**，非 CPU 堆泄漏；
- **速率与形态**：游戏启动 ~10-21s 内 11GB+（≈28MB/帧@60fps 级）；先一峰回落（2.9→0.96GB）再失控；
- **A/B/C 隔离**（rss-abtest.txt）：
  - A：0618+MG+**SFPEW 关**（黑屏态）→ 照爆（10s，更快）⇒ **SFPEW 无罪**（黑屏期 GL 调用链照走）；
  - B=原复现×2（SFPEW 开）→ 同爆；
  - C：正常版本（a1.1.2_01/b1.7.3 类）+MG+SFPEW 开 → 1.05GB 平台稳 16s，缓爬至 1.3-1.57GB **带锯齿回落**，60s 存活 ⇒ 0618 专属高频放大路径 + MG 对 classic 族的**共性慢漏**（~百MB/min）；
- **泄漏主体**：MobileGlues 引擎本体；MG 已确认 LGPL-2.1 开源 ⇒ **根因审计走 clone MobileGlues 源码路线**（重点：infdev 独有用法对应的对象创建无销毁路径；候选面=显示列表重放/字体 atlas 重建/像素格式）；
- **SFPEW 定性再修正（12-24 二轮）**：早前「第三方预制 AAR，本仓无源」不准——SFPEW 同为 **MobileGL-Dev 官方仓**（github.com/MobileGL-Dev/SimpleFPEWrapper，C++，**LGPL-3.0**，活跃：HEAD `566fb5f` 12-05；文档站 docs-sfpew.mobilegl.top）；已 clone 至 `reference/SimpleFPEWrapper`。我方 `libs/SimpleFPEWrapper-release.aar` 内 .so 的 `sfpew*ForTest` 测试钩子在 upstream HEAD 源码存在 ⇒ AAR 系近期构建，非陈件；
- **内置代次运行时铁证 + 交互注记**：logcat-mg0618 L94 `SFPEW: backend "4.0.0 MobileGlues 2.0.1·Dev1"`——SFPEW 侧横幅实锤内置件=**2.0.1.Dev1**（VERSION_TYPE=DEVELOPMENT/DEV_NUMBER=1 窗口，即 c65cfb8→99c5dbf 区间，与 11-01 构建戳/审计基线自洽）；同行 `MG_MOBILEGLUES_VERSION probe returned -1; glMultiDrawArrays avoided`——SFPEW 探测 MG 版本失败 ⇒ 保守降级避开 glMultiDrawArrays（逐笔 unroll），**调用放大面**或参与 0618 高频泄漏速率，审计时列入嫌疑交互（probe 为何返回 -1 亦是独立小案）。

## C++ 静态审计第一轮（2026-12-24，`reference/MobileGlues`@2.0.1 线）

- **已排除**：①显示列表——`glNewList/glCallLists/glGenLists` 全系 stub（gl_stub.cpp L81-87），无重放路径，原候选①死；②即时模式——`glBegin/glVertex/glMatrixMode/glLoadIdentity` 亦全 stub（L61-110）⇒ SFPEW 关黑屏自洽，顶点绘制面无罪；③纹理层——`glGenTextures` 纯 pass-through（gl_native.cpp L71），`glTexImage2D/glTexSubImage2D` 只做 CPU 侧格式修正（texture.cpp L881-947/L1459-1481），无 GPU 对象churn；④EGL 层——`eglCreateWindowSurface/eglDestroySurface` 纯 pass-through（egl/egl.cpp L621-646），MG 内无 surface 重建；⑤`glClear`（黑屏态唯一确认高频实调用）干净（gl.cpp L158-186，ANGLE workaround 未启用）；
- **存活嫌疑**（均需高频触发）：buffer.cpp 虚拟化层（bind 惰性建 real buffer L505-543、map/orphan 记账 L1117）、transfer.cpp `copy_scratch_`（像素传输失败路径 L352-378）、multidraw.cpp SSBO「Reallocating rather than updating」（L1537-1564，但 SFPEW probe -1 已避开 multidraw，仅直调面存疑）、vertexattrib VAO 惰性创建；
- **量级反推**：28MB/帧 ≈ 1080p RGBA+depth 双缓冲 ≈ 25-28MB——**swapchain/窗口缓冲形态**，嫌疑一度指向 surface 逐帧重建，但 MG 层 pass-through 排除，若成立案发点在启动器 native（pojavexec/SDL/GLFW 的 resize 处理）×deawt 逐帧 setSize（Bug6 aw.run:544 铁证）联动——**跨层假说，待动态取证裁决**；
- **上游无同案**：MobileGlues 仓 issue 全量仅 2 条（#57 深度纹理 filter、#60 multidraw staging），无泄漏报告——本案新发现，定位后可上游报 issue；
- **决定性手段（待开工）**：出货件 `DEBUG=0`/`GLOBAL_DEBUG=0` 皆编译期常量（settings.cpp L15 / log.h L14），无运行时日志可捞 ⇒ **自编译插桩件**（LOG_CALLED_FUNCS 模式逐调用打点+`log_unique_function` 唯一函数账）装设备重跑 A/B 轮，拿调用频率分布直接点名泄漏路径；工具链本仓已备（NDK+CMake）。

## 内置件版本确认（2026-12-24 对账轮，含官方件比对修正）

设备实装 .so（sha `90358c4d…`/6168912B）＝ `ZalithLauncher/libs/MobileGlues-release.aar`（sha `826c3b1d…`，12-22 入库）内 arm64 件＝构建中间件，链路无漂移；与 `reference/zl2-poc` 的 AAR 逐字节同款。版本代次=**V2.0.1**（`.so` 内嵌 `MG_MOBILEGLUES_VERSION=2010`，AAR 四 ABI 构建戳 2026-11-01 13:23）——**但非官方 V2.0.1 发布件**：官方 `MobileGlues_2.0.1.apk`（md5 `456f4d67…` 校验过，tag 12-05）内 arm64 .so=6168656B/sha `806a3fb6…`，与内置件差 256B、cmp 差异 400 万+ 字节 ⇒ 内置件是 **2.0.1 版本窗口（bump 后、tag 前）的 master 构建，ZL2 自编译收编**（「自编译」定性维持）。版图修正：早前「上游无 Releases」仅对源码仓 `MobileGlues` 成立（确无 tag）；二进制发行在独立仓 **`MobileGlues-release`**（tag 序列 V1.3.x→V2.0.0→V2.0.1/V2.0.1.1，最新 2026-12-05；APK 构建源=`MobileGlues-plugin` Actions）；内置代次在最新线（2.0.1.1）前一档，算比较新。**审计基线锚定（用户指认 bump 起点 + API 提交史复核）**：2.0.1 窗口起点=`c65cfb8c`（8-28「bump to 2.0.1.Dev1」），窗口内 version.h 仅两改（c65cfb8→`99c5dbf6` 12-05 release）；构建戳 11-01 13:23(+08) 时 master HEAD=`0c27a3a8`（10-11，merge PR#62 clip_cull_distance），而 `99c5dbf6` 的 parent 恰=`0c27a3a8`——**内置件源码树＝官方 V2.0.1 源码树（仅差 version.h 一行），二进制差异纯系工具链/编译 flags**（除非 ZL2 有未公开 patch，待 fork 面排查）。推论：①泄漏属 2.0.1 源码线固有，升官方件无救；②审计基线直接钉 `99c5dbf6`（等价 `0c27a3a8`），clone 后 checkout 开审。

## 纪律与缓解

- **分诊纪律沉淀**：「崩得干净利落（秒死、无窗、无日志）」先查 lowmemorykiller 再疑信号/so——SIGKILL 与 native crash 用户侧不可区分；
- **临时缓解**（待定夺）：0618 版本面禁用/警告内置 MG；「全系能跑」表述在矩阵中降级为「短程能跑+慢漏」。
