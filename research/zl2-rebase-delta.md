# 路线差集盘点 · QCL 换肤 vs rebase Zalith Launcher 2（2026-12-19）

> 背景：批 5（QCL 基座 MD3 换肤）做到 5d 时用户质疑路线本身。本文按拍板「只做差集盘点再定」产出数据，供路线决策。
> 盘点方法：git diff 基线切分（138dceb=QCL 1.5.9 一次性导入 commit）+ `reference/ZalithLauncher2` 全仓源码特征检索 + `reference/Quanta-Craft-Launcher` 上游对照。

## 1. 自家改动总账（导入后 23 笔 commit 的构成）

| 层 | 体量 | 内容 | rebase 时的命运 |
|---|---|---|---|
| **A. 自家逻辑层** | ~12 文件 <250 行 + 2 个 .so | 渲染器集成（RendererCompat ss_gl4es 注册、QCLApplication bytehook、JREUtils 映射）、libss_gl4es.so（arm64/x86_64）、品牌剥离、信箱路径回退、水印清除、build.ps1 | **平移**（Kotlin 重写量极小） |
| **B. fcllibrary 组件层** | 270 文件 +45371 行（纯移植，零自家逻辑改动） | 批 1 试点 + 批 2/3 页面框架/浏览器全家桶 | **作废**（ZL2 Compose 原生取代） |
| **C. UI 换肤层** | Java 45 文件 +920/-916；res 62 文件 +4392/-3377（另 5d 未提交 49改+8新） | 批 4 主题链退役 + 批 5a–5d MD3 换肤 | **作废**（ZL2 原生即目标形态） |

**结论 1：真正「Seashore 独有且不可弃」的逻辑资产只有 A 层——不足 250 行 + 一个 .so fork。** B+C 层（约 5 万行）全部是「让 QCL 长得像 ZL2」的代价，rebase 后归零但换不来任何 ZL2 没有的东西。

## 2. 功能差集：QCL 有而 ZL2 没有的（rebase 真实移植面）

逐项对 `reference/ZalithLauncher2` 检索实证（关键词命中数）：

| 功能 | QCL 侧体量 | ZL2 侧现状 | 判定 | 成本 |
|---|---|---|---|---|
| **老版本通道**（Classic/Indev/Alpha/Beta，0.0.14a_08、in-20100223、b1.7.3） | LegacyArchiveInstallTask 505 行 + LegacyChinesePack 1031 行 + pojav 包 2104 行 + PojavLauncher 模块 29 文件 9792 行 + assets cn_* 补丁包 | **零支持**：indev/preclassic/27v 全 0 命中；版本面仅现代 manifest + Legacy Fabric（≈1.0 起） | **唯一硬骨头** | **高** |
| 公告 | Announcement.java + MainUI 接线 | 无（Announce 0 命中） | Compose 小重写，或砍（可换 ZL2 生态的更新通知） | 低 |
| 存读档信箱桥 | QclFileBridge + 游戏侧 qcl_saves jar 协议 | 无对应 | 随老版本通道走（老版本读档刚需） | 中（随主项） |
| 合规提示 | ComplianceNotice.java | 无 | 平移/重写皆易 | 低 |

## 3. 差集翻案：曾被判定「需 Compose 重写」、实际 ZL2 原生已覆盖

批 5 之前的 rebase 代价评估把下列项记为「自家 UI 功能需重写」，**本次检索证明全部误判**：

| 功能 | ZL2 原生对应（命中实证） |
|---|---|
| 整合包导出 | `game/version/export/platform/CurseForgePackExporter.kt`、`MCBBSPackExporter.kt`（比 QCL ModpackExporter 371 行更全，多平台） |
| 控制器编辑（button/rocker_style、activity_control_pattern） | 独立模块 `InputMap/`（24 文件命中）+ `LayerController/`——ZL2 自己的控制器体系，比 QCL 面更新 |
| 多人联机 | `game/version/multiplayer/`（33 命中） |
| 下载收藏 | `game/download/addon/favorites/FavoriteProjectsRepository.kt` |
| 皮肤/形象管理 | `game/account/wardrobe/`（LocalSkinUtils/SkinModelType 全套） |
| 渲染器体系 | `game/renderer/Renderers.kt` 已含 GL4ESRenderer/NGGL4ESRenderer（与 ss_gl4es 同源血统）+ `plugin/renderer_v2/RendererConfig.kt` 插件化挂载——**libss_gl4es.so 入库比 QCL 侧的 JREUtils 反编译 switch 补丁更干净** |
| 种子色链 | materialKolor 原生（批 5a Md3Palette 做的事是它的 Java 复刻） |

## 4. 两条路线总账

### 路线甲：QCL 基座继续换肤（现状收口）
- 剩余施工：5d 回归提交 + 5e 转场批；96 旧皮面底账里账户/弹窗/控件系 ~60 面尚未整页重做。
- 天花板（5d 已实证）：ListView 回收致入场动画不可靠、49 处平台 AlertDialog 吃不了 Material attr、ThemeRefreshUtils 命令式重染与 ?attr 双轨——**永远逼近而非等于 ZL2**。
- 隐性债：换肤 commit 每多一笔，与 QCL 上游（reference 已在 1.7.0，导入基座 1.5.9）分叉越深，未来同步/rebase 成本单调上涨。

### 路线乙：rebase ZL2
- 直接获得：原生 Compose MD3 UI（用户目标形态）、活跃上游、渲染器插件位、导出/控制器/联机/收藏/皮肤全部现成。
- 作废：批 2–5 全部（~5 万行），但其中 B 层本就是移植件、C 层本就是仿品——**沉没成本，不是资产**。
- 真实代价收敛为**一个子系统**：老版本通道（~13k 行 Java + Pojav 模块 + assets 补丁包）在 ZL2 的 Kotlin/Compose 架构上重建。两条技术路线待 PoC：
  - 乙-1 **模块嫁接**：PojavLauncher 模块本就是独立 gradle 模块，整模块挂进 ZL2 仓 + LegacyArchiveInstallTask 逐文件 Kotlin 化（ZL2 下载器架构同构，可对照翻译）；
  - 乙-2 **原生重建**：走 ZL2 自己的 Launcher.kt 启动管线（它已在设 POJAV_* 环境变量、Pojav 血统 natives），补 old manifest 拉取 + legacy jar 安装 + legacyfix 注入。
- 工具链跳跃：AGP 7.2→9.3、Kotlin 1.8→2.4、Java→Kotlin——对 <250 行的 A 层资产是小事，对 13k 行老版本链是主要工作量。

## 5. 建议

