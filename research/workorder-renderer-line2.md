# 工单：渲染器第二线盘查卷（ZL2 真机矩阵 + Mesa/Zink/MobileGlues 仓库版图 + 开线判据）

- **来源**：2026-12-24 起原寄于 `workorder-bug6-9-batch.md`，2026-12-25 移出成独立卷；Bug10 另见 `workorder-bug10-mg-gpu-leak.md`。
- **状态**：[盘查卷→**MG 整线降为参考件（2026-12-26 拍板，见文末节）**；zink 第二线记账不开线；开线判据保留]
- **取证件**：`research/renderer-matrix/`（hs_err ×4、logcat、rss/meminfo 采样）

## 真机矩阵（用户实测，联发科/Mali-G610 平台）

| 渲染器 | 结果 | 判读 |
|---|---|---|
| MobileGlues 内置 | **★整线降为参考件（2026-12-26 用户拍板，非出货支柱）**——a1.x+/b1.7.3 段能跑（run5 平稳铁证）但内置默认 `enableANGLE=true` 即 2FPS+花（gui.png 案）；indev 0212+/0618 段=泄漏（需我方 S1 补丁续命）+10 FPS（S2 证明 SFPEW 侧无杠杆，本底=MG 逐笔重放翻译成本）**双重不可出货** | 原「唯一 GL4.0+全系现成件/老版本兼容来源」定位**作废**：非全系（indev 段接不住）、性能无解；LGPL-2.1 开源可修属实，但性能修复在 MG 引擎侧非我方可及。老版本兼容面=gl4es 主线 + zink 第二线（压力记账见终审节） |
| VirGL | ❌ 全系灰屏 | **预期内**：virtio-gpu 是 VM guest 驱动，真机无 host，不立案 |
| Freedreno | ⚠️ 能跑，进世界 JVM 级崩溃 | **预期内**：Adreno 专属驱动 × 联发科 Mali 平台错配（与「Adreno 需 Turnip」同族谱），不立案 |
| Panfrost | ⚠️ 能跑，损耗≈Zink（**限我方 2300d 件**；mio Mesa25 插件的 Panfrost 位=真 panfrost，启动即崩，见下文三签名） | **关键对照**：同属 Mesa 栈，损耗同源 = Mesa GL-on-Vulkan 在 Mali 的架构层固有成本，非 Kopper shim 或 23.0.4 基线特有 |
| MobileGlues 外置 | ⚠️ 需开 SFPEW + **ANGLE 关**（2026-12-25 拆变量复测，见 gui.png 案） | 1.3.4 代症状（垃圾色/纹理偏移/漯漏）测在旧代；2.0.1.1 复测新签名=**gui.png 段首帧后消失**，定罪=插件配置 `enableANGLE:1`（ANGLE→Vulkan 链吞 SFPEW 立即模式 GUI），改 0 后持续正常 ⇒ **判死解除、有条件复活**（引擎件与内置同源，前提=配置治理）；性能/旧代纹理泄露面待 ANGLE-off 基线重测 |

**SFPEW 口径修正**：早前 QCL 记录「MG 插件跑 0618 黑屏（GL1.x 固定管线不被转译）」系**未开 SFPEW** 态；开了即外置行现象（能跑但烂）。三态自洽：黑屏（无 SFPEW）→ 带伤能跑（外置 SFPEW）→ 相对最稳（内置全托管配置）。**注**：三态对照里「外置 vs 内置」混着 1.3.4 vs 2.0.1 的版本差（双变量），「内置相对最稳」暂不能全记在托管模式头上——待外置吃 2.0.1.1 复测拆变量。**★复测完成（2026-12-25）**：2.0.1.1 插件引擎 .so=官方 2.0.1 件（内嵌版本 2010，与内置基线 99c5dbf 零源码差），双变量拆完→唯一结构性差剩配置层；新症状（gui 首帧后消失）定罪 `enableANGLE:1`，ANGLE-off 后消除。「内置相对最稳」修正为**「内置=托管配置恰好正确」**——不是模式固有优势，详 gui.png 案节。

## 仓库版图（第二线施工地图）

