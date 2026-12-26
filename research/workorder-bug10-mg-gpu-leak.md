# 工单：Bug10 内置 MobileGlues × 0618 = GPU 对象泄漏 OOM（2026-12-24 立案）

- **状态**：[取证收官+开关定位+修复件定稿（run1-21c×S1 系列）] —— **S1 异步退休件 N=64 定稿（真机二分：64 存活/256/1024 爆死，最小有效节奏下界 400-1300/s，见文末 S1 节）**；泄漏锁定 libGLES_mali.so 内部；触发=SFPEW 绘制流活跃×0618 数据形态，与上传方式/ring 尺寸/BaseVertex/查询/帧率/光栅输出（run15 cull-all 照爆）**全解耦**；ANGLE=1 平稳（run12）实锤 Mali GLES 直通专属；版本下界 0207→0212（B 轮 perf 形态=下界即泄漏形态，run17-19）；MG 桌面侧调用三层对照亦全解耦（run20）；**run21 fence 注入定罪「同步对象在场=触发开关」（2/2 存活 vs 对照 28s 死）**——规避方案验证成立（暴力版低性能，正确形态=异步退休）；总结报告 `research/report-bug10-mali-sfpew-leak.md`（内部版，暂不上游）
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
- **泄漏主体**：~~MobileGlues 引擎本体~~ **（12-26 终审改判：泄漏主体=Mali 闭源驱动内部，MG 仅为触发流形态的一方，见文末「终审定性」节；源码审计路线降级）**；
- **SFPEW 定性再修正（12-24 二轮）**：早前「第三方预制 AAR，本仓无源」不准——SFPEW 同为 **MobileGL-Dev 官方仓**（github.com/MobileGL-Dev/SimpleFPEWrapper，C++，**LGPL-3.0**，活跃：HEAD `566fb5f` 12-05；文档站 docs-sfpew.mobilegl.top）；已 clone 至 `reference/SimpleFPEWrapper`。我方 `libs/SimpleFPEWrapper-release.aar` 内 .so 的 `sfpew*ForTest` 测试钩子在 upstream HEAD 源码存在 ⇒ AAR 系近期构建，非陈件；
- **内置代次运行时铁证 + 交互注记**：logcat-mg0618 L94 `SFPEW: backend "4.0.0 MobileGlues 2.0.1·Dev1"`——SFPEW 侧横幅实锤内置件=**2.0.1.Dev1**（VERSION_TYPE=DEVELOPMENT/DEV_NUMBER=1 窗口，即 c65cfb8→99c5dbf 区间，与 11-01 构建戳/审计基线自洽）；同行 `MG_MOBILEGLUES_VERSION probe returned -1; glMultiDrawArrays avoided`——SFPEW 探测 MG 版本失败 ⇒ 保守降级避开 glMultiDrawArrays（逐笔 unroll），**调用放大面**或参与 0618 高频泄漏速率，审计时列入嫌疑交互（probe 为何返回 -1 亦是独立小案。**probe 小案数据点（2026-12-25 gui.png 案副产）**：插件态 ANGLE-on probe=0（官方件未向 probe shader 注入宏）、ANGLE-off probe=-1（与内置同形）——三态皆避开 multidraw，本卷「multidraw 调用放大参与泄漏」嫌疑面在默认配置下不存在，活跃的是 unroll 逐笔路径本身，审计重心转移）。

## C++ 静态审计第一轮（2026-12-24，`reference/MobileGlues`@2.0.1 线）

- **已排除**：①显示列表——`glNewList/glCallLists/glGenLists` 全系 stub（gl_stub.cpp L81-87），无重放路径，原候选①死；②即时模式——`glBegin/glVertex/glMatrixMode/glLoadIdentity` 亦全 stub（L61-110）⇒ SFPEW 关黑屏自洽，顶点绘制面无罪；③纹理层——`glGenTextures` 纯 pass-through（gl_native.cpp L71），`glTexImage2D/glTexSubImage2D` 只做 CPU 侧格式修正（texture.cpp L881-947/L1459-1481），无 GPU 对象churn；④EGL 层——`eglCreateWindowSurface/eglDestroySurface` 纯 pass-through（egl/egl.cpp L621-646），MG 内无 surface 重建；⑤`glClear`（黑屏态唯一确认高频实调用）干净（gl.cpp L158-186，ANGLE workaround 未启用）；
- **存活嫌疑**（均需高频触发）：buffer.cpp 虚拟化层（bind 惰性建 real buffer L505-543、map/orphan 记账 L1117）、transfer.cpp `copy_scratch_`（像素传输失败路径 L352-378）、multidraw.cpp SSBO「Reallocating rather than updating」（L1537-1564，但 SFPEW probe -1 已避开 multidraw，仅直调面存疑）、vertexattrib VAO 惰性创建；
- **量级反推**：28MB/帧 ≈ 1080p RGBA+depth 双缓冲 ≈ 25-28MB——**swapchain/窗口缓冲形态**，嫌疑一度指向 surface 逐帧重建，但 MG 层 pass-through 排除，若成立案发点在启动器 native（pojavexec/SDL/GLFW 的 resize 处理）×deawt 逐帧 setSize（Bug6 aw.run:544 铁证）联动——**跨层假说，待动态取证裁决**；
- **上游无同案**：MobileGlues 仓 issue 全量仅 2 条（#57 深度纹理 filter、#60 multidraw staging），无泄漏报告——本案新发现，定位后可上游报 issue；
- **决定性手段（待开工）**：出货件 `DEBUG=0`/`GLOBAL_DEBUG=0` 皆编译期常量（settings.cpp L15 / log.h L14），无运行时日志可捞 ⇒ **自编译插桩件**（LOG_CALLED_FUNCS 模式逐调用打点+`log_unique_function` 唯一函数账）装设备重跑 A/B 轮，拿调用频率分布直接点名泄漏路径；工具链本仓已备（NDK+CMake）。