**差集数据站在 rebase 一边**：换肤路线花 5 万行买「像 ZL2」，rebase 花一次 PoC 直接「是 ZL2」，且唯一风险项（老版本通道）恰好可以小成本证伪——

**建议动作：批 5 冻结在 5c（5d 不提交），先做老版本通道嫁接 PoC（1 个验收点：ZL2 基座装机 → 安装并启动 b1.7.3 + 0.0.14a_08，ss_gl4es 渲染正确）。**
- PoC 通过 → 转 rebase 路线，QCL 仓归档；
- PoC 失败 → 回路线甲，把 5d 捡回提交、做完 5e，接受天花板并停止追上游。

PoC 期间 QCL 侧零损失（现状可构建可装机），LegacyChinesePack 退役（批 6 已拍板）在两条路线下都成立。

## 6. 决策记录（2026-12-19 拍板）

1. **路线：认可「乙-PoC」方向——先做老版本通道嫁接 PoC 再定 rebase，但本轮不施工**（用户拍板「支持 PoC，但现在不做」）。PoC 工单挂起，启动时机由用户另令；开工前本文 §2/§4 的两条技术路线（乙-1 模块嫁接 / 乙-2 原生重建）为既定探索序。
2. **5d 未提交改动：先不处理**（保持工作区冻结原样，命运等 PoC 结果或用户新令再定）。
3. 公告、合规提示的保留/砍除：随 rebase 定案时再议，本轮不拍。
4. 批 5 排程状态：冻结在 5c（已提交 3fca9da），5d/5e 不再推进，直至路线终裁。

## 7. PoC 执行记录（2026-12-19，用户另令开工）

**工作位**：`reference/zl2-poc`（ZL2 2.8.2 裸 clone 拷贝，gitignore 覆盖，未提交）。

### 7.1 落地改动（全部 <100 行，验证 A 层资产平移成本）

| 改动 | 位置 | 说明 |
|---|---|---|
| 阿里云镜像注入 | settings.gradle.kts | dl.google TLS 断连的环境对策，非产品改动 |
| SSGL4ESRenderer | game/renderer/renderers/SSGL4ESRenderer.kt | 照抄 NGGL4ES 参数（rendererId=opengles3、lib=libss_gl4es.so、LIBGL_GL=31 等），约 60 行 |
| 渲染器注册 | Renderers.kt addRenderers 首位 | 1 行 + import |
| libss_gl4es.so | ZalithLauncher/src/main/jniLibs/{x86_64,arm64-v8a}/ | 从 PojavLauncher/src/main/jniLibs 直接拷入 |

**结论：QCL 侧 A 层核心资产（渲染器集成）在 ZL2 的插件位体系下重写量约 60 行，比 QCL 的 JREUtils 反编译 switch 补丁干净。**

### 7.2 工具链门（通过）

AGP 9.3/Kotlin 2.4 构建通过，前置：ANDROID_NDK_HOME=ndk/25.2.9519653、cargo-ndk 4.1.2 + 4 个 Android rust target。产物 ZalithLauncher-Debug-2.8.2.apk（426MB）装机 AVD（com.movtery.zalithlauncher.v2.debug，与参照 .v2 共存）。

### 7.3 验收结果

**b1.7.3 —— 全通过（零移植代码）**：
- 下载-游戏→远古版 tab 原生安装（755 文件），无任何老版本通道改动；
- 版本配置选 Seashore Renderer + Internal-8（捆绑 jre-8 在 Java 下拉可见）；
- 启动进主菜单：logo/泥土背景/按钮全正常，进世界地形/树/水面/天空全正常，阴影三角为 gl4es 已知瑕疵（与参照版一致）；
- 证据链：logcat `Renderer loaded: Seashore Renderer (opengles3 - 3f0a2b71…)`；游戏进程 maps 含 `libss_gl4es.so`（APK jniLibs 路径）+ Internal-8 `libjvm.so` + lwjgl 3.3.3（lwjglx 桥）。

**c0.0.14a_08 —— 启动/渲染通过（手工推文件，未写一行 ZL2 代码）**：
- 用 QCL 的 legacy_launch_template.json 合成版本 json（launchwrapper 1.6 + AlphaVanillaTweaker + pre-1.6 资产索引，classic jar 取 betacraft），连同 launchwrapper-1.6.jar 手工 push 进设备 `.minecraft/versions|libraries`；
- ZL2 VersionsManager 自动识别版本（日志 `Identified and added version: c0.0.14a_08`），选中即启动；
- 游戏直入世界渲染正常（0.0.14a_08 硬编码分辨率致画面占左下象限——**预期现象，用户判定交 legacyfix-attic 后续处理，不阻塞验收**）；
- 前置资产复用：pre-1.6 资产索引/对象由 b1.7.3 原生安装顺带下齐，无需移植 LegacyArchiveInstallTask 的资产下载面。

### 7.4 PoC 判据结论

1. **乙-2 原生重建路线成立**：b1.7.3 零改动全通；classic 证明 ZL2 启动管线（minecraftArguments + launchwrapper + lwjglx + 手工 json）能吃合成版本，缺的只是「安装通道」——即把 LegacyArchiveInstallTask 的 json 合成 + jar 下载 Kotlin 化（资产面已被原生覆盖，实际移植面远小于 13k 行粗估：核心是 legacy_version_archive.json 清单 + 模板合成 + jar 拉取，约数百行级）。
2. ss_gl4es 渲染器在 ZL2 插件位体系 60 行落地，A 层资产平移无风险。
3. classic 窗口分辨率 → legacyfix-attic（后续项，非路线障碍）。
4. 未验证项（转线后一期补）：信箱存读档桥、公告/合规提示取舍、arm64 真机性能。

## 8. 启动链设计拍板 + Attic versions/info 调研（2026-12-19，PoC 后追加）

### 8.1 三条拍板（用户）

1. **实例+版本安装面结构对齐 ZL2**：versions/<id>/{json,jar} + libraries + VersionsManager 扫描 + pre-1.6 资产原生——不照搬 Attic 桌面自有安装面（其 dataDir 平铺 jar + bin 池 classpath 弃用）。
2. **老版本启动链抛弃 launchwrapper，纯 legacyfix-attic agent 链**；**DeAWT 默认关闭**（已实证 DeAWT 对手机端无收益）。
3. Attic 的 versions/info 安排需具体调研 → 本节 8.3。

### 8.2 纯 legacyfix 链可行性取证（成立）