- **Zink/Kopper 本体 = Mesa 上游**（gitlab.freedesktop.org/mesa/mesa；`src/gallium/drivers/zink` + EGL kopper 后端已上游化，Haiku patchset 为旁证）；
- **Android 预制件线**：PojavLauncherTeam/osmesa-zink-builder（OSMesa+Zink 构建 CI 壳，产物形态与 components 注入面对齐）；FCL 走 `kopper-zink-release.aar` 打包件；我们/ZL2 的 `libglxshim.so+libEGL_mesa.so` 同谱系，设备实锤 **Mesa 23.0.4**；
- **姊妹项目 MobileGL（`MobileGL-Dev/MobileGL`，LGPL-3.0，「为何没人接入」案）**：同团队的重型全实现——桌面 **GL 4.6 Core** 完整状态机+双后端（Espryt=DirectGLES 默认 / **Magma=DirectVulkan**）+ MG_Pipe/MG_Remote 分进程渲染（甚至 TCP 远端出图、GBM/dma-buf、Windows/macOS 面）。**并非无人接入**：用户指南实证 ①存在内置 MobileGL 的 FCL 构建；②兼容 FCL 渲染器插件格式（`setup/android-plugin.md`），接入面与 MG 插件位同型。冷门真因：**零预编译件**（「ships no prebuilt binaries」，文档命令还钉在 `feat/disaggregated` 开发分支=移动靶）、定位是通用驱动研究项目而非 Minecraft 成品（无 MG 那套 config.json/ANGLE/FSR/multidraw 降级启动器接口面）、Minecraft 场景 MG 已够用。**对我方价值**：Magma 后端=Mali 上 GL-on-Vulkan 的**另一条实现**（与 Mesa zink 第二线同架构族，且出自熟 Mali 坑的团队）——第二线预探清单+1；Bug10 插桩件若审出 MG 固有病，MobileGL-Espryt 可作换引擎备胎候选。
- **MobileGlues 三路径**：官方 = MobileGL-Dev 引擎（源码仓 LGPL-2.1 开源、无 tag；二进制发行在 `MobileGlues-release` 仓，插件 APK=`com.fcl.plugin.mobileglues`，RendererPluginManager L144 探测）；内置 = 同 .so 收编进启动器组件链（版本钉死 + MG_DIR_PATH 全托管 config.json + customGLVersion 3.2~4.6/ANGLE 四态/multidraw 降级链/FSR1 全家桶）；外置 = 插件路线（1.3.4 代判死 → 2026-12-25 **有条件复活**：引擎与内置同源，前提=sfpewPluginLayer 开 + 插件侧 config.json `enableANGLE:0`（该配置目前不在启动器托管面，见 gui.png 案））。**授权注记**：内置再分发依赖作者授权，对外分发前查声明。

## 开线判据与修正结论

1. **23.0.4 是血泪钉不是懒惰钉**：社区实证 mesa 24.0.8 modern zink 在 Mali 上 segfault（Termux/Pojav fork 同题帖）——「升基线白捡红利」作废；第二线真命题 = **把 modern zink 修到 Mali 可用+性能可接受**，研究本身即工作；
2. Panfrost≡Zink 损耗同源 ⇒ 开源 Mesa 线性能天花板在架构层，短期无解；
3. 岔路定型（**2026-12-26 修订**，原句「闭源现成件（GL4.0 全系但不可修）」两处皆错——MG 系 LGPL-2.1 开源、且非全系）：**开源性能解（等/修 Mesa 上游 zink）** vs **现成件（MobileGlues 内置——已整线降为参考件，indev 段泄漏+10FPS 双重不可出货，见矩阵行）**。岔路天平由此改向：最老段（indev/0618）开源线从「备选」升为**唯一候选**；
4. 施工形态（若开线）：初始只 fork osmesa-zink-builder（Mesa 保持版本指针，升级=改一行）；遇上游没有的 patch 需求才建 seashore-mesa，按当时 tag 切基线；**开线第一查** = builder 的 mesa 源指针指向上游还是 Pojav 自有 fork；
5. 触发条件不变：gl4es 主路线遇到修不动的 GL3.3+ 需求才开线；23.0.4 老件保留当 Zink 预言机基线继续服务分诊。

## Termux 预探轮（2026-12-25，真机 Termux 0.118.3，probe1-3 取证 `research/renderer-matrix/termux-zink-probe*.sh`）