## 内置件版本确认（2026-12-24 对账轮，含官方件比对修正）

设备实装 .so（sha `90358c4d…`/6168912B）＝ `ZalithLauncher/libs/MobileGlues-release.aar`（sha `826c3b1d…`，12-22 入库）内 arm64 件＝构建中间件，链路无漂移；与 `reference/zl2-poc` 的 AAR 逐字节同款。版本代次=**V2.0.1**（`.so` 内嵌 `MG_MOBILEGLUES_VERSION=2010`，AAR 四 ABI 构建戳 2026-11-01 13:23）——**但非官方 V2.0.1 发布件**：官方 `MobileGlues_2.0.1.apk`（md5 `456f4d67…` 校验过，tag 12-05）内 arm64 .so=6168656B/sha `806a3fb6…`，与内置件差 256B、cmp 差异 400 万+ 字节 ⇒ 内置件是 **2.0.1 版本窗口（bump 后、tag 前）的 master 构建，ZL2 自编译收编**（「自编译」定性维持）。版图修正：早前「上游无 Releases」仅对源码仓 `MobileGlues` 成立（确无 tag）；二进制发行在独立仓 **`MobileGlues-release`**（tag 序列 V1.3.x→V2.0.0→V2.0.1/V2.0.1.1，最新 2026-12-05；APK 构建源=`MobileGlues-plugin` Actions）；内置代次在最新线（2.0.1.1）前一档，算比较新。**审计基线锚定（用户指认 bump 起点 + API 提交史复核）**：2.0.1 窗口起点=`c65cfb8c`（8-28「bump to 2.0.1.Dev1」），窗口内 version.h 仅两改（c65cfb8→`99c5dbf6` 12-05 release）；构建戳 11-01 13:23(+08) 时 master HEAD=`0c27a3a8`（10-11，merge PR#62 clip_cull_distance），而 `99c5dbf6` 的 parent 恰=`0c27a3a8`——**内置件源码树＝官方 V2.0.1 源码树（仅差 version.h 一行），二进制差异纯系工具链/编译 flags**（除非 ZL2 有未公开 patch，待 fork 面排查）。推论：①泄漏属 2.0.1 源码线固有，升官方件无救；②审计基线直接钉 `99c5dbf6`（等价 `0c27a3a8`），clone 后 checkout 开审。

## 现场还原记录（2026-12-25 run20 后）

- **SFPEW 源树**：init.cpp ★run17 perf setenv 已摘，工作区回到干净 `566fb5f`（grep ★ 零残留）；run7-15 六处实验补丁保留于 `stash@{0}`（"run7-15 experiment patches"，实验档案性质，勿直接 pop 出货）；
- **启动器 APK（SFPEW 换回正式件）**：python zipfile 换回 AAR 原 arm64 .so（5889728）→ zipalign → debug 重签 → `install -r` 成功；装机校验 `$P/lib/arm64/libSimpleFPEWrapper.so`=5889728 ✓；首打失败注记：重打包须保 `resources.arsc` STORED（R+ 硬要求），已按原压缩方式重打通过；`ZalithLauncher/build/outputs/.../SeashoreLauncher-Debug-0.1.0.apk` 脏件已被 restored 件覆盖，`build-sfpew-exp/launcher-sfpew-restored.apk` 留档；
- **0618 options.txt**：fancyGraphics 已回写 `true`（run16 债清；其余版本 false 为游戏默认态未动）；
- **MG 插件**：trap2 卸载成功（与官方件签名不兼容，`install -r` 报 INSTALL_FAILED_UPDATE_INCOMPATIBLE）；官方 2.0.1.1 走 MIUI 风控绕行——推 `/sdcard/Download/MobileGlues-2.0.1.1.apk` 手机手点安装，**已装成**（`pm path` 出包、versionName=2.0.1.1 ✓）；插件卸载致 config（enableANGLE 等）复位官方默认，本卷 run12 的 ANGLE 试验态一并清零；
- **采集网拆除**：后台 logcat（uhznmumiap）断流 exit 255、GL 采样循环（ytlmrktxsu）已 StopCommand；run19-logcat.txt 仅存系统噪声段，无证据价值可弃。