- **agent 本体不依赖 launchwrapper**：legacyfix-attic README——LaunchWrapper 注入按 `sun.java.command` 门控（仅游戏真走 Launch 主类时生效），classpath 上存在 launchwrapper jar 不再短路直接补丁矩阵；MultiMC/Prism 文档即纯 `-javaagent` 用法（无 launchwrapper）。
- **Attic 桌面实测链形状**（packages/runtime/src/launch.ts）：classic/preclassic/4k 主类 = `uk.betacraft.legacyfix.applet.AppletLauncher`，indev+ = `net.minecraft.client.Minecraft`；**legacyfix jar 双上**（L336 `-javaagent:<jar>=<gameDir>` + L345-350 同 jar 进 classpath，否则主类不可加载）；Applet 子类型由 `--appletClass` 宿主注入（4k→M、rd 代按 jar 探测）。
- **DeAWT 手机端无收益实证**：README fullscreen addon 复核结论——DeAWT 下 agent 侧任何窗口操作到不了游戏窗（bounce-back/blank-frame/no-op 三连），全屏归启动器侧管；Android/lwjglx 本来就是启动器 surface，deawt 关掉零损失，还避开 QCL 实测的「deawt 致左下小窗」根因（qcl-android-shell.md §14/E3）。
- 附：PoC 的手工 json 是 launchwrapper 变体（证明 ZL2 管线能吃合成版本），**生产合成模板改纯 legacyfix 变体**——mainClass/库池/参数三处字段替换，安装通道结论不变。

### 8.3 Attic versions/info 安排调研结果

| 面 | 形状 | 文件 |
|---|---|---|
| 清单 | `parseVersionList()` 解 Betacraft `version_list.txt` → VersionRef{id, displayName, compileDate, releaseDate, era, installed, protocol}；ERA_TABLE 分 pre-classic/classic/indev/infdev/alpha/beta | packages/runtime/src/betacraft.ts L35-123 |
| `.info` | Java properties（v1 ReleaseJson 字段集）：url/sha1、release-date、compile-date、proxy-args、launch-method、protocolVersion、base-version、custom、file-ver → `infoToVersionJson()` 出 Mojang 兼容 VersionJson + betacraft 扩展块 | packages/runtime/src/info.ts L47-81 |
| 主类推导 | `LAUNCH_METHOD_MAIN_CLASS` 数据表按 **launch-method 键控**（非版本 id 判断）；未映射值显式报错不静默兜底 | info.ts L14-39 |
| agent 挂载 | `AgentMount{form: javaagent\|coremod\|mod, path, appliesFrom/appliesTo, quirk, args}`——**挂载决策进数据不进代码**，quirk 名对齐 legacyfix 补丁 id（classic-resize/intel/…） | packages/core-spec/src/version.ts L74-117 |
| 资产 | `VERSION_ASSET_ROWS`（id 正则→资产索引）+ `ASSET_INDEXES`（files.betacraft.uk 索引 URL） | packages/runtime/src/legacyAssets.ts L16-108 |

**可借鉴纪律**（结构对齐 ZL2 的前提下）：launch-method 键控主类表、AgentMount 数据化挂载决策、缺什么补什么 + 数据缺口显式报错。

> **⚠️ ③ 修正（2026-12-19 用户指正，未定论）**：上表只是 Attic 侧形状描述。「ZL2 格式 json 的数据源归属（.info 还是 betacraft v1 指标）」与「Attic 实例/版本解耦 vs ZL2 版本级隔离的模型差」两点未评完，不能下「可借鉴」结论。ZL2 版本层实证见 §8.5。

### 8.4 转线后一期施工要点（ZL2 对齐形态）

- 合成版本 json：mainClass=AppletLauncher/Minecraft；库池 = 官方 b1.7.3 骨架**去 launchwrapper**，加 legacyfix jar 库条目（本地/直链 url，ZL2 libraries 下载面天然把 jar 送上 classpath，替代 Attic 手工双上）；minecraftArguments = `${auth_player_name} ${auth_session} --gameDir ${game_directory} --assetsDir ${game_assets}`（+合成期一次性判定的 `--appletClass`）。
- JVM 参数面（ZL2 javaArguments 配置，转线一期验证）：`-javaagent:<lf.jar>=<gameDir>`、`-Dlf.assetsDir`、`-Dlf.version`、`-Dlf.deawt.disable`（默认）、`-Dlf.iconnoop`、`-Dlf.gl4esquad`、<b1.6 加 `-Djava.util.Arrays.useLegacyMergeSort=true`；addon 面 `-Dlf.addons=`（gamemodeswitch/quitgame/fullscreen 按形态选挂）。
- 待验证：早期 indev 无 main 的 jar 探测（probeIndevEntry 等价物，放合成期）、classic 多人 proxy-args（betacraft.uk:11702）在 Android 网络面、ZL2 对本地库 url/文件协议的下载器兼容性。

### 8.5 ZL2 版本层实证（③ 复验，2026-12-19，zl2-poc 源码取证）

**已钉死的形状**：

| 面 | 实证 | 文件 |
|---|---|---|
| json 落点 | 只认 `versions/<id>/<id>.json`（存在且可解析才算有效版本）；安装/复制同路径；支持 `inheritsFrom` 父版本合并（库/参数去重规范化） | VersionsManager.kt L160-188/L303-340、VersionInfoParser.kt L54-145 |
| 未知字段命运 | 双解析入口都只取声明字段（VersionInfoUtils 抽识别字段；GameManifest 全量反序列化）→ **json 里塞自定义扩展块 = 运行时无效**；磁盘文件除安装/复制外不被重写（扩展块会留盘但没人读） | VersionInfoUtils.kt L70-99/L151-195 |
| 版本配置面 | `versions/<id>/ZalithLauncher/version.config`（GSON 序列化 VersionConfig：isolationType/jvmArgs/gameArgs/javaRuntime…），整合包可预置该文件 | VersionConfig.kt L200-231/L317-357 |
| 隔离语义 | 隔离开 = gameDir 即 `versions/<id>/` 本身；关 = 共享 `.minecraft` 根。saves/resources 随 gameDir 走 | Version.kt L199-206 |
| 参数拼接 | LaunchArgs：全局 jvmArgs + 版本 jvmArgs + 版本 gameArgs 顺序追加；minecraftArguments 占位符替换含 `${game_directory}/${game_assets}` | LaunchArgs.kt L68-124 |

**推论（对老版本安装通道设计）**：