- **版本轴**：Termux `mesa=26.3.3`（预编译现成件，含 25.x 全程 zink 修复）+ `zink_dri.so` 在位（libdril 薄壳派发）——「追最新 Mesa」零构建成本；
- **驱动谱系存活判词**：非 root Android 的 app 图形入口只有 EGL/GLES 与 Vulkan(HAL) 两个 ⇒ **DRM/KMS 系（Panfrost/Freedreno/VirGL）结构性出局**（mio panfrost 崩案=撞墙实锤；Freedreno 在 Adreno 阵营的活路也是 Turnip 非 GL 面）；开源 Mesa 族唯一幸存位=**kopper+zink+厂商 Vulkan ICD**；
- **终局比较收窄为**：zink-on-Mali(26.3.3) vs MobileGlues——语义完整度/可改性 vs 集成成熟度；Bug10 插桩审计结果（MG 泄漏可修性）直接决定 zink 线立项压力。

### Termux 载体终审（probe4-8 续轮，2026-12-25 夜，判废）

- probe4（`pkg upgrade` 后）：vulkaninfo 跑通但 **GPU0=llvmpipe 26.3.3（CPU）**，Mali 不现身；硬件侧 adb 查证 **Mali Vulkan HAL 真实存在**（`/vendor/lib64/hw/vulkan.mali.so → mt6886/`，`ro.hardware.vulkan=mali`）——Termux loader 没桥到，非设备没有；
- **死法三连（每环都是层 1 平台墙的新变体）**：①ICD json 直指 vendor so → **linker namespace 拒**（permitted_paths 无 /vendor/lib64，probe6）；②搬进 $PREFIX 也不行 → `vulkan.mali.so` 标准 ICD 导出符号=**0**（HAL 模块≠ICD，probe6）；③套娃桥指 `/system/lib64/libvulkan.so`（Android 官方 loader）→ dlopen 成功、注册为 interface-v0 ICD，但 `vkCreateInstance` **SIGBUS**（双 loader 嵌套在 MTK/Mali 撞死，probe8 exit 135）；
- **终审价值**：连 Termux 这种自带 Linux 全家桶的环境都摸不顺 Android GPU Vulkan 面——反衬启动器 `kopper+glxshim+Android libvulkan` 注入链是唯一活路（matrix Zink 行能跑即旁证）；**第二线验活场地唯一收敛到自家启动器面**，「26.3.3 zink 是否修好 23.0.4 时代 Mali 病」移交施工期换件实测（LD_PRELOAD 绕法不追：即便枚举过，负载仍跑在脆弱双 loader 上，结果不可信）；
- 取证：`research/renderer-matrix/termux-zink-probe{1..8}.sh`（脚本入库；结果文件在设备 /sdcard/termux-probe*.txt，判词已抄录本节）。

## ShirosakiMio/FCLRendererPlugin 拆解案（2026-12-25，用户实测「Mesa 25.x 等不到窗/JVM 崩」）