## 纪律与缓解

- **分诊纪律沉淀**：「崩得干净利落（秒死、无窗、无日志）」先查 lowmemorykiller 再疑信号/so——SIGKILL 与 native crash 用户侧不可区分；
- **临时缓解**（**2026-12-26 已拍板升级**）：不止 0618 版本面禁用/警告——**MG 整线降为参考件**（S2 证明性能面亦无解后用户改判，详见 `workorder-renderer-line2.md` 文末「MG 整线降为参考件」节）；「全系能跑」表述作废，矩阵/README 清查改写列入该节遗留科目。

## 动态插桩取证轮（2026-12-25，自编译插桩件 run1-run6）

- **插桩件工程**：源树=`reference/MobileGlues` HEAD `e341beb`（审计基线 `99c5dbf6` 后两 PR，含 PR#71）；`GLOBAL_DEBUG=1`；**工具链修正**：源码用 `<format>`/`std::regex::multiline` ⇒ 需 NDK ≥r26（实测 27.2 通过；ZL2 内置件 25.2 能编过暗示其源码树与上游 HEAD 存在微差，纳入 fork 面排查）；配套改动：multidraw 两处 `abort()` 摘除、texture.cpp 补 `<array>`、两处死 `<format>` 摘除、vk_video 头拷入；打包=python zipfile 替换官方 2.0.1.1 插件 APK 内 arm64 .so → zipalign → debug 重签（MIUI USB 安装风控期间走手机文件管理器安装）；
- **陈列**（均为插件态 enableANGLE=0 后测，排除 ANGLE 变量）：
  | 轮 | 配置 | 存亡 | 症状 |
  |---|---|---|---|
  | run1 | 0618×SFPEW开 | 41.2s 被 LMK 杀，RSS 12.1GB | 358K draws/3394 clears；内部分配面无 churn |
  | run2 | 同上 | 33.9s 杀，11.3GB | 帧率÷3.3 泱漏速率不变（≈200-330MB/s）⇒ 不挂帧不挂画 |
  | run3(trap1) | 同上 | 26.0s 杀，12.25GB | **内部 GLES 表钓子全部：全程 GPU 对象分配≈80MB**（3 genBuffers、1×64MB COPY_WRITE staging、1×16MB persistent map(acc=0xc2 PERSISTENT|FLUSH_EXPLICIT|WRITE)、7 纹理 860KB） |
  | run4 | 0618×**SFPEW关** | **24s 全程 72MB 平稳** | 最小 present 路径（clear+swap+状态）完全无罪 |
  | run5 | **a1.1.2×SFPEW开** | **100s+ 全程 72MB 平稳** | 插件态无「共性慢漏」——原 test C 现象为内置件专属（疑=ANGLE 路径，内置默认 enableANGLE=true） |
  | run6(trap2) | 0618×SFPEW开 | 63.7s 杀，12.24GB | 297K draws/1073 swaps；**glFlushMappedBufferRange=0、glMemoryBarrier=0**，钓子总记 67MB |