1. **legacyfix 挂载信息没有 json 扩展块通道**——正确落点是安装期把决策**物化**进 `version.config` 的 jvmArgs（`-javaagent/-Dlf.*`）与 json 的 minecraftArguments（`--appletClass` 等 gameArgs），或 sidecar 到 `versions/<id>/ZalithLauncher/` 下自管。AgentMount「决策进数据」在 ZL2 侧的等价形态 = version.config 物化，而非 Attic 式运行时决策表。
2. **数据源归属仍未定**（③ 核心悬案）：mainClass/参数的推导走 (a) 安装期拉 `.info` 解 launch-method（Attic 式，数据表键控，但需 .info 解析器+在线依赖）；(b) 内置快照清单 + id 前缀判定（QCL 式，离线可用，Attic 批评的「版本 id 判断」形态）；(c) 混合：内置清单（QCL legacy_version_archive.json 本就有 infoUrl/jarUrl/category）+ 安装期 .info 补字段。**待用户拍板。**
3. **隔离模型差未评**：Attic 实例与版本解耦（versions 池共用）vs ZL2 版本级隔离（gameDir 可落 versions/<id>/）——影响 legacyfix jar 本体落位（启动器 dataDir 单份 vs 版本目录复制）、`-javaagent` 绝对路径在隔离开关切换下的稳定性、`-Dlf.assetsDir` 语义。

### 8.6 拍板更新：legacyfix jar 走 libraries 池语义（2026-12-19，用户）