- **件相（APK 解剖实证）**：该仓=FCL 插件格式重打包合集（Mesa 23.1.9/24.2.7/24.3.4/25.0.0 + Zink.Mesa25 + ANGLE/Freedreno/VirGL/LTW/MG 全史）。`Mesa.25.0.0.apk`=**Mesa 25.0.0 正式版**（git-4fa244f）`libOSMesa.so`+`libOSMBridge.so`（运行时按 `GALLIUM_DRIVER` 环境变量选 gallium 驱动，取不到报 "Failed to get Gallium Driver Env"）；`Zink.Mesa25.apk`=**25.0.0-devel 快照**（git-a2e2313，预发布!）纯 `libOSMesa_25.so`（内编 zink+kopper，无 bridge 无配置面）；
- **架构定性**：全系 **OSMesa 离屏回读路线**（游戏渲进 CPU 缓冲→bridge `OSMesaFlushFrontbuffer` 逐帧 blit）——与我方 `libOSMesa_2300d.so` 同族（矩阵「Panfrost 条目疑为 OSMesa+zink 马甲」判断的社区同位证据）；
- **症状归因**：①**等不到窗**=OSMesa 桥启动期 Vulkan 设备创建+zink 首帧着色器编译风暴（Mali 上分钟级），或 `GALLIUM_DRIVER` 未指 zink 时掉 llvmpipe 纯 CPU 软渲染（手机分辨率首帧到天荒地老）；②**JVM 级崩溃**=zink-on-Mali segfault 同族（即我方钉 23.0.4 的血泪根因，社区实证 24.0.8 同题；25.0.0-devel 快照更无保障）——SIGSEGV in libOSMesa via JNI → hs_err；③版本相关=老 MC（FPE/显示列表重）与新 MC 走的 zink/kopper 路径覆盖不同；
- **判读**：该合集**不是**「新 Mesa 白捡红利」的反例证据——25.x 线在 Mali 上依旧没过 zink 稳定门，反而 devel 快照更野。第二线判据 1（23.0.4 血泪钉）维持；此仓价值=现成的**跨版本对照件库**（23.1.9/24.2.7/24.3.4/25.0.0 同壳不同 Mesa，适合当 zink-Mali 崩溃分诊的 A/B 素材，配合 Termux mesa-zink 预探一并验）。
- **样本偏差勘正（2026-12-25 用户指认）**：件内 25.x=**25.0.0 branch cut 首发**（+devel 快照）——整条 25.x 线上修复最少的采样点；Mesa 节奏 25.0.1（2025-03-05）起密集点更，经 25.1.x/25.2 至 25.3.1（2025-12），zink 系修复大量沉在点版本里。**修正效力分层**：层 1（panfrost DRM 门/OSMesa 回读）崩案不受点版本影响，判死维持；层 3（zink-Mali segfault）「25.x 没过稳定门」降级为**未验**（证据仅 branch-cut 样本）。连带：预探项「Termux `pkg install mesa-zink` 真机验活」优先级↑——Termux 滚动版=现成的 25.x 后期载体，免自建即可拿第一手答案；mio 仓版本轴停在 branch cut，25.0.x 后期/25.1+ 样本缺位，对照库需外接 Termux 件补轴。**（后判：Termux 载体 probe4-8 判废，见上节终审——补轴改为施工期自换件，验活场地收敛回启动器 kopper-zink 面。）**

### 真机 hs_err 三签名（2026-12-25 18:05-18:10 用户实测，b1.0×3 + a1.0.17_04，取证 `research/renderer-matrix/hs_err_{b10_mesa25,b10_mesa25_1,a1017_mesa25}.log`）

1. **b1.0 pid11788（mesa2500 插件·Panfrost 位）= 启动即崩铁证**：`Display.create → glfwCreateWindow → pojavCreateContext → osm_init_context → OSMesaCreateContext → osmesa_create_screen → panfrost_create_screen → driParseConfigFiles+0x28` SIGSEGV（SEGV_MAPERR，si_addr=0x10，R0=NULL——DRI 配置搜索路径空指针）。**定性**：该插件的 Panfrost 位是**真 panfrost**（开源 Mali KMS/GBM 驱动），在 Android 上既无 `/dev/dri`（SELinux 门）又无 DRI 配置树 ⇒ 屏创建第一步就死——**实证第二线「真硬件路线被 mainline DRM 门挡死」判据**（早前「Panfrost 条目疑为 zink 马甲」仅对我方 2300d 件成立，对 mio 件不成立）；
2. **b1.0 pid10927 = libGLES_mali.so 深处 SIGSEGV**（原生栈打印失败=栈损坏级）——同窗口另一选项（走 GLES/Vulkan 直入闭源驱动）崩在厂商驱动内，与社区「zink/Mesa 新线在 Mali 崩」同族观感；
3. **a1.0.17_04 pid27326 = 我方件 `libOSMesa_8.so` 的 `OSMesaCreateContextAttribs+0x234` 崩**——同「启动期上下文创建」位点，属我方组件线旧案族（对照 hs_err_a1017_freedreno.log 的 OSMesa 启动期 null 崩形态），与 mio 插件案分开归档。
- **症状对账**：「爆 JVM 级崩溃」=签名 1/2/3（启动期 native SIGSEGV→hs_err，JVM 连坐）；「迟迟等不到窗口」=zink 位首帧编译风暴或 GALLIUM_DRIVER 失配掉 llvmpipe 软渲染（前判维持）。

### 同仓其余插件普查（2026-12-25，APK 解剖）