| run7(nopersistent) | 0618×SFPEW开×**persistent ring 强制关**（SFPEW@566fb5f 重编，drawing1x L216 `if(false)` 走 orphan 回退） | ~1min 杀，12.17GB | **照爆** ⇒ PERSISTENT 映射形态出局 |
| run8/9(subdata) | 0618×SFPEW开×**orphan 也去**（固定 16MB/4MB buffer+SubData 游标+圈界 glFinish） | run9 32s 杀，12.35GB | **照爆** ⇒ orphan churn 出局；trap 参数行：27285 笔全 count=6/type=5123(ushort)，12.8K 次 glGetIntegerv(ARRAY_BUFFER_BINDING) |
| run10(nobv) | 0618×SFPEW开×SubData×**BaseVertex 三处全改普通 DrawElements** | ~33s 杀，12.27GB | **照爆**（画面仅字渲染花）⇒ BaseVertex 形态出局；draws 64869=run9×2.4 而漏速不变 ⇒ **非逐笔，速率饱和** |
| run11(noquery) | 0618×SFPEW开×SubData×无BV×**ARRAY_BUFFER_BINDING 查询 3 处 no-op** | 29s 杀，12.20GB | **照爆**（查询 103 次，补丁生效）⇒ 同步查询假说死 |
- **判决**：12GB 级 GPU 内存在 MG 全部 GL+EGL 可见接口上 **零对应物** ⇒ 泄漏完全发生在 **libGLES_mali.so 驱动内部**，触发噪声=SFPEW 绘制链×0618 数据形态；
- **首要假说（驱动侧）**：SFPEW 的 16MB ring 用 **PERSISTENT|FLUSH_EXPLICIT** 映射但 **从不调 flush 段**（run6 铁证）——数据照旧有效说明 Mali 在做**隐式全量同步/拷贝**（每次绘制引用 ring 时按内部策略复制段落，旧段挂账不回收）⇒ 泄漏量 ∝ ring 吞吐量，0618 装载期（整列巨型 list 编译+infdev 随机刻重建）吞吐爆表 ↔ 「世界未上屏已开漏」用户观测吻合；
- **缓解实验（下一步）**：SFPEW 源在手（reference/SimpleFPEWrapper，LGPL-3.0）——改 ring 映射旗标（去 PERSISTENT/FLUSH_EXPLICIT，改普通 orphan 上传或补 flush 段）重编 AAR 装机复测 0618：若泄漏消失→假说实锤，且修复在我们自己手上（SFPEW 改法），同时拿 run1-run6 数据上游双报告（MobileGL-Dev：SFPEW 旗标建议 + Mali 隐式同步泄漏案）；
- **缓解实验结果（run7，2026-12-25 深夜）**：SFPEW 源编链跑通——NDK 27.2 直编（`-DSFPEW_LTO=OFF`，子模块 glslang/SPIRV-Cross/glm/googletest 需 init，CMake configure 引用 googletest）；基线件导出表 848⊇现 AAR 841（零缺失，同源实锤，strip 后 6.46MB vs AAR 5.89MB）；实验件=drawing1x.cpp L216 加 `false &&` 强制 ring 走 glBufferData(STREAM_DRAW) orphan 回退（全链唯一 PERSISTENT 映射面，texture_image 诸 map 皆普通只读）；装机=替换启动器 debug APK 内 arm64 .so → zipalign → `ZalithLauncher/zalith_launcher_debug.jks` 重签（口令在 ZalithLauncher/gradle.properties，证书 8adad0d5 与装机件一致，`adb install -r` 保数据成功，MIUI USB 风控已解）；设备侧校验=解压 .so 尺寸 6461104=实验件。
  - **判决**：orphan 回退路径**照爆**（~1min 12.17GB，LMK）⇒ 「Mali 对 PERSISTENT|COHERENT map 隐式同步/拷贝挂账」首要假说**死**；触发形态收敛为 **SFPEW 的上传+绘制 API 流本身**（run4 SFPEW 关=平稳；run5 同链×a1.1.2=平稳 ⇒ 必要非充分，×0618 数据形态才引爆）；
  - **剩余二分候选**（SFPEW 侧继续可控）：①glBufferData orphan churn（固定 buffer+SubData 实验）；②draw 形态（VAO/attrib 状态流）；③shader program 面（FFP→ESSL 程序生成）；
  - **run8-11 总判决（触发形态收敛完毕）**：泄漏速率恒定 ~350-420MB/s，与上传方式（persistent/orphan/subdata）、绘制形态（BaseVertex/普通）、绘制计数（27K↔65K）、同步查询有无、帧率（run2 ÷3.3）**全解耦**；唯二必要条件=SFPEW 绘制流活跃（run4 关=零漏）×0618 数据形态（run5 a1.1.2=零漏）⇒ 定性为 **Mali 驱动 GPU 吞吐限流的内部分配挂账**（tiler heap/命令 chunk 类），API 侧二分到头；Gen/Delete 配平表干净（纹理 15/1、buffer 12、shader 29/15）再证无 API 对应物。
  - **零构建交叉实验（下一步）**：①渲染距离最低档跑 0618——漏速若随距离缩放 ⇒ 几何/overdraw 吞吐假说实锤；②enableANGLE=1 跑 0618——若平稳 ⇒ Mali 专属+用户缓解路线（注意 gui.png 案 ANGLE 副作用）。
  - **上游报告素材修正**：撤回「SFPEW 旗标建议」，改报「Mali×SFPEW 绘制链泄漏」四变量矩阵（run1 爆/run4 关=稳/run5 正常版=稳/run7 orphan=爆）+GL 接口零对应物铁证（run3/6 钓子总账 80MB vs 12GB）。
- **原卷结论修正**：①「正常版本+MG 共性慢漏」限内置件（ANGLE 路径嫌疑），插件态 a1.1.2 无漏；②「A 轮 SFPEW 关照爆」为内置件环境，插件态 SFPEW 关=平稳 ⇒ 内置/插件两条漏源分岗（ANGLE 内部池 vs SFPEW 绘制链）；③跨层 swapchain 假说死（无 surface 重建、无 gralloc 对应物，本轮再证）；④probe -1 小案维持独立。

## SFPEW 形态二分轮二 + 交叉实验（run12-run15，2026-12-25 深夜）

  | 轮 | 配置 | 存亡 | 症状/判决 |
  |---|---|---|---|
  | run12(ANGLE=1) | 0618×SFPEW开×插件 config enableANGLE=1（零构建，run11 件） | **108s+ 存活** | GL 平稳锯齿 470-640MB ⇒ **Mali GLES 直通路径专属**实锤；但 FPS=2 画面花（ANGLE×MG×0618 副作用，gui.png 案同源）⇒ 缓解路线理论存在、实际不可用；测毕 config 已复位 0 |
  | run13 | run12 后复位确认轮 | — | 无独立结论 |
  | run14(smallring) | 0618×SFPEW开×ring 缩至 1MB/256KB（drawing1x 常量改） | ~30s 杀，10.7GB | **照爆** ⇒ ring 尺寸假说死；trap 累计上传总字节仅 ~65MB ≠ 10.7GB 漏量 ⇒ 「驱动按引用字节拷贝挂账」假说死 |
  | run15(cull-all) | 0618×SFPEW开×**init.cpp trampoline**：每次 backend draw 前 glEnable(GL_CULL_FACE)+glCullFace(GL_FRONT_AND_BACK)，光栅输出归零 | 28s 杀，12.28GB（LMK free 12279220kB） | **照爆**（画面全黑=trampoline 生效旁证；trap 校验 glEnable 33967≈draws 33833、glCullFace 参数行 33853、横幅 built 23:00:33）⇒ **tiler/光栅侧出局**，泄漏在命令流/顶点处理侧或驱动定时挂账 |