**定调**：合成 json 的 libraries 条目语义与 ZL2 完全一致——legacyfix-attic 以普通库坐标（`uk.betacraft:legacyfix:<ver>`）入 json，**条目不删**；安装通道把它经标准库下载面**回填到 libraries/**。一举解决 §8.5 悬案 3 的 jar 落位问题。

**ZL2 源码支撑（zl2-poc 实证）**：

| 事实 | 证据 |
|---|---|
| libraries 池挂游戏根，隔离开关不影响 | GamePathHome.kt L33-36 `getLibrariesHome(gameHome)=<gameHome>/libraries`；隔离只切 gameDir（Version.kt L199-206），versions 共读一池——**恰是「版本共用一个 libraries」的 ZL2 原生形态**，与 Attic 实例解耦殊途同归 |
| 库条目自动上 classpath | LaunchArgs.generateLibClasspath L322-335：`getLibrariesHome + artifactToPath` 拼接——**AppletLauncher 主类可加载，Attic 手工「classpath 双上」在 ZL2 即 libraries 原生语义** |
| 启动缺库=静默跳过 | LaunchArgs L308-310 `Ignored non-exists file` → **不回填就哑崩，安装通道必须负责 legacyfix jar 下载落池**（正合拍板） |
| `-javaagent` 路径稳定性 | 池路径 = `<gameHome>/libraries/uk/betacraft/legacyfix/…`，隔离切换不变；version.config jvmArgs 安装期写绝对路径即可（多游戏目录场景随 gameHome 归属，天然一致） |

**残留待办**（③ 仍未全定论）：
- 数据源归属（.info vs v1 指标 vs 混合）——悬案 2 原样保留，等 `.info` 字段覆盖度盘点；→ **已由 §8.7 定案**
- legacyfix-attic 构件的获取端点固化：GitHub Releases（`<upstream>-attic.<n>` 命名）作 url 源，sha1/size 随清单快照内置；nightly（Actions artifacts）仅取证用不进产品链；→ **§8.7 采纳**
- `-Dlf.*` 参数值（assetsDir/gameDir/version）在安装期物化 vs 启动期解析的选择——assetsDir 随 gameHome、gameDir 随隔离态，**建议 jvmArgs 用 ZL2 占位符或启动期拼装**，转线一期 PoC 定。→ **已由 §8.7 定案（token 显式接线）**

### 8.7 悬案 1/3 终裁（2026-12-19，用户）

**悬案 1 定案：(b) 构建期预解析 + version_list 驱动表热更。**

- **主路径**：工具期一次性拉全 betacraft `.info`（QCL legacy_version_archive.json 258 条为键集），构建期解析并烘焙内置表：`id → {launch-method, mainClass, appletClass*, jar{url,sha1,size}, assetIndex{id,url,sha1}}`（*早期 indev/rd 代 jar 探测同样构建期完成，安装期零探测——§8.4 待验证项被方案消掉）。
- **热更通道**（用户补充钉板）：betacraft `version_list` 视为可热更数据（不发新版启动器）——运行时 diff 清单发现新 id → **仅对新 id 拉 .info** → 经内置 launch-method 映射表扩展本地表缓存；未知 launch-method 值 → 显式报错不静默兜底（Attic 纪律保留）。**消费路径唯一（查表），供源两个（内置+热更缓存）**——(c) 的双路径税不付而收益全收。
- **逃生舱**：自定义版本走 ZL2 原生语义「versions/<id>/<id>.json 有效即可启动」（VersionsManager.loadVersion L160-188 实证），长尾需求绕开安装通道。

**悬案 3 定案：ZL2 token 显式接线，全进合成 json。**

- `-javaagent:${library_directory}/uk/betacraft/legacyfix/<ver>/legacyfix-<ver>.jar` 进 `arguments.jvm`（ZL2 jvm 面原生替换 `${library_directory}`，LaunchArgs L258；agent 的 gameDir 参数面 premain 不消费，裸传即可——Agent.java L91 实证）；`-Dlf.*` 开关常量同入 jvm 面。
- 资产面（用户质疑「assetsindex 是 legacyfix-attic 决定」的处理）：legacyfix 消费链三级回退 `-Dlf.assetIndex` → 游戏参数 `--assetIndex` → `resolveIndex(lf.version)`（GameArgs.java L136-143/L240-247）；**方案取显式二级**：minecraftArguments 追加 `--assetIndex ${game_assets}/indexes/<id>.json`（ZL2 gameArgs 面 token，L366），与 json.assetIndex 字段**同源表条目**——构造性保证「ZL2 下载声明」与「legacyfix 消费路径」永远同 index，resolveIndex 隐式回退被遮蔽。职责切分：ZL2 下载 index+主 objects；legacyfix 运行时仅自补 index `custom` 段（AssetUtils.downloadAssets L248-309）。
- version.config jvmArgs 留空为用户自定义面；隔离/gameHome 切换由 token 天然正确。

**悬案 2（获取端点）**：legacyfix-attic 构件 url = GitHub Releases（`<upstream>-attic.<n>`），sha1/size 随表内置；nightly 仅取证不进产品链。

### 8.8 Mouse 事实钉死 · legacyfix mouse 矩阵适用边界（2026-12-19，minecraft-verification-analysis 双树对照）

**MousePatch 适用边界（修正早前「治早期 classic」误记）**：门控是类形状非版本表——`findMouseHelperClass` 要求 Minecraft 有「类型构造器首参恰为 java.awt.Component」的字段（GameClasses L456-471）；`MouseHelper` 类首现 **indev 20100131**（`net.minecraft.client.MouseHelper`，ctor(Component)，public int a/b=deltaXY），alpha 代延续（`net.minecraft.src.MouseHelper`）。classic 两树逐字段核过（Robot/Cursor/Canvas 均不匹配）→ `PatchUnapplicableException("No MouseHelper found")`，Patcher L103-104 记 Unapplicable 干净跳过——**MousePatch 覆盖面 = 20100131 起 MouseHelper 代，默认开、无需我们接线；对 classic 全代不生效**。

**双树鼠标路径钉死**（src-minecraft-0.0.13a_03 / 0.0.14a_08 可读树）：

| 版本 | applet 分支（我们链的实际路径，AppletLauncher→appletMode=true） | 判定 |
|---|---|---|
| ≤0.0.13a_03 | `f2=Mouse.getX()-width/2` 绝对偏移当 delta + `setCursorPosition` 归心（Minecraft.java L560-576）；getDX 读后覆盖=死代码 | **故障面**：触屏坐标传送+归心不即时 → 偏移累积/饱和 ±w/2 × 0.15°/px → 灵敏度过高、视角跳变 |
| 0.0.14a_08 | notch 重构：applet+parent → AWT `MouseInfo`+`robot.mouseMove` 归心（显式翻 Y）；非 applet → getDX/getDY（L564-584）；Entity.turn 增益仍 0.15——**修的是输入源不是常数** | 无问题（Pojav 完整 JDK 的 AWT 经 X 桥可用，与实感一致） |
| indev 20100128 | look 在 EntityRenderer L146 纯 getDX/getDY 相对路径 | 无此病 |

**新增残留（处置未定，用户拍板转探针）**：legacyfix 全矩阵对 ≤0.0.13a 的 applet 绝对偏移分支**零覆盖**——唯一绕开机制是 DeAwtPatch 的 `appletMode=false` 强置（DeAwtPatch L72-73），而 §8.1 已拍板 DeAWT 默认关。候选处置：(a) 仅 ≤0.0.13a 按代开 deawt（AgentMount appliesTo 数据化，吃 deawt 窗口面副作用）；(b) legacyfix-attic fork 自补 patch（照 transformMinecraft 形状把 applet 分支 getDX/getDY 化，几十行）；(c) 接受故障面，表里标 quirk 提示。

**探针判据（转线一期，AVD/真机）**：默认链（classic-resize 开、DeAWT 关）下实测 ≤0.0.13a 系鼠标手感——确认 classic-resize 修正窗口形态后绝对偏移故障是否仍现（含 setCursorPosition 在 lwjglx 触屏注入下的归心有效性）；据此再裁 a/b/c。MousePatch 本身在此代恒 Unapplicable，探针对象是「鼠标处置方案」而非该补丁。

**§8.8 追加改判（2026-12-19，用户静态发现 + 复核成立）**：

- **发现**：ClassicResizePatch 恰好命中 0.0.13a 系 applet 鼠标分支读的同一对字段——故障面静态面已被其顺带覆盖，非「零覆盖」。
- **静态链五环**（0.0.13a_03 实证）：① 字段探测「boolean,int,int」三连正中 `fullscreen/width/height`（Minecraft.java L43-45）；② 适用门通过（MinecraftApplet 存在；getDesktopDisplayMode 排除线在 in-20100110，此代早于）；③ **关键环**：原挂点 `if(parent==null && Display.isCloseRequested())`（L229）在 applet 模式本短路，但 removeCanvasCloseRequestGuard（ClassicResizePatch L156-205）把 Canvas 字段读后的 IFNULL/IFNONNULL 改写成 POP+NOP+NOP——短路拆掉，调用点每帧无条件执行；④ 替换体 L85-86 `this.width=Display.getWidth(); this.height=Display.getHeight()` 位于 run() 循环、render() 之前，同帧生效；⑤ 鼠标分支 L565-571 的偏移与归心用的正是这两字段——硬编码分辨率的「中心错位」项被钉成实际 Display 尺寸后消失，delta 退化为上次归心以来的真实位移。
- **降级结论**：a/b/c 三案降为探针失败备胎；探针工单收窄为唯一运行时假设——**lwjglx 触屏注入下 `setCursorPosition` 归心是否即时生效**（生效→手感正常；失效→偏移仍按触摸位移累积，correct center 也救不了）。

### 8.9 FileDialog 修复面 + 汉化通道（2026-12-19，清 QCL 工作面轮追加）

**FileDialog 病根改判（可读树 + QCL 工具头注实证）**：

- 表症=QCL 档案记载的 `CacioFileDialogPeer` 三连 NPE（postInitSwingComponent 无条件 `new File(getFile())` 等）；**根症=「无窗」**——cacio AWT 窗口在安卓无实体（`CacioWidgetPeer.setZOrder: NOT YET IMPLEMENTED`），null 修好对话框也画不出来。产品终态非 ASM null 保护，而是 **peer 替换「替游戏作答」**：不显示窗口，直接设 file/directory 答案（读=目录内最新文件；存=自动起名 世界/世界2/…，重命名归启动器存档页），让游戏模态循环正常返回自行写盘。
- **活死窗口（minecraft-verification-analysis 全代扫描）**：

| 段 | FileDialog | mclevel 存/读 | 判定 |
|---|---|---|---|
| in-20100128 及更早 | 无（文件 GUI 未出现） | — | 无关 |
| indev ~20100202 → in-20100223 | GuiLevelDialog/GuiLoadLevel/GuiSaveLevel | **活面**：`PlayerLoader.save(world, fos)` 真序列化（indev 20100202 L35-43） | 修复的价值全在此窗 |
| infdev 20100227 → 20100325 | 同三件 | **死面**：存=`FileOutputStream` 开闭零写入+`PlayerLoader.load()` 只进全局档；读=流零消费+`setLevel(null)` 清世界（inf-20100227 L128-137） | 修好 UI=开放陷阱 |
| inf-20100327+ / alpha / beta 全代 | 0 命中 | SessionStorage 目录制 | 无关 |

- **拍板（用户）**：**不做版本门控统一注入**——死面边界维护成本 > 死 UI 暴露风险（活死窗口仅 7 版长尾，且死面需用户主动点 Save file 才触发）。
- **ZL2 侧取证**：捆绑 `cacio-shared-1.10-SNAPSHOT.jar` 同病（javap 全类零 IFNULL、三连无条件调用）；其 ResConfHack.jar 是 DNS 注入器不含 peer 补丁；注入通道原生=Launcher.kt L581-586 `cacioClassPath`（Java8 线 `-Xbootclasspath/p` 挂 CACIO_8 目录全部 jar）——补丁 jar 入 `assets/components/caciocavallo/` 即搭车（jar 排序决定类解析优先级，施工期验）。
- **工具留底**：`tools/indev_saveload_fix/`（PatchCacio.java 早期 ASM 件 + CacioFileDialogPeer.java 534 行 QCL 增强版 + CacioFileDialogPeer_v145.java 159 行无启动器依赖简版——rebase 移植以简版为底、去 QCL 耦合）；信箱脚手架（qcl/、game_src/）与 out 产物随 QCL 线删，qcl-base 分支留全史。
- **命名终裁（2026-12-19 用户拍板）**：补丁定名 **Indev_saveload_fix**（替暂称「cacio 补丁 / legacy_filedialog_fix」；产物 jar 同名）。名指**价值面**（indev 活窗存读档），不改「统一注入不门控」拍板——不构成版本边界，inf-20100227+ 死面照注（另设死面豁免边界需额外维护，已议否）。类 FQCN `sun.awt.peer.cacio.CacioFileDialogPeer` **保留**：bootclasspath 同名覆盖通道要求类名与 cacio 原件一致，命名权在产物/目录层而非类名层。

**汉化通道改道（legacy_cn 退役的接替面，用户拍板）**：

- 账不变：LegacyChinesePack/legacy_cn 退役（§5 批 6 已钉，两条路线皆成立）。
- 接替=姊妹仓 **LegacyMCLocalization**（`e:\4k\github-projects\LegacyMCLocalization`，v0.2.8 已发版）：独立 agent jar、独立 premain，注入面 Classic→Beta/RC，绘制期查表+字形层内嵌，零写版本 jar——与「合成 json 不改游戏件」纪律一致。
- 通道=**进 libraries**：库坐标入合成 json `libraries`（url=GitHub Releases、sha1/size 随烘焙表内置，悬案 2 同款）→ 安装期回填 libraries 池 → `arguments.jvm` 加第二条 `-javaagent:${library_directory}/…`（多 javaagent 链式合法，悬案 3 token 接线复用）。版本门控在 agent 自身（行为指纹+era 表），烘焙表**不加** localization 字段。

### 8.10 下载 UI + 老版本去重定案（2026-12-19，批 C 预研轮，用户四拍）

**ZL2 下载页现状**（`ui/screens/content/download/game/SelectGameVersionScreen.kt`）：`VersionFilter` 四多选 chip（release 默认勾/snapshot/aprilFools/old）→ `isType` 过滤（Unknown 兜底归 old）；数据源=`MinecraftVersions`（piston-meta manifest_v2 日缓存+BMCL 镜像 → `mergeUnlistVersions` 合本地烘焙 `assets/game/unlist_versions.json`）；条目=图标+id+类型徽标（`LittleTextLabel`）+summary+releaseTime+wiki 链（`getVersionComponents` 按 `MinecraftVersion.Type` 映射）；点击=`onVersionSelect`→GameInstaller 官方管线。批 A 冒烟「远古 tab 需取消正式版勾选才见」根因=filter 初值 `release=true, old=false`。

**betacraft v1 混合路线实证（用户指正方向，源码+数据双取证）**：

- 清单=`files.betacraft.uk/launcher/assets/version_list.txt`（290 行，反引号分隔 `id\`otherName\`compileMs\`releaseMs\`[protocol]`，覆盖 preclassic4/classic28/indev23/infdev27/alpha48/beta47/1.0-1.5.2 及 rc/pre 变体~110；无 1.0+ 周快照，13w02a.info=404）。
- **v1 根本不合 Mojang manifest**：`Release.java` `VersionRepository{BETACRAFT, CUSTOM}` 二值，`loadVersions` 清表只读 BC list——BC 清单即 1.5.2 前唯一权威源。撞名在 v1 内部不存在；「混合」在 `.info url:` 层：b1.7.3/a1.2.6/1.0.0/1.4.7/1.5.2 的 url 指 launcher.mojang.com 官方 jar，classic/indev 才指 files.betacraft.uk 自有 jar。
- v1 对 b1.7.3/1.0.0 走 `launch-method:indev` 直主类（无 launchwrapper）；**官方 b1.7.3 json 反而带 launchwrapper:1.5**（mainClass=Launch，实测 piston-meta）——PoC 轮 b1.7.3 原生直启实为 launchwrapper 链。
- v1 真去重=「本地 vs 在线」：`offlineVersionList()` 把与在线清单撞 id 的本地裸 jar/.info 剔除，在线优先。

**撞名总账（manifest old 段 61 × BC 290，jar sha1 金标准全核）**：

| 类 | 数 | 处置 |
|---|---|---|
| 同 id 撞名（b1.7.3/a1.2.6 等） | 45 | **BC 合成链遮蔽 manifest 条目**（用户拍板：v1 精神，old 段链形 100% 统一纯 legacyfix；jar url 照 .info 取官方件） |
| 别名撞名（同构建双 id） | 14 映射 | 显式别名表吸收进 BC 条目，manifest id 进搜索面不自显 |
| 真单边（BC 无此构建） | 2 | **不保留**（用户拍板：v1 不保留我们也不保留，290 条 .info 全扫零命中实证） |

14 条别名表（全部 sha1 复核，烘焙表内置 `manifest_aliases` 数据行）：rd-132211→pc-132011 · rd-132328→pc-132128 · rd-160052→pc-152252 · rd-161348→pc-161148 · rd-20090515→pc-161148（一 BC 条目双 manifest 别名）· c0.30_01c→c0.30-c-1900-renew · c0.0.11a→c0.0.12a-dev · c0.0.13a→c0.0.13a-dev · b1.4→b1.4-1634 · b1.3b→b1.3-1750 · a1.2.1→a1.2.1_01 · a1.2.2a→a1.2.2-1624 · a1.2.2b→a1.2.2-1938 · a1.2.3_01→a1.2.3_01-0958。

真单边 2 条定性：a1.1.0=官方**重编译构建**（与 BC a1.1.0-101847/-131933 三字节互异、自报串同为 `Alpha v1.1.0`）；a1.0.14=官方**checksum 更新版**（与 BC -1603/-1659 字节互异）。alias≠同名——别名表只收 sha1 同判者，「同名不同构建」严禁混入。

**下载 UI 四拍（用户）**：

1. **呈现**：不新增 chip，「远古版」chip 内做 era 分类（Attic 式），档位=**era 徽标**——`MinecraftVersion.Type` 扩 PreClassic/Classic/Indev/Infdev/RC 枚举 + `getVersionComponents` 徽标/图标映射，列表 releaseTime 倒序混排。
2. **范围**：RC/变体（1.0.0-rc、1.x-pre、愚人节件等 ~110 条）**一期全进**。（★§8.10 补注·2026-12-20：愚人节数据事实——BC 清单愚人节恰=2.0-preview/red/blue/purple 四条（version_list L287-290，protocol release_90-92 即 1.5 代，legacyfix ≤1.5.2 存活面内；2.0-preview BC 行 compileMs=0、jar 指 vault），烘焙后 era=release/indev 直主类；manifest_v2 **零**愚人节条目（cache 实证 type 分布仅 release/snapshot/old_beta/old_alpha），四条无同名撞让、以 BC 条目进远古段；Red-34/Blue-33 等后续愚人节件走 ZL2 `unlist_versions.json` 独立通道与本段无涉。快照同理：BC 无周快照（13w02a.info=404），1.5.2 前快照唯一源=官方 manifest，保留 release/snapshot/愚人节面即「1.0+ 官方优先」让位规则的另一侧——legacyfix 通道顶到 1.5.2，其上版本本就走 ZL2 官方链。）
3. **默认态**：维持上游（只勾正式版，不动 `VersionFilter` 初值）。
4. **双向让位**：old 段（id<1.0）BC 清单为准（遮蔽+吸收+单边剔除，manifest old 条目全不显示）；1.0+ 段官方优先，BC 同名条目合并时跳过。

**施工接缝（并入批 C 工单）**：烘焙表=`assets/game/legacy_version_archive.json`（290 行重快照 + `manifest_aliases` 14 行 + category/note 字段，同 `unlist_versions.json` 结构位）；热更=直拉 version_list.txt（用户拍板不经 Seashore-Info 中转），合并点=`MinecraftVersions` 与 `mergeUnlistVersions` 同构第三注入；路由=`onVersionSelect` 按条目来源分流 LegacyArchiveInstallTask；验收点 b1.7.3 改验**合成遮蔽链**（非 PoC 官方 launchwrapper 路径）。

### 8.11 批 C 施工设计（2026-12-19，预研二轮：QCL 参照修正 + ZL2 接点实证全录）

**QCL 参照修正（LegacyArchiveInstallTask 505 行精读）**：QCL 通道=launchwrapper 变体——**无 legacyfix、无 `--appletClass`**（applet 子型探测在自带修复版 1.6 注入器 AlphaVanillaTweakInjector 内部：先 `net.minecraft.client.MinecraftApplet` 后 `com.mojang.minecraft.MinecraftApplet`，仅 1.6 有回退→lw 版本按代选 1.5/1.6）。移植只取**过程纪律**：`.info` 只解析 `url:` 单字段；jar 下载 3 次重试 + http/https 双候选轮转；`isUsableJar`（PK 魔数+≥1KB，Betacraft 空响应是真实场景）；依赖失败不回滚不报错（启动检查补）；取消删半截 jar 不算失败。字段面不照抄——纯 legacyfix 链是新设计。

**ZL2 接点实证**：

| 面 | 实证 | 文件 |
|---|---|---|
| 安装链 | DownloadGameScreen→GameInstaller.installGame（TaskFlowExecutor）→MinecraftDownloader.getDownloadTask→`commonScheduleDownloads(gameManifest,…)`——下载面全消费 GameManifest（Java 类 Gson 反序列化），**合成 json 可直接喂标准 jar/libraries/assets 下载管线** | GameInstaller.kt L88-150/L610-623、MinecraftDownloader.kt L134-223 |
| 混合 json | `arguments.jvm` 独立读（L286）；game 面 `minecraftArguments` 优先、`arguments.game` 兜底（L382）——**老式 minecraftArguments + 新式 arguments.jvm 混用合法** | LaunchArgs.kt |
| jvm token | varArgMap 有 `${library_directory}/${classpath}/${natives_directory}/${version_name}`，**无 `${game_directory}/${assets_root}`** → 需补 2 键（★注：否则 `-javaagent=…=${game_directory}` 只能安装期物化绝对路径，隔离/gameHome 切换即破）；game 面 token 全（L359-366） | LaunchArgs.kt L249-261 |
| classpath | jvm 面无 `${classpath}` 时自动 `-cp` 追加；libraries 按 json 列 + clientJar 殿后——**legacyfix「agent+classpath 双上」ZL2 原生满足**（§8.6 复验）；缺库静默跳过（L308-310）→ 安装通道必须负责回填 | LaunchArgs.kt L250-335 |
| sha1 容错 | DownloadTask `sha1.isNullOrBlank()` 即跳校验——**BC 自有 jar 烘焙期不必全量补 hash**（mojang objects url 的 sha1 免费内嵌） | DownloadTask.kt L75-81 |
| 扫描 | 只认 `versions/<id>/<id>.json` 有效（§8.5 已钉）——合成 json 的扫描/启动零改动 | VersionsManager.kt L160-188 |
| 镜像改写 | client/library url 均过 `mapBMCLMirrorUrls()`——非 Mojang 域（betacraft/GitHub）预期原样透传，**施工期抽验** | BaseMinecraftDownloader.kt L120/L184 |

**构件面**：legacyfix=`CreatorCSIE/legacyfix-attic` Releases `26.12-attic.10`（坐标 `uk.betacraft:legacyfix:26.12-attic.10`，jar 1121525B，sha1 从本地 build/libs 计算入表）；addon 五件同 tag 已发——**一期只挂 agent 本体，addon 链挂后单**（★注）。

**施工设计（五件套）**：

1. **烘焙表** `assets/game/legacy_version_archive.json`（生成脚本 `tools/legacy_bake/bake.js`，node 一次性可重跑）：290 条 `{id, otherName, era, launchMethod, mainClass, jar{url,sha1?,size?}, infoUrl, compileDate, releaseDate, proxyArgs, protocol, appletClass?}` + `manifestAliases` 14 行（§8.10 表）+ legacyfix 构件常量块。**assetIndex 全表钉 pre-1.6**（★注偏离 §8.7 per-entry 设计：BC v2 索引 objects 不在 Mojang CDN、ZL2 对象下载面只认 piston-data；per-era 索引=体积优化非正确性，挂后单）。`appletClass` 构建期 jar 探测烘焙（§8.7 消探测纪律延续，MinecraftApplet 双 FQCN 试名）。
2. **数据层** `game/versioninfo/LegacyArchive.kt`：烘焙表加载（进程内缓存）+ version_list 热更（运行时拉→diff 新 id→仅新 id 拉 `.info`→本地缓存文件扩展；未知 launch-method **显式报错**）；`MinecraftVersion.Type` 扩 `PreClassic/Classic/Indev/Infdev/RC`；`MinecraftVersion` 加 `isLegacy` 来源标（分派判据，替代 QCL `.info` 后缀判——ZL2 形态更干净）；`MinecraftVersions` 第三注入：manifest 的 old_alpha/old_beta **全剔** + BC 条目注入 + 1.0+ 同名 BC 条目跳过（双向让位）。
3. **UI 层**：`getVersionComponents` 加 5 分支（新 strings key×5；图标暂复用 img_old_grass_block/img_old_cobblestone/img_command_block，自建图标批 G ★注）；搜索过滤面扩 otherName+manifestAliases（rd-132211 可搜到 pc-132011）。
4. **安装通道** `game/download/game/LegacyInstall.kt`：模板 `assets/game/legacy_launch_template.json`（**纯 legacyfix 变体**重写：mainClass=AppletLauncher（classic/pre-classic）/Minecraft（indev+）；minecraftArguments=`${auth_player_name} ${auth_session} --gameDir ${game_directory} --assetsDir ${game_assets} --assetIndex ${game_assets}/indexes/pre-1.6.json`（+AppletLauncher 段 `--appletClass <表值>`）；arguments.jvm=`-javaagent:${library_directory}/uk/betacraft/legacyfix/<ver>/legacyfix-<ver>.jar=${game_directory}` + `-Dlf.assetsDir=${assets_root}` + `-Dlf.version=<id>` + `-Dlf.deawt.disable` + `-Dlf.iconnoop` + `-Dlf.gl4esquad` +（id<b1.6）`-Djava.util.Arrays.useLegacyMergeSort=true`；libraries=官方 b1.7.3 骨架去 launchwrapper/jopt/asm/twitch + legacyfix 条目）→ 合成写 tempClientDir → MinecraftDownloader 加 public `getDownloadTaskForManifest` 入口（小重构 ★注）→ GameInstaller 复制/隔离收尾。分派：GameDownloadInfo 带 isLegacy → getTaskPhase 分流。
5. **验收**：0.0.14a_08 / in-20100223 / b1.7.3（合成遮蔽链）三点装机直启渲染正确 + 键盘输入通道顺带判读（挂账项）。

### 8.12 装机实证三修正 + 黑屏悬案结案（2026-12-20，批 C 验收轮）

终版合成链（模板+烘焙表+attic.11）三点验收全绿后钉板。证据图 `e:/4k/scratch/seashore-c/final_{c0014,in223,b173}.png`。

**修正一：DeAWT 条件挂载（推翻 §8.1「一刀切默认关」）**。判据=主类形态：`AppletLauncher` 形态**禁挂** `-Dlf.deawt.disable`——disable 下 AWT 落 Cacio 离屏，游戏画面永不到达 Android surface（黑屏）；`Minecraft` 主类形态维持关（§8.1 实证无收益）。LegacyInstall 合成期按 mainClass 前缀分流（`__DEAWT__` 占位）。副产物：classic 硬分辨率左下象限问题随终链**消失**（deawt 桥 + classic-resize 补丁全屏渲染）——§7.3 挂 legacyfix-attic 的「classic 分辨率」悬案视为已闭。

**修正二：资产面交 legacyfix 原生，模板去资产字段**。`--assetIndex` 路径式/名称式 legacyfix 均不识别 Mojang pre-1.6 索引；GameArgs 按 `-Dlf.version` 自解 BC 日期索引拉 betacraft。故模板**不带** assets/assetIndex 字段与 `--assetIndex` 参数，ZL2 侧零资产下载（推翻 §8.11-4 的 assetIndex 设计行）。

**修正三：iconnoop × lwjglx VerifyError → agent 必须 ≥26.12-attic.11**。attic.10 release 的 IconNoopPatch 用 insertBefore 塞裸 return，而 lwjglx `Display.setIcon` 返回 int → `VerifyError: Method expects a return value` 杀游戏线程（模板挂 `-Dlf.iconnoop` 起即触发）。attic 仓已修（setBody 分返回类型），产物 `26.12-attic.11`（sha1 `810168bb7aba89d4442867c9636d034a7113ff87`，1121698B）。烘焙表 LEGACYFIX 常量块已刷 attic.11 重烘（287 条不变）。**发版硬依赖**：~~GitHub Release `26.12-attic.11` 未发前 url 404~~ **2026-12-20 已发版销账**——release 附件实测 sha1 `6b5ee12d`/1121676B（**≠本地构建件**，attic.10 前科复验成立），常量改钉 release 值重烘后走真实下载链端到端验收：清场→UI 装机→GitHub 拉取 sha1 校验过→c0.0.14a_08 全屏渲染。IconNoopPatch 修复已入 attic 仓（`0ca46e6`），桌面影响面论证=零（不挂参数补丁不加载；挂参数 no-op 语义不变，仅 int 变体从必崩修正为正常返回桩）。

**黑屏悬案结案（非 agent 回归）**：c0.0.14a_08×终版链黑屏根因=`AppletLauncher.main → LevelProxyConfig.promptIfNeeded`——无 `-Dlf.proxy.levelServer` 且无 `<gameDir>/legacyfix/level-server.txt` 时弹 Local/Online 首次询问 JOptionPane；Android 弹窗到不了屏=主线程永久阻塞（线程 dump 实锤：main WAITING 于 AWTTreeLock@WaitDispatchSupport.enter，EDT 空转；EGL 60fps 空转 swap=黑屏指纹）。仅 AppletLauncher 形态中招（indev+/beta 主类不走此路，故三点中只 classic 崩）。修复=模板 jvm 面钉 `-Dlf.proxy.levelServer=local`（数据化、零文件残留；要在线存档删参数或写 level-server.txt 皆可）。★后续设置页调整轮补一个 levelServer 设置项（用户拍板：默认 local 不争——小白遇弹窗黑屏不知所措；设置项是给知道自己在要什么的人的出口）。二分过程曾误疑新 agent 回归：旧 release jar 回推后崩 VerifyError（修正三），真凶才浮出。

**验收补记**：b1.7.3 合成遮蔽链 json 形状审计全对（mainClass=Minecraft/零 launchwrapper/deawt.disable 挂/client=官方 jar+objects 内嵌 sha1）；in-20100223 触控菜单跳转活；键盘通道判读仍挂账（indev 深层触控映射一并挂）。