- **ANGLE.Renderer.apk**（4.5MB）：`libEGL_angle + libGLESv2_angle + libtinywrapper.so`（14KB 薄壳）——纯 ANGLE 位（GLES 3.x 上屏），与我方 ZL2 组件链自带的 angle 件同谱系，无桌面 GL 前端 ⇒ 老版本必挂，仅当 GLES 基线对照用；
- **GL4ES.Plus.apk**（7.5MB）：**gl4es 增强 fork**——`libgl4es_plus.so`(4.5MB，LIBGL_* 全家桶含 **`LIBGL_BACKEND_ANGLE`** 后端开关) + **`libshaderconv.so`(8MB，内嵌 glslang/SPIRV 工具链：桌面 GLSL→ES 转译器)** + 随件 ANGLE 双 so。定位=「gl4es 的现代化重做」：手写 GLSL 转换弱项用真着色器编译器补上，ANGLE 兜底 GLES 驱动质量。Bug8/9 的 gl4es 症状面可拿它当预言机复测（同款老版本喂两边，差异即 fork 差）；
  - **上游定性（2026-12-25 溯源）**：源=**`Swung0x48/GL4ESPlus`**（GPL-3.0，自述 fork of ptitseb/gl4es）——①README 原文「**Development mostly ceased. Check out MobileGlues instead**」=作者自弃 gl4es 线转荐 MG（我方「岔路定型」判据的作者旁证）；②身份链：Swung0x48 同挂 MobileGlues-release 镜像+插件包名 `com.mio.plugin.renderer.*` ⇒ **ShirosakiMio≈Swung0x48 同人作坊**，该「插件合集仓」实为个人渲染器试验场；
  - **源码勘正+与 Seashore-Renderer 静态 diff（2026-12-25，`reference/GL4ESPlus`，早前「无 C 源发布」系只看根目录的误判——`src/main/cpp/gl4esplus/` 全量源码在仓，可审计）**，对照我方 ★修复清单：
    | 我方修复 | GL4ESPlus | 证据 |
    |---|---|---|
    | §31 索引上传 sizeof 崩溃（qcl-android-shell §31） | ✅ 已修（独立收敛） | listdraw.c L761 `ilen*sizeof(GLushort)`，与我方同款 |
    | §32 C3F_V3F 步长 typo（§32） | ❌ 未修 | gl4es.c L174-176 `case GL_C3F_V3F: vert = 4;`（余 case 全对）⇒ 天空品红三角必现 |
    | Bug8/9 TexCoord 钉 highp | ❌ 未修 | fpe_shader.c L355/L910 裸 varying 无精度限定（ESSL100 默认 mediump）⇒ 雪阶梯/云错位同病 |
    | Bug2 GL_SELECT 仿真 | ❌ 未实现 | 全仓无 glSelect 实现体 ⇒ classic 拾取不可用 |
  - **diff 判读**：GL4ESPlus=「另一轴增强的 gl4es」（投入全在 shaderconv 着色器编译器+ANGLE 后端，面向新版本光影；老版本语义坑零修复）——①Bug8/9 精度面定性升级为 **gl4es 系共性缺陷**（两独立 fork 皆裸奔，非 NG-GL4ES/Krypton 独漏），我方 highp 钉法为生态唯一修复面、可上游化；②§31 反向证据：崩溃级坑两 fork 独立同修、视觉级坑无人管=classic 族症状生态长存的结构性原因；③GPL-3.0 有源——**思路可读、代码不可搬**（传染 vs 我方 NG-GL4ES 基座 MIT 血统，隔离纪律维持）。
  - **关账（2026-12-25 拍板）**：GL4ESPlus 案穷尽——生态旁证+静态裁决+标本归档三项价值已收割，无后续投入项（§32 动态复测=仪式、shaderconv=异轴缓议、代码=纪律锁死）。外部件（GL4ESPlus/LTW/Mesa 系）今后统一角色=**预言机对照库**（疑难症状装机比一手「是否 gl4es 系共性」），渲染器施工主体=**Seashore-Renderer**（未决账：Bug8/9 残留回归、工单③阴影三角、§31 楔形尾巴、Bug2/3 AVD 收口）。