- **run12-15 总判决**：API 形态面（上传方式、ring 尺寸、BaseVertex、同步查询、绘制计数、帧率、光栅输出）二分到头，全变量解耦 + 漏速恒定 ~300-430MB/s（∝时间而非∝调用量）⇒ Mali 驱动内部按「SFPEW×0618 流形态存在」这一条件恒定挂账分配，无 API 对应物；剩余 SFPEW 侧候选（bind 频率/单 VAO 常驻）预期收益低，**转上游报告收尾**；
- **出货警示**：`reference/SimpleFPEWrapper` 源树现存 6 处★实验标记（run7/8/10/11/14/15，涉 drawing1x.cpp/draw_now.cpp/vertexpointer.cpp/fpe.hpp/init.cpp），**实验件严禁出货**——正式 AAR 需还原干净源树重编，或按报告结论走正式修复。

## 版本下界 + perf 计数器形态对照（run16-run18，2026-12-25 深夜）

- **run16(fast 云)**：baseline 件（官方 10-31 构建）× 0618 × fancyGraphics=false（设备 options.txt 已改，run16 后未回写=游戏被杀）→ **23:23:21 照爆 12.2GB** ⇒ **TexGen 云路径无罪**；0618↔0624 全树 GL API 面 diff 仅剩 glTexGen/glActiveTexture/云（死）+glGetInteger（启动一次性探针）——**API 名层面两版无差**，触发在量/频或更底层；
- **受损下界（用户实测）**：indev **20100207-1 = 好**，**20100212-1210 = 爆**（23:37:35 LMK 12.3GB / 23:39:53 复测 12.1GB）⇒ 触发形态诞生于 0207→0212 五日窗口（survival test 版：RenderPlayer/RenderSheep/新 GUI/天空盒日月星辰）；该窗口 GL API 面 diff 仅 +glDeleteTextures/+glGetString——**又是「无新 API」**；
- **run17/18(perf 计数件)**：干净 566fb5f + SFPEW_PERF_COUNTERS=ON + init.cpp setenv 三连（SFPEW 无环境注入通道，Android 只能编译期硬设；INTERVAL 30→5 帧重编一轮解决泄漏期无数据）；CSV 对照（0207 全程 ~25s vs 0212 全程 20.5s 含死亡）：
  | 计数器 | 0207(稳) | 0212(漏) |
  |---|---|---|
  | call.glMultiDrawElementsBaseVertex | **2922** | **0** |
  | call.glFenceSync / glClientWaitSync | 1530 / 3804（wait 64.5ms） | 0 / 0 |
  | gl.buffer.upload | 1762 笔 / **68.8MB** | 45 笔 / 3.5KB |
  | wrapper.copy.list_capture | 9178 / 105MB | 1512 / 60KB |
  | call.glDrawElementsBaseVertex | 126K | **331K**（layout_reuse 336K，96%） |
  - **判决**：两版走 SFPEW **不同重放路径**——0207=大捕获+multidraw 批+ring 回绕 fence；0212/0618=小列表高频 glDrawElementsBaseVertex 逐笔重放（零批合零 fence）。但 0212 泄漏期（装载段 ~120 draws/s）与平稳段速率同阶、且历轮漏速恒定 ∝时间不∝任何计数 ⇒ **逐笔量级假说再受压**，剩余区分变量=「multidraw/fence 路径缺席」本身或 MG 桌面侧不可见调用流；
- **run19(B 锚定，0618×perf5)**：CSV 形态与 0212 完全同款——multidraw=0、fence=0、list_capture 1350 笔/60KB、逐笔 BV 重放 66836 笔、**glUseProgram≈glCallList（每列表一次程序切换+~15 笔小 draw）** ⇒ 「下界形态=泄漏形态」钉死，0207→0212 窗口内诞生的碎列表逐笔重放流即触发形态；
- **下一步候选**：①0207 vs 0212 各抓 MG trap2 日志 diff 桌面侧调用分布（glXGetProcAddress 0618 有 759 笔——LWJGL 解析行为或随版本变）；②~~perf 件跑 0618 锚定~~（已完成=①）；③上游报告素材新增「SFPEW 路径分叉」节。

## A 探针：MG 桌面侧调用分布对照（run20，2026-12-25）

- **数据源纠偏（零新跑）**：MG trap2 的 `Use function` 日志同时走 stdout ⇒ 已入各版本 `latest_game.log`（0207-1703=167MB/111.5万行、0212-1210=79MB/44.8万行、0618=18.5MB），B 轮三跑自带桌面侧记录，A 轮无需重跑；logcat 通道反被 trap 洪流挤爆不可用（run19-logcat.txt 零游戏行，后台 logcat 亦断流 exit 255，作废）。分布表存 `build-sfpew-exp/run20-trap-dist.txt`。
- **陈列**（Use function 计数，top 项）：
  | 桌面侧调用 | 0207(稳) | 0212(漏) | 0618(漏) |
  |---|---|---|---|
  | glDrawElementsBaseVertex | **432124** | 331848 | 67208 |
  | glDrawElements | 132619 | 18706 | 3887 |
  | glBindVertexBuffer | 163476 | 20440 | 5508 |
  | glUseProgram / glBindVertexArray | 63985 / 63985 | 16441 / 16441 | 4393 / 4393 |
  | glEnable / glDisable | **24980 / 29894** | 3 / 0 | 3 / 0 |
  | glGetIntegerv | 4209 | 1850 | **11668** |
  | glXGetProcAddress | 545 | 545 | 545 |
  | glTexSubImage2D / glBufferSubData | 9416 / 1826 | 70 / 226 | 140 / 233 |
- **判决**：
  1. **函数名集三版全同**——泄漏版桌面侧零新增 API、零新增高频科目（泄漏版调用集 ⊂ 平稳版科目集）；
  2. **glXGetProcAddress 三版恒等 545** ⇒ 「LWJGL 解析行为随版本变」假说死（早前 0618=759 系跑长/建表窗口差，非版本信号）；
  3. **方向反证**：平稳版 0207 桌面侧调用总量严格更高（BV 432K、DrawElements 133K、enable/disable 5.5 万风暴）而两漏版更少更净 ⇒ 桌面侧调用量/状态流与泄漏解耦——与 run10「draws×2.4 漏速不变」的速率饱和结论同形互证；
  4. glGetIntegerv 11668(0618) vs 1850(0212) vs 4209(0207) 与漏速无关联 ⇒ run11「同步查询无罪」再确认；
  5. **口径注记**：trap2 日志表不覆盖 glMultiDraw*/Sync/glCullFace 类科目（缺席≠未发生，同 run8 前科），该两类以 B 轮 SFPEW perf CSV 为准。
- **三层总结案**：SFPEW API 形态（run7-15）× SFPEW perf 计数（run17-19）× MG 桌面侧调用（run20）**全部与漏速解耦**，且平稳版调用面严格更大 ⇒ API 侧（上下两层）已无任何可区分项；收敛结论钉死：**Mali 驱动内部以「SFPEW 绘制流活跃×0212/0618 数据形态存在」为条件定时挂账（∝时间，~300-430MB/s），无 API 对应物**——上游报告素材齐备（run1-20 全矩阵+路径分叉表+三层解耦表），转报告收尾。

## Fence 注入决定性实验（run21/21b/21c，2026-12-26）

- **动机**：B 轮遗留区分变量=「multidraw/fence 路径缺席」本身；且 multidraw≈调用减量（run10 已证剂量无关），**sync 在场与否从未直接验过**——run21 单变量裁决。
- **件**：★E8 补丁（干净 `566fb5f`，init.cpp：hook `g_glFuncs.glDrawElementsBaseVertex`，每 64 笔注入 fence+wait(1s)+delete，复刻 drawing1x 0207 分段 fence 模式；+perf setenv 三连 INTERVAL=5）；strip 后 6574032；补丁存档 `build-sfpew-exp/run21-fence-injection.patch`。**环境换轨注记**：本轮起 MG=官方 2.0.1.1（还原轮副产），config `/sdcard/MG/config.json` enableANGLE=0 未受重装影响。
- **陈列**：
  | 轮 | 件 | 存亡 | GL mtrack 形态 |
  |---|---|---|---|
  | run21 | fence 件（banner built 00:09:12） | **103s+ 存活**（用户实测低 FPS≈5） | 装载峰 4.3GB（00:11:45）**被回收**→锯齿 119-316MB；CSV 注入节奏 ~105 fence/5 帧（≈0207 自然节奏×20） |
  | run21b(对照) | 正式 AAR 件（banner built Oct 31，commit 3042d8a） | **~28s 死**（LMK） | 2.7GB→9.1GB（00:14:17→29）失控单调爬升 |
  | run21c | fence 件复验 | **存活**（2/2） | 同款签名：峰 3.47GB（00:17:21）回收→锯齿 120-322MB |
  - 采样口径注记：`grep 'GL mtrack'` 会连带 EGL mtrack（首行恒 72553=EGL，次行=GL）；run21b 无 CSV=正式件本无 perf 计数。