- **Legacy.Holy.GL4ES.apk**（1.4MB）：裸 `libgl4es.so`(1.2MB)=经典 gl4es 1.1.x 系「holy」构建，无附加层——主路线基线对照件；
- **LTW(-2025.7.16).apk**（2.7/3.1MB 两版）：artdeell/**LTW**（github.com/artdeell/LTW，单 `libltw.so` 1.3MB）——老 MC 专用轻量 GL→ES 包装，同样内嵌 GLSL 转译器（strings 见 glslang 系错误文案）；**该仓 issue#10（OPEN）自报「LTW-2025.7.16 两台 Android 设备图形异常」**——与我方外置 MG 行「垃圾色/纹理偏移」同症状族，可借其 issue 面收集老版本转译兼容性案例；
- **Virgl-1.0 / Freedreno-1.0.apk**（14-16MB）：矩阵已判（VM 无 host / Adreno×Mali 错配），不展开；
- **MobileGlues v1.0.0→v2.0.0 全档**：官方 release 仓之外的**镜像+补档**（v1.0.x~v1.2.6 部分版本官方 tag 对照可用），外置复测（1.3.4→2.0.1.1 拆变量）可直接从这里取件，省一轮官方仓翻找。
- **卷宗价值定性**：该仓=**FCL 插件格式的渲染器全谱系标本库**（gl4es 三态/LTW/ANGLE/Mesa 四代/MG 全史/VirGL/Freedreno），我方分诊预言机矩阵可整体提速——同壳异核特性让「换件不换启动器」的 A/B 成为可能。

### 归因分层（「Mesa 25.x 只是驱动问题吗」案，2026-12-25 拍板口径）

三层分解，「驱动」只占第三层：
1. **平台适配/封装错（占比最大，非 Mesa 锅）**：panfrost 位需要 DRM/GBM+DRI 配置树，Android 上不存在——打包选型错误；OSMesa 离屏回读架构本身=封装层设计（逐帧 blit 先天损耗、`GALLIUM_DRIVER` 失配静默掉 llvmpipe）；
2. **厂商闭源驱动面（真·驱动问题）**：libGLES_mali 内部崩溃（签名 2），ARM 闭源锅，任何转译层都要踩；
3. **Mesa 上游面（开源可修）**：zink-on-Mali 稳定性欠账+首帧编译风暴（架构固有成本）。
**推论**：换 Mesa 版本/等上游救不了层 1；层 2 只能绕；层 3 才是「升级/修上游」的作用域。MobileGlues 的路线价值反衬成立：GLES-on-GLES、不碰 DRM、不 OSMesa 回读，绕开层 1/2，代价=Bug10 抓到它自己的层内泄漏。

## 2.0.1.1 插件 gui.png 案（2026-12-25，ANGLE 配置定罪，A/B 实机铁证）

- **症状**：我方 debug 包 + 2.0.1.1 插件 + SFPEW 开，c0.30 **世界正常、GUI 层（gui.png 相关段：热栏/按钮/准星）首帧在、之后消失**（用户实测）；
- **工程事实修正**：「2.0.1.1 插件」只是壳 versionCode=2011，APK 内 arm64 `libmobileglues.so`（6168656B，sha `c50a436e…`，取证 `research/renderer-matrix/mg-plugin-2011/`）内嵌 `MG_MOBILEGLUES_VERSION 2010`=**官方 2.0.1 发布件**；可读树 HEAD(e341beb/PR#71)≡内置基线 99c5dbf 零 diff ⇒ **不存在引擎源码回归**，变量只在配置/构建层；
- **排除项**：①SFPEW 未注入（用户确认开关，世界在渲染，真伪自派）；②multidraw 假说——logcat 铁证两态皆 `glMultiDrawArrays avoided`，且症状与 probe 分支无关；③游戏侧/纹理层通用 bug（同源内置态全好）；
- **定罪证据（同日实机 A/B，logcat pid 双跑）**：
  - 20:35 pid17615：`[MobileGlues] Setting: enableAngle = true` + `[ANGLE] Warning: No environment variable VULKAN_PTR! Will load libvulkan.` → GUI 首帧后消失；
  - 20:39 pid18549：改 `/sdcard/MG/config.json` `enableANGLE:0` 后 `enableAngle = false` → **GUI 恢复且持续渲染**（用户口供）；
  - 配置来源：插件读自有 `MG_DIR_PATH=/sdcard/MG/config.json`（非启动器托管），其中 `enableANGLE:1`（「能开就开」）系插件侧遗留/默认——内置态启动器写的托管配置默认「能关就关」，此即「内置能跑、插件挂 GUI」的全部真相；
- **副产现象（probe 小案数据点）**：ANGLE-on 态 SFPEW probe 返回 **0**（官方件未向 probe shader 注入 MG_MOBILEGLUES_VERSION 宏，尽管 .so 内有注入串文本），ANGLE-off 态返回 **-1**与内置同形——两态皆避开 multidraw，不影响本案定罪；
- **机制存档（0.30 可读树判定 2026-12-25，`minecraft-verification-analysis/src-minecraft/src-minecraft-0.30`）**：
  - **叙事纠正**：0.30 GUI **不是 glBegin 立即模式**——`Tesselator.end()`=`glInterleavedArrays(GL_T2F_V3F/…, 复用 direct FloatBuffer)`+`glEnableClientState`+`glDrawArrays(GL_QUADS)`（Tesselator.java L31-58）；`Gui.blit`/`Font.drawShadow`/hotbar 物品模型/《均为**逐帧 live 客户端数组绘制**；而地形（Chunk 列表）/云层（`surroundLists`，LevelRenderer L74/L137）/实体全部是**显示列表重放**（同一 Tesselator，但 glEndList 时烘焙进驻留 buffer）；
  - **被吞类别定谓**：死的是「live 绘制族」整体（gui.png blit→预测 Font 文字/icons 准星同死，与「GUI 层缺」一致），**不是 gui.png 纹理层事故**——`Textures.loadTexture` idMap 缓存单次上传，首帧能画出即证明纹理内容无毂；
  - **SFPEW 侧差异面**：live 路径=环形流式上传（`stream_ring_t` 4 段栅栏）+ quad→`glDrawElements`（共享动态 `fpe_ibo`，**仅 size 变化才 glBufferData 重传**，drawing1x L544-552）；列表重放=static_source 驻留缓冲+批量 `glMultiDrawElementsBaseVertex`——两条链完全不同，世界活 GUI 死即故障在 live 链路；
  - **已排除**：①sticky 状态跳过重绑假说——swap 前 `sfpewEntryBarrier` 清 deferred held（drawing1x.h L80-83、lookup L1193），次帧首画必重绑；②legacyfix 变量——两态日志 patch 面一致（gl4esquad/gui-scale 均 Applied）；
  - **存活嫌疑（按优先，均需 MG 侧动态取证才能裁决，与 Bug10 插桩件同批）**：① fpe_ibo/环形 VBO 的动态缓冲重传 × ANGLE 延迟执行（首帧新建自洽、后续帧命中缓存不重传→若 ANGLE 跨 swap 丢缓冲内容/绑定则正好复现「首帧免疫」）；② MG-ANGLE 每帧内部段（present/sRGB/MSAA resolve）破坏 VAO 元素绑定（元素绑定是 VAO 状态，drawing1x L978-991 注释自证）；③ constant 属性（无色数组的 blit 走 glVertexAttrib4fv 常量色）在 ANGLE 下 alpha 丢失→全透明；
  - 上游 issue 素材地位不变（MG #57/#60 外新样本）。
- **启动器行动项（待拍板）**：插件态配置治理——启动器对 MG 插件也写/合并 `MG_DIR_PATH` 托管键（至少 enableANGLE），或在插件位置给出 ANGLE 开关提示；否则「插件能跑」完全取决用户摸索出来。

## ~~开线：MG×SFPEW 性能线（Seashore-MobileGlues fork，2026-12-26 拍板）~~ **同日撤回（见下节）**

- **★撤回判词（2026-12-26 S2 轮，用户改判整线降级）**：本节施工序①「probe 硬跳⇒multidraw 批合复活，性能+免疫一票双雕」已被 S2 真机**证伪**——0618 碎列表在 `tryExecuteCapturedDisplayLists` 的 `listCount<2` 处早退，从不进批合分支，probe 横幅全程未出；10 FPS 本底=MG 单发重放路径的引擎内翻译成本，SFPEW 侧（施工序②③）与 fork 引擎层（施工序③）投入产出比未验而**前提已塌**（性能解只剩「capture 侧批合化」一条深水区，不保 MG 接得住）。整线降为参考件后本线不再排产，留档=施工序盘点本身仍是 MG 引擎结构的有效笔记；

- **触发**：Bug10 收官后转段（run21 fence 定罪→绕过路径施工）；用户定调**分仓即 Seashore-MobileGlues**——引擎层从「审计+报上游」升级为「直接落码」，性能目标口径=对 MG 栈自身榨干并给出与 gl4es 主路线的差距归因表（不强求 classic 族追平 gl4es，结构性优势在 GL3.3+ 新版本面）；
- **授权注记**：MG=LGPL-2.1、SFPEW=LGPL-3.0，fork 修改开源即合规；SFPEW 构建链已跑通（NDK 27.2，`build-sfpew-exp/arm64`），MG 插桩件构建链已跑通（`reference/MobileGlues`@e341beb，同 NDK）；内置/插件两形态都吃我方件；
- **施工序（一条 benchmark harness 贯穿）**：
  1. **基准三件套**：gl4es 主路线 / MG 现态 / MG+配置调优（`maxGlslCacheSize`↑、`enableNoError`、`customGLVersion`）——固定版本（c0.30+b1.7.3+0618）×固定场景，采 SFPEW perf CSV frame.time + 游戏 FPS；
  2. **SFPEW 三连改**（每步单独 A/B，顺带每步验泄漏存亡）：①probe 硬跳⇒multidraw 批合复活（0207 形态 ~43× 调用削减，且批合路径天然带 fence——可能性能+免疫一票双雕）；②跨列表程序缓存（run19 签名=每列表一次 glUseProgram）；③异步退休 fence+频率寻优（Bug10 绕过本体）；
  3. **MG 引擎层优化面**（fork 内落码，按盘点结果排序）：shaderconv 转译缓存、VAO/状态去重、present 路径——先出归因表再决定投入；
  4. **交付**：性能盘点+归因表并入 Bug10 报告 §8 上游素材（issue=「退休缺失+已验证规避+性能改进」三合一）；patched AAR/插件件入本仓组件链。
- **关联卷**：`workorder-bug10-mg-gpu-leak.md`（run1-21c 全链）、`report-bug10-mali-sfpew-leak.md`（§6 缓解/§8 报障）。

## MG 整线降为参考件（2026-12-26 用户拍板，本案卷定位终笔）

- **判词**：Bug10 全链（run1-21c + S1/S2）把 MG 的两块招牌同时砸实——①**兼容招牌**：indev 0212+/0618 段泄漏（需我方 S1 心跳补丁续命，出货 AAR 未含）；②**性能招牌**：同段 10 FPS 且 S2 证明 SFPEW 侧零杠杆（瓶颈=MG 单发重放引擎内成本）。叠加内置默认 `enableANGLE=true` 即 2FPS+花（gui.png 案）——**「唯一 GL4.0+全系现成件/老版本兼容来源」定位作废**；
- **新地位**：**实验/历史对照件**——不再当出货支柱，不进「老版本能跑」承诺面；保留价值=①a1.x+/b1.7.3 段仍能用（分诊预言机对照，同 mio 标本库角色）；②GL3.3+ 新版本面结构性优势留档（若未来新版本光影需求 gl4es 撞墙，MG 是现成第二意见）；③S1 心跳补丁=issue 谈判素材与 fork 技术储备；
- **兼容面交接**：老版本（含 indev/0618 最老段）=**gl4es 主线（Seashore-Renderer）+ zink 第二线**双轨，交接有效性已实证（ss_gl4es×0618 用户实测通过，2026-12-26 同日销账）；**zink 立项压力记账（用户拍板=记账不开线）**：最老段开源线由备选升唯一候选（L30 岔路修订同义），开线触发条件不变（gl4es 主线遇修不动的 GL3.3+ 需求）；
- **遗留必验科目（降级派生）**：①~~ss_gl4es 对 indev/0618 段覆盖面未验~~ **已销账（2026-12-26 用户实测「没有问题」）**——降级派生的兼容空窗不存在，最老段 gl4es 主线接得住（定性通过；若日后需量化面 FPS/长程稳定对照 MG 案，再挂采样轮）；②出货面 MG 内置件处置（保留当可选参考项 vs UI 加降级提示 vs 从组件链摘出）待产品面拍板；③「全系能跑」表述在 README/矩阵/更新说明的清查改写（Bug10 卷「纪律与缓解」节旧待定项就此拍板）。