- **判决**：**「同步对象在场」=触发开关**——Mali 仅在 sync 强制完成点退休命令流 deferred 分配；SFPEW 0618 重放流零 sync ⇒ 挂账永不退休。与前轮「漏速∝时间、与调用量解耦」不矛盾：**挂账机制定时、退休机制同步**。run8/9 圈界 glFinish 未救活 vs 本轮 ~1300 fence/s 救活 ⇒ 频率阈值案（低频同步不够，非同步无用）。
- **定性分岔注记**：未必是 bug——惰性回收+sync 退休可能是 Mali 设计行为，「零 sync 流」才是异常输入（fence 一打 GB 级积压瞬间回收，签名更像路径缺失非内存扣住）；报障措辞按「退休缺失+已验证规避」而非「泄漏 bug」组织（详报告 §5/§8）。
- **对照的排除价值**：run21b 同环境（官方 MG×正式 SFPEW）照爆 ⇒ MG trap2→官方换轨非混淆、B 轮形态数据可信；fence 存活 2/2 vs 无 fence 历史 0/11+（run1-16+B 轮+run21b），偶态论出局。
- **修复方向（报告升级素材）**：暴力注入性能代价大（每 64 笔掐流水线）——正确形态=**异步退休**：提交时打 fence、延迟至段复用前才 wait（0207 路径原生模式），或降频找最小有效同步节奏；两者皆 SFPEW 侧一行级改动，上游报 issue 从「现象学」升级为「带验证过的规避方案」。
- **现场回档（本轮次后）**：设备=正式 AAR 件 5889728 ✓；源树干净 `566fb5f`（★E8 已摘，补丁存 .patch）；采集网（zlaqrxzkdi/nogjdkcbmq）已拆。

## 终审定性（2026-12-26 用户拍板 + run21 收束）

- **定性**：Bug10 = **真机 Mali 驱动侧行为案**（惰性退休分配 + 仅 sync 点退休——未必是 bug，更像设计行为；「SFPEW×0212/0618 零 sync 流」是异常输入方）。MG 本体无罪、源码审计路线**关闭**（run3/6 钓子零对应物 + run20 三层解耦 + run21 单变量裁决三重封死）；
- **环境限域纪律（用户方法论，本案及第二线通用）**：一切「绕路成功」证据只证**该环境下成立**，不外推——run12 ANGLE=1 存活=「ANGLE-on-Mali 环境不触发」非「MG 无罪证明」；run21 fence 存活=「本机 Mali 退休机制被驱动」非「所有驱动皆需此药」；Termux 判废只说 Termux，我方 kopper 能跑只说我方注入面。**修复的普适性在触发侧**：SFPEW 补异步退休（fence 打点+延迟 wait）对任何惰性回收驱动都是正当用法，这才是上游报 issue 的落点；驱动侧措辞按「本机观测」组织；
- **SFPEW 绕路修复程度评估（2026-12-26 用户指认+补全）**：三轴有限——①性能：run21 阻塞 fence=FPS≈5 机制证明件，异步退休未验且「最小有效节奏」阈值绑本机 Mali（环境限域同型复发）；②覆盖面：只治 SFPEW 绘制链漏源，**内置件 ANGLE 内部池漏源不在 SFPEW 权内**（内置路线慢漏依旧无解）；③性质：触发侧补正确用法，非修驱动病，任何零 sync 流皆可再撞。**缓和因素**：0207 路径原生带分段 fence（run17/18 铁证）⇒ 快路径补 fence=回填自家既有模式，上游设计语汇内，报障接受度可期。产品含义：SFPEW 修复件落地前，0212/0618×插件态维持「已知高风险」标注；内置件面另案（ANGLE 池漏源）不随本修复收敛。
- **跨机意义与出货通道裁定（2026-12-26 用户拍板）**：①跨真机意义=**Mali 族预期有效**（惰性退休+sync 点是 ARM `libGLES_mali` 家族设计，联发科/Exynos/Tensor 同源，恰为老 MC 主力用户盘；Adreno 无害）——按限域纪律标「推论非实测」；**结构解（异步退休挂段复用，0207 原生模式回填）不绑设备阈值，调参解才怕换机失效**；②出货形态=**built-in AAR 随启动器更新链**（配对原子性/更新主权/LGPL 合规走 THIRD_PARTY_NOTICES 现成流程/Bug8 同款先例），**外部插件仅作测试通道**（实验件快速迭代，收敛后固化）；上游若采纳，官方插件殊途同归，不等。
- **收尾待办**：①SFPEW 正式修复（异步退休形态，非暴力注入）走上游 issue + 我方 fork 兜底；②出货警示维持（源树 6 处★实验标记需还原重编）；③0618/0212 装机缓解开关（SFPEW 关=黑屏不可用，ANGLE=1 不可用）——修复件出来前该组合维持「已知高风险」标注；④异步退休件需真机验「最小有效节奏」（漏速恒定 ⇒ 节奏必须压过 ~430MB/s 上界）。**（④已于同日 S1 系列收官，见下节）**

## S1 异步退休件真机二分收官（2026-12-26 下午，待办④销账）

- **补丁形态**（`research/evidence/s1-retirement-heartbeat.patch`，源=SFPEW@`566fb5f`+init.cpp 单文件钩）：包 `glDrawElementsBaseVertex`（重放流唯一高频绘制入口），每 N 笔打一枚 `glFenceSync`；提交序非阻塞 poll 回收已 signaled 的（`list_capture` reapRetired 模式），窗口（256 深）满才阻塞最旧=真背压；退休线索递进不打断流水线。
- **真机结果**（0618×MG 官方 2.0.1.1×SFPEW 开×ANGLE=0，run21b 对照态；RSS 2s 采样+GL mtrack 4s 采样）：
  | 轮 | N | 心跳频率 | 存亡 | 形态 |
  |---|---|---|---|---|
  | S1 | 64 | ~1300/s | **存活** | 峰 5.2GB 回收→1.1-1.4GB 锯齿；GL mtrack 260-335MB 平稳；FPS≈10 |
  | S1b | 1024 | ~60/s | **爆死** | 1.1→12.2GB 单调爬升，18s LMK |
  | S1c | 256 | ~400/s | **爆死** | 装载期 GL mtrack 126MB 平稳，世界开画 15s 内 126MB→10GB，42s LMK |
- **判决**：最小有效节奏下界 ∈ (400/s, 1300/s)，即 **N∈[65,255) 未探边、64 为已验证安全值**；S1c「装载期平稳→开画即爆」实锤节奏必须压过**实际绘制流吞吐**（装载期绘制稀心跳够用，世界开画 ~430MB/s 挂账速率下 400/s 退休线索追平不了）——与 run8/9 低频 glFinish 无效、run21 高频 fence 有效构成完整频率阈值案。**定稿 N=64**（保守取已验证点，结构解不绑阈值故换机风险低，见终审节②）。
- **FPS≈10 归因注记（非心跳税）**：run21 阻塞件同节奏 FPS≈5 更差；S1 的慢=MG probe-1 返回 -1 后 SFPEW 逐笔 unroll 固有路径（本卷「probe 小案」独立条目），性能杠杆在 MG 侧注入面，不随本修复收敛。**定稿件复验（14:4x）**：FPS 稳定 ~10，与 S1 轮一致——异步心跳边际成本≈0 再证。
- **现场**：设备=定稿件 `launcher-sfpew-s1final.apk`（N=64，14:05 装机 ✓，与 S1 存活件同参）；采样网已拆；SFPEW 源树留 S1 补丁一处★（正式件候选形态）；**出货下一步（2026-12-26 用户拍板）**=built-in AAR 暂不替换，维持 arm64 真机验证态（另三 ABI 未实测不固化）；挂账触发条件=上游 issue 反馈或他机 Mali 复测，届时四 ABI 重编+LGPL 注记过账随更新链出货。

## 性能案挂账与 issue 挂起（2026-12-26 用户拍板）

- **issue 挂起**：MobileGlues/SFPEW 上游 issue **暂不提交**（素材稿留 `research/issue-draft-sfpew-mali-retirement.md`，恢复条件=性能案定论或用户发令）；
- **性能案现状**：定稿件稳定 ~10 FPS（复验 `ee8fd8a`）——泄漏已治、帧率未治，本底=probe-1 失败后逐笔 unroll 的调用放大，杠杆在 SFPEW 批合路径×MG multidraw 实现质量；
- **候选实验 S2（待令）**：SFPEW 侧伪造 probe=2010 强制启用 glMultiDrawArrays 批合，真机测 FPS——判据=抬升则 unroll 案有 SFPEW 侧解、崩花则 probe=-1 属保护性降级且天花板压 MG 侧（非本仓可控，转入 issue 谈判素材）；施工注意=心跳钩子现挂 `glDrawElementsBaseVertex`，批合路径改走 multidraw 后覆盖面需同步核。
- **S2 真机结果（2026-12-26，阴性·归因修正）**：capabilities.cpp probe<0 乐观覆盖 + init.cpp 心跳扩三入口（MDA/MDEBV 按子绘制数计节拍）重编装机，FPS 仍 ~10 无变化；**决定性证据=probe 横幅行全程未出现**——`tryExecuteCapturedDisplayLists` 在 `listCount<2` 早退，probe 调用（L1569）在早退之后，0618 碎列表绘制**从不进批合分支** ⇒ S2 覆盖是空操作。**归因修正**：10 FPS 瓶颈≠SFPEW multidraw/probe 门控，而是**单发重放路径本身**（draw_now/fpe 逐笔 `glDrawElementsBaseVertex`，run9 的 27K 笔 count=6 碎绘制）——早前「probe-1 unroll 是性能杠杆」证伪（probe 返 -1 或 2010 皆不进批合，unroll/批合之争在此数据形态下不存在）。S1 心跳在单发路径照旧生效（RSS 有界不爬）。**性能真杠杆（均不在 SFPEW probe 面）**：①让 0618 碎列表可批合（凑进 listCount≥2 批路径，工程在 capture 侧，未探）；②MG 侧降单发重放成本（非本仓可控，即 issue 面，已挂起）。**S2 试改已摘回源树**（保留 S1 定稿形态），设备回 S1 定稿件。


